package com.nuvio.app.features.cloudstream

import com.nuvio.app.features.details.MetaDetails
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

// Bound blocking third-party work across search/details/direct playback. Timeouts
// abandon the caller but cannot forcibly terminate a non-cooperative DEX plugin.
private val operationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
private val operationSlots = Semaphore(4)

internal suspend fun <T> boundedCloudStreamOperation(
    timeoutMs: Long = 25_000,
    block: suspend () -> T,
): Result<T> {
    val task = operationScope.async {
        operationSlots.withPermit {
            try { Result.success(block()) }
            catch (e: CancellationException) { throw e }
            catch (e: Throwable) { Result.failure(e) }
        }
    }
    return try {
        withTimeoutOrNull(timeoutMs) { task.await() }
            ?: Result.failure(IllegalStateException("CloudStream provider timed out"))
    } finally {
        if (!task.isCompleted) task.cancel()
    }
}

internal suspend fun loadCloudStreamSessionMeta(type: String, id: String): Result<MetaDetails> =
    boundedCloudStreamOperation {
        CloudStreamRepository.initialize()
        val token = CloudStreamSessionRoutes.sessionToken()
        val route = requireNotNull(CloudStreamSessionRoutes.resolve(id)) { "Search again to restore this title" }
        require(CloudStreamSessionRoutes.isAvailable(id)) { "Provider unavailable" }
        require(!route.playbackOnly) { "Open the main title from Search" }
        val revision = CloudStreamRepository.uiState.value.registryRevision
        val loaded = CloudStreamRepository.load(route.providerId, route.data).getOrThrow()
        require(loaded.providerId == route.providerId) { "Provider mismatch" }
        val actualType = loaded.type.nuvioType
        require(actualType == type || (type == "movie" && actualType == "series" && loaded.episodes.isNotEmpty())) {
            "Provider returned a different content type"
        }
        if (actualType == "series") require(loaded.episodes.isNotEmpty()) { "No episodes available" }
        currentCoroutineContext().ensureActive()
        val raw = loaded.toMetaDetails()
        require(CloudStreamRepository.uiState.value.registryRevision == revision) { "Provider changed" }
        val inferredIds = loaded.episodes.filter { it.numberInferred }
            .mapTo(mutableSetOf()) { cloudStreamRouteId(loaded.providerId, it.data) }
        val videos = CloudStreamSessionRoutes.registerDetails(
            token, id, route, raw.videos, actualType, inferredIds, revision,
        )
        require(CloudStreamSessionRoutes.sessionToken() == token && CloudStreamSessionRoutes.isAvailable(id)) { "Profile or provider changed" }
        raw.copy(id = id, videos = videos)
    }
