package com.aistudio.peelwall.rkvtzp.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.aistudio.peelwall.rkvtzp.services.AiConfig
import com.aistudio.peelwall.rkvtzp.services.AiProvider
import com.aistudio.peelwall.rkvtzp.services.LiveSystemState
import com.aistudio.peelwall.rkvtzp.services.PowerToolsBridge
import com.aistudio.peelwall.rkvtzp.services.RootStatus
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    aiConfig: AiConfig,
    isGeneratingResume: Boolean,
    rootStatus: RootStatus,
    onDismiss: () -> Unit,
    onSaveAiConfig: (AiConfig) -> Unit,
    onGenerateNow: (AiConfig) -> Unit,
    onRunRootAction: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(aiConfig) { mutableStateOf(aiConfig) }
    var showApiKey by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onShowToast("Notification permission granted")
    }

    val copyText: (String, String) -> Unit = { label, value ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, value))
        onShowToast("$label copied")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Settings & Power Tools", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("settings_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close settings")
                }
            }

            // 1. AI Daily Resume Configuration
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Daily Resume AI", style = MaterialTheme.typography.titleMedium)
                    }

                    // Provider selector chips
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = draft.provider == provider,
                                onClick = { draft = draft.copy(provider = provider) },
                                label = { Text(provider.displayName) },
                                modifier = Modifier.testTag("ai_provider_${provider.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draft.apiKey,
                        onValueChange = { draft = draft.copy(apiKey = it) },
                        label = { Text("API Key (${draft.provider.keyHint})") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle key visibility"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ai_api_key_input")
                    )

                    if (draft.provider == AiProvider.CUSTOM) {
                        OutlinedTextField(
                            value = draft.customBaseUrl,
                            onValueChange = { draft = draft.copy(customBaseUrl = it) },
                            label = { Text("OpenAI-Compatible Endpoint URL") },
                            placeholder = { Text(draft.provider.defaultBaseUrl) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = draft.model,
                        onValueChange = { draft = draft.copy(model = it) },
                        label = { Text("Model (default: ${draft.provider.defaultModel})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Personalization Profile", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    OutlinedTextField(
                        value = draft.userName,
                        onValueChange = { draft = draft.copy(userName = it) },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.userRole,
                        onValueChange = { draft = draft.copy(userRole = it) },
                        label = { Text("Role / Current focus") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.userInterests,
                        onValueChange = { draft = draft.copy(userInterests = it) },
                        label = { Text("Interests & hobbies") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.preferredTone,
                        onValueChange = { draft = draft.copy(preferredTone = it) },
                        label = { Text("Tone (e.g. Warm, Direct, Playful)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.customPrompt,
                        onValueChange = { draft = draft.copy(customPrompt = it) },
                        label = { Text("Custom Daily Resume Prompt") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
                    )

                    // Scheduled Notification Time
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Notification", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = String.format(Locale.getDefault(), "Send at %02d:%02d", draft.scheduleHour, draft.scheduleMinute),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Switch(
                            checked = draft.scheduleEnabled,
                            onCheckedChange = { enabled ->
                                draft = draft.copy(scheduleEnabled = enabled)
                                if (enabled) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.testTag("ai_schedule_switch")
                        )
                    }

                    if (draft.scheduleEnabled) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Hour", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(46.dp))
                            Slider(
                                value = draft.scheduleHour.toFloat(),
                                onValueChange = { draft = draft.copy(scheduleHour = it.toInt()) },
                                valueRange = 0f..23f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Min", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(46.dp))
                            Slider(
                                value = draft.scheduleMinute.toFloat(),
                                onValueChange = { draft = draft.copy(scheduleMinute = it.toInt()) },
                                valueRange = 0f..59f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { onGenerateNow(draft) },
                            enabled = !isGeneratingResume,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("ai_test_now_button")
                        ) {
                            if (isGeneratingResume) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Generate Now")
                            }
                        }
                        Button(
                            onClick = { onSaveAiConfig(draft) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("ai_save_settings_button")
                        ) {
                            Text("Save AI")
                        }
                    }
                }
            }

            // 2. Power-Button Assistant & Notification Access
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("System Integration", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)) }
                                .onFailure { onShowToast("Open System > Apps > Default Digital Assistant") }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Set as Power-Button Assistant")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        val granted = LiveSystemState.isNotificationAccessGranted(context)
                        Text(if (granted) "Notification Access: Granted" else "Grant Notification Access")
                    }
                }
            }

            // 3. Root & Shizuku Power Tools
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Root & Shizuku Power Tools", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Root: ${if (rootStatus.hasRoot) "Detected" else "Not detected"} · Shizuku: ${if (rootStatus.shizukuInstalled) "Installed" else "Not installed"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    FilledTonalButton(
                        onClick = { onRunRootAction("notif") },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Root: Enable Notification Listener") }

                    FilledTonalButton(
                        onClick = { onRunRootAction("assistant") },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Root: Set Power-Button Assistant") }

                    FilledTonalButton(
                        onClick = { onRunRootAction("blur") },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Root: Force Enable Window Blurs") }

                    FilledTonalButton(
                        onClick = { onRunRootAction("secure") },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Root: Grant WRITE_SECURE_SETTINGS") }

                    FilledTonalButton(
                        onClick = { onRunRootAction("screencap") },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Screenshot, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Root: Capture Screen as Wall")
                    }

                    OutlinedButton(
                        onClick = { copyText("ADB Commands", PowerToolsBridge.buildAdbHelperCommands(context)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("copy_adb_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy ADB / Shizuku Commands")
                    }
                }
            }

            // 4. Third-party shortcut intents (Key Mapper, Tasker, Shortcut Launcher) & Release info
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Key Mapper & Shortcuts · v1.0.0", style = MaterialTheme.typography.titleMedium)
                    val intentList = buildString {
                        appendLine("com.aistudio.peelwall.rkvtzp.action.OPEN_LIVE_BLUR")
                        appendLine("com.aistudio.peelwall.rkvtzp.action.OPEN_INSTANT_RIPPLE")
                        appendLine("com.aistudio.peelwall.rkvtzp.action.OPEN_RIPPLE_STUDIO")
                        appendLine("com.aistudio.peelwall.rkvtzp.action.OPEN_STICKER_DRAWER")
                    }
                    Text(
                        text = intentList.trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { copyText("Shortcut Intents", intentList.trim()) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Intent Actions")
                    }
                }
            }
        }
    }
}
