package com.nuvio.app.features.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nuvio.app.features.cloudstream.*
import kotlinx.coroutines.launch

@Composable internal actual fun CloudStreamPanel() {
    val repository = CloudStreamRepository
    LaunchedEffect(Unit) {
        repository.initialize()
        while (true) {
            delay(6 * 60 * 60 * 1000L)
            repository.checkForUpdatesIfDue()
        }
    }
    val state by repository.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("CloudStream / CS3 (Experimental)", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Cs3SyncTestPanel()
        Text("Only install and enable trusted, authorized providers. CS3 runs native code with app permissions; SHA-256 is not a safety certificate.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!state.securityWarningAccepted) {
            Button(onClick = repository::acceptSecurityWarning) { Text("I understand the risk") }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Automatically check for updates", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                Switch(checked = state.autoCheckUpdates, onCheckedChange = { repository.setUpdatePreferences(it, state.autoDownloadUpdates) })
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Automatically download verified updates", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                Switch(checked = state.autoDownloadUpdates, onCheckedChange = { repository.setUpdatePreferences(state.autoCheckUpdates, it) })
            }
            Text("Checks every 6h on use. New versions remain disabled until approved.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(enabled = state.repositories.isNotEmpty() && state.repositories.none { it.isRefreshing }, onClick = repository::refreshAll) {
                Text("Check updates now (" + state.plugins.count { it.hasUpdate } + " available)")
            }
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("CloudStream repository URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(enabled = !busy && url.isNotBlank(), onClick = {
                busy = true
                scope.launch {
                    try { message = when(val result = repository.addRepository(url.trim())) {
                        is AddCloudStreamRepositoryResult.Success -> "Added: ${result.repository.name}"
                        is AddCloudStreamRepositoryResult.Error -> result.message
                    } } finally { busy = false }
                }
            }) { Text(if (busy) "Loading…" else "Add CS3 repository") }
            state.repositories.forEach { item ->
                Text(item.manifest.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                item.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Row {
                    TextButton(onClick = { repository.refreshRepository(item.manifest.sourceUrl) }) { Text("Refresh") }
                    TextButton(onClick = { repository.removeRepository(item.manifest.sourceUrl) }) { Text("Remove") }
                }
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(if(expanded) "Hide plugins" else "Show plugins (${state.plugins.size})")
            }
            if(expanded) {
                OutlinedTextField(query, { query = it }, label = { Text("Filter providers") })
                state.plugins.filter { it.metadata.name.contains(query, true) || it.metadata.internalName.contains(query, true) }.forEach { item ->
                    HorizontalDivider()
                    val displayName = item.metadata.name.ifBlank { item.metadata.internalName }
                    val icon = item.metadata.iconUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                            var loaded by remember(icon) { mutableStateOf(false) }
                            if (!loaded) Text(displayName.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (icon != null) AsyncImage(model = icon, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                                onSuccess = { loaded = true }, onError = { loaded = false })
                        }
                        Column(Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(listOfNotNull(item.metadata.language?.takeIf { it.isNotBlank() }, "v" + item.metadata.version, item.installedVersion?.let { "Installed v$it" }).joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(when {
                                item.isInstalling -> "Downloading"
                                item.hasUpdate -> "Update available"
                                !item.isInstalled -> "Not installed"
                                item.enabled -> "Enabled"
                                else -> "Installed · disabled"
                            }, color = if (item.hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (item.metadata.fileHash == null) Text("Missing SHA-256; installation disabled.", color = MaterialTheme.colorScheme.error)
                    if (item.isInstalled) {
                        Row {
                            Switch(checked = item.enabled, enabled = item.verified && item.installedVersion == item.metadata.version && item.compatibility.isRunnable, onCheckedChange = { repository.setPluginEnabled(item.metadata.id.value, it) })
                            TextButton(onClick = { repository.removePlugin(item.metadata.id.value) }) { Text("Uninstall") }
                        }
                    }
                    if (!item.isInstalled || item.hasUpdate || !item.verified) Button(enabled = !item.isInstalling && item.metadata.fileHash != null && item.metadata.status.canInstall, onClick = {
                        scope.launch {
                            message = when(val r = repository.installPlugin(item.metadata.id.value)) {
                                is CloudStreamInstallResult.Success -> "Installed disabled; enable only if trusted."
                                is CloudStreamInstallResult.Error -> r.message
                            }
                        }
                    }) { Text(if(item.isInstalling) "Installing…" else if(item.hasUpdate) "Update" else "Install") }
                }
            }
        }
        if(message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.onSurface)
    }
}
