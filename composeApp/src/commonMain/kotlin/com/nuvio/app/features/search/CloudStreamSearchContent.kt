package com.nuvio.app.features.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.ScreenActivityEffect
import com.nuvio.app.features.cloudstream.*
import com.nuvio.app.features.home.MetaPreview
import kotlinx.coroutines.*

internal data class CsSearchGroup(
    val providerId: String,
    val providerName: String,
    val items: List<MetaPreview> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

internal class CsSearchState(
    val selectedProvider: String?,
    val selectProvider: (String?) -> Unit,
    val providers: List<CloudStreamPluginItem>,
    val groups: List<CsSearchGroup>,
    val retry: () -> Unit,
)

@Composable
internal fun rememberCsSearchState(query: String, activeMode: Boolean): CsSearchState {
    LaunchedEffect(activeMode) { if (activeMode) CloudStreamRepository.initialize() }
    val registry by CloudStreamRepository.uiState.collectAsState()
    val providers = remember(registry.plugins) {
        registry.plugins.filter { it.isRunnable }.sortedBy { it.metadata.name.lowercase() }
    }
    val providerIds = providers.map { it.metadata.id.value }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var groups by remember { mutableStateOf<List<CsSearchGroup>>(emptyList()) }
    val effective = selectedId?.takeIf { it in providerIds }
    ScreenActivityEffect(activeMode, query, effective, providerIds, retryNonce, registry.registryRevision) { active ->
        if (!active || !activeMode) return@ScreenActivityEffect
        val text = query.trim()
        groups = emptyList()
        if (text.length < 2) return@ScreenActivityEffect
        val sessionToken = CloudStreamSessionRoutes.sessionToken()
        val targets = providers.filter { effective == null || it.metadata.id.value == effective }
        groups = targets.map { CsSearchGroup(it.metadata.id.value, it.displayCsName()) }
        delay(450)
        coroutineScope {
            targets.forEach { plugin ->
                launch {
                    val providerId = plugin.metadata.id.value
                    val result = boundedCloudStreamOperation {
                        CloudStreamRepository.search(text, providerId).firstOrNull()?.getOrThrow()
                            ?: emptyList()
                    }
                    ensureActive()
                    if (CloudStreamSessionRoutes.sessionToken() != sessionToken) return@launch
                    val stillRunnable = CloudStreamRepository.uiState.value.plugins.any {
                        it.metadata.id.value == providerId && it.isRunnable
                    }
                    val found = if (stillRunnable) result.getOrNull().orEmpty().filter {
                        it.providerId == providerId && it.data.isNotBlank() &&
                            it.name.isNotBlank() && it.type.nuvioType in setOf("movie", "series")
                    }.distinctBy { it.data }.take(30).map { CloudStreamSessionRoutes.preview(it) } else emptyList()
                    groups = groups.map { group ->
                        if (group.providerId != providerId) group else group.copy(
                            items = found, loading = false,
                            error = if (result.isFailure || !stillRunnable) "Provider unavailable or timed out" else null,
                        )
                    }
                }
            }
        }
    }
    return CsSearchState(effective, { selectedId = it }, providers, groups, { retryNonce++ })
}

private fun CloudStreamPluginItem.displayCsName() = metadata.name.ifBlank { metadata.internalName }

@Composable
internal fun CsProviderPicker(state: CsSearchState, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { expanded = true }) {
            Text(state.providers.firstOrNull { it.metadata.id.value == state.selectedProvider }?.displayCsName()
                ?: "All enabled CS3 providers", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("All enabled CS3 providers") }, onClick = { state.selectProvider(null); expanded = false })
            state.providers.forEach { plugin ->
                DropdownMenuItem(text = { Text(plugin.displayCsName()) }, onClick = {
                    state.selectProvider(plugin.metadata.id.value); expanded = false
                })
            }
        }
    }
}

internal fun LazyListScope.csSearchResults(
    query: String,
    state: CsSearchState,
    onPosterClick: ((MetaPreview) -> Unit)?,
) {
    if (state.providers.isEmpty() || query.trim().length < 2) {
        item(key = "cs3_hint") {
            Text(
                if (state.providers.isEmpty()) "Install and enable a trusted CS3 provider in Settings → Plugins."
                else "Enter at least 2 characters to search CloudStream.",
                Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    state.groups.forEach { group ->
        item(key = "cs3_header_${group.providerId}") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(group.providerName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (group.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 6.dp))
                else if (group.error != null) Text(group.error, color = MaterialTheme.colorScheme.error)
                else if (group.items.isEmpty()) Text("No results", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(group.items, key = { "cs3_item_${group.providerId}_${it.id}" }) { meta ->
            Row(
                Modifier.fillMaxWidth().clickable(enabled = onPosterClick != null) { onPosterClick?.invoke(meta) }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(Modifier.size(width = 64.dp, height = 92.dp).clip(RoundedCornerShape(8.dp)),
                    color = MaterialTheme.colorScheme.surfaceVariant) {
                    if (!meta.poster.isNullOrBlank()) AsyncImage(model = meta.poster, contentDescription = null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Box(contentAlignment = Alignment.Center) { Text(meta.name.take(1).uppercase(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Column(Modifier.weight(1f)) {
                    Text(meta.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(listOfNotNull(if (meta.type == "series") "Series" else "Movie", meta.releaseInfo).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    item(key = "cs3_retry") {
        TextButton(onClick = state.retry, modifier = Modifier.padding(horizontal = 16.dp)) { Text("Search again") }
    }
}
