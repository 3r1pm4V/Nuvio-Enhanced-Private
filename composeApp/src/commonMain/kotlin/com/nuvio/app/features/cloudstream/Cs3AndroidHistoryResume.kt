package com.nuvio.app.features.cloudstream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import com.nuvio.app.features.watchprogress.ContinueWatchingItem
import com.nuvio.app.features.watchprogress.WatchProgressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class Cs3AndroidResumeCandidate(
    val parentId: String, val videoId: String, val providerName: String,
    val title: String, val year: String?, val episodeTitle: String?,
    val token: String, val revision: Long,
)

internal suspend fun findAndroidHistoryCandidate(row: Cs3HistoryRow): Result<Cs3AndroidResumeCandidate> {
    if (!row.valid() || row.completed || row.title.length > 200)
        return Result.failure(IllegalArgumentException("History entry cannot be resumed."))
    CloudStreamRepository.initialize()
    val token = CloudStreamSessionRoutes.sessionToken()
    val state = CloudStreamRepository.uiState.value
    val label = row.provider ?: return Result.failure(IllegalArgumentException("History contains no provider name."))
    val plugin = state.plugins.filter {
        it.isRunnable && listOf(it.metadata.name, it.metadata.internalName).any { name -> cs3ResumeLabel(name) == cs3ResumeLabel(label) }
    }.singleOrNull() ?: return Result.failure(IllegalStateException("Install and enable the matching CS3 provider; its name must be unique."))
    val providerId = plugin.metadata.id.value
    val found = boundedCloudStreamOperation {
        val items = CloudStreamRepository.search(row.title, providerId).flatMap { it.getOrThrow() }
        items.filter {
            it.providerId == providerId && it.type.nuvioType == row.content_type &&
                cs3ResumeLabel(it.name) == cs3ResumeLabel(row.title) && it.data.isNotBlank()
        }.distinctBy { it.data }.singleOrNull() ?: error("No unique exact title match. Search manually if needed.")
    }
    val item = found.getOrElse { return Result.failure(it) }
    if (CloudStreamSessionRoutes.sessionToken() != token || CloudStreamRepository.uiState.value.registryRevision != state.registryRevision)
        return Result.failure(IllegalStateException("Profile or provider changed. Try again."))
    val parentId = try {
        CloudStreamSessionRoutes.registerForSession(token, providerId, item.data)
    } catch (_: IllegalStateException) { return Result.failure(IllegalStateException("Profile changed. Try again.")) }
    val detail = loadCloudStreamSessionMeta(row.content_type, parentId).getOrElse { return Result.failure(it) }
    if (detail.type != row.content_type || cs3ResumeLabel(detail.name) != cs3ResumeLabel(row.title))
        return Result.failure(IllegalStateException("Provider returned a different title or type."))
    val video = (if (row.content_type == "movie") {
        if (row.season != null || row.episode != null) null
        else detail.videos.singleOrNull { it.id == parentId }
    } else {
        detail.videos.filter {
            val route = CloudStreamSessionRoutes.resolve(it.id)
            cs3ResumeEpisodeMatches(row.season, row.episode, it.season, it.episode, route?.numbered == true) &&
                route?.parentId == parentId && route?.providerId == providerId
        }.singleOrNull()
    }) ?: return Result.failure(IllegalStateException("No unique explicit episode match. Your progress is unchanged."))
    if (CloudStreamSessionRoutes.sessionToken() != token || CloudStreamRepository.uiState.value.registryRevision != state.registryRevision ||
        !CloudStreamSessionRoutes.isAvailable(video.id))
        return Result.failure(IllegalStateException("Profile or provider changed. Try again."))
    return Result.success(Cs3AndroidResumeCandidate(parentId, video.id, plugin.metadata.name,
        detail.name, detail.releaseInfo, video.title, token, state.registryRevision))
}

@Composable
internal fun Cs3AndroidHistoryResumeDialog(
    row: Cs3HistoryRow,
    scope: String,
    profileId: Int,
    onDismiss: () -> Unit,
    onResume: (ContinueWatchingItem) -> Unit,
) {
    var result by remember(row, scope) { mutableStateOf<Result<Cs3AndroidResumeCandidate>?>(null) }
    var error by remember(row, scope) { mutableStateOf<String?>(null) }
    var retry by remember(row, scope) { mutableStateOf(0) }
    LaunchedEffect(row, scope, retry) {
        error = null
        result = null
        result = findAndroidHistoryCandidate(row)
    }
    val candidate = result?.getOrNull()
    val coroutineScope = rememberCoroutineScope()
    var binding by remember(row, scope) { mutableStateOf(false) }
    var keepExistingLink by remember(row, scope, retry) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(row.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (result == null) {
                    CircularProgressIndicator()
                    Text("Finding the installed CS3 source…")
                } else if (candidate == null) {
                    Text(result?.exceptionOrNull()?.message?.takeIf { it in setOf(
                        "History entry cannot be resumed.", "History contains no provider name.",
                        "Install and enable the matching CS3 provider; its name must be unique.",
                        "No unique exact title match. Search manually if needed.",
                        "Provider returned a different title or type.",
                        "No unique explicit episode match. Your progress is unchanged.",
                        "Profile or provider changed. Try again.", "Profile changed. Try again."
                    ) } ?: "Could not restore the source. Your watch progress is preserved.")
                    TextButton(onClick = { retry++ }) { Text("Retry") }
                } else {
                    Text(listOfNotNull(candidate.providerName, candidate.year, candidate.episodeTitle).joinToString(" · "))
                    Text("Saved position: ${row.position_ms / 60_000} min ${row.position_ms / 1000 % 60} sec")
                    Text("Confirm this is the same title and episode before continuing.")
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (candidate != null) TextButton(enabled = !binding, onClick = {
                val liveRow = Cs3HistorySync.state.value.visibleRows(profileId).firstOrNull {
                    it.title_key == row.title_key && it.episode_key == row.episode_key
                }
                if (Cs3HistorySync.activeScope(profileId) != scope || liveRow != row ||
                    CloudStreamSessionRoutes.sessionToken() != candidate.token ||
                    CloudStreamRepository.uiState.value.registryRevision != candidate.revision ||
                    !CloudStreamSessionRoutes.isAvailable(candidate.videoId)) {
                    error = "History, profile or provider changed. Close and try again."
                } else {
                    binding = true
                    coroutineScope.launch {
                        try {
                            val outcome = withContext(Dispatchers.Default) {
                                if (Cs3HistorySync.activeScope(profileId) != scope)
                                    CloudStreamSessionRoutes.HistoryBindResult.FAILED
                                else CloudStreamSessionRoutes.bindHistoryResult(candidate.token, scope, candidate.parentId, candidate.videoId,
                                    row.title_key, row.episode_key)
                            }
                            if (outcome == CloudStreamSessionRoutes.HistoryBindResult.CONFLICT && !keepExistingLink) {
                                keepExistingLink = true
                                error = "This source already has a different history link. You can resume from this saved position while keeping its existing link."
                            } else if (outcome == CloudStreamSessionRoutes.HistoryBindResult.FAILED) {
                                error = "Could not securely link the history to this source."
                            } else if (Cs3HistorySync.activeScope(profileId) != scope ||
                                CloudStreamSessionRoutes.sessionToken() != candidate.token ||
                                CloudStreamRepository.uiState.value.registryRevision != candidate.revision ||
                                Cs3HistorySync.state.value.visibleRows(profileId).none { it == row }) {
                                error = "History, profile or provider changed. Close and try again."
                            } else {
                                // The user explicitly confirmed this scoped history row. Preserve
                                // its position through source selection, even when a stale local
                                // entry exists. A new playback update can supersede this choice.
                                val local = WatchProgressRepository.progressForVideo(candidate.videoId, candidate.parentId)
                                val confirmedAt = maxOf(
                                    com.nuvio.app.features.watchprogress.WatchProgressClock.nowEpochMs(),
                                    local?.lastUpdatedEpochMs ?: 0L,
                                )
                                onResume(row.displayItem().copy(parentMetaId = candidate.parentId, videoId = candidate.videoId,
                                    resumePositionMs = row.position_ms, resumeProgressFraction = null,
                                    confirmedCs3ResumeAtEpochMs = confirmedAt))
                            }
                        } finally { binding = false }
                    }
                }
            }) { Text(if (keepExistingLink) "Resume with existing link" else "Confirm & resume") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
