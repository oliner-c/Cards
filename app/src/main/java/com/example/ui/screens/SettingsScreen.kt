package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.FuriganaMode
import com.example.data.model.SchedulerType
import com.example.data.model.ThemeMode
import com.example.ui.SyncStatus
import com.example.ui.components.WashiPaperCard
import com.example.ui.i18n.LocalAppStrings
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    currentUser: FirebaseUser?,
    syncStatus: SyncStatus,
    isAuthLoading: Boolean,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSchedulerChange: (SchedulerType) -> Unit,
    onRetentionChange: (Float) -> Unit,
    onLearningStepsChange: (String) -> Unit,
    onFuriganaModeChange: (FuriganaMode) -> Unit,
    onShowRomajiChange: (Boolean) -> Unit,
    onAutoAudioChange: (Boolean) -> Unit,
    onDailyNewLimitChange: (Int) -> Unit,
    onDailyReviewLimitChange: (Int) -> Unit,
    onExportTsv: () -> Unit,
    onImportTsv: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    ttsEngineLabel: String,
    onOpenSystemTtsSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var stepsDraft by remember(prefs.learningStepsMinutes) { mutableStateOf(prefs.learningStepsMinutes) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = s.settingsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // Appearance & Language
            item {
                WashiPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = s.sectionAppearance,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(text = s.themeLabel, style = MaterialTheme.typography.labelLarge)
                        val themes = listOf(
                            ThemeMode.SYSTEM to s.themeSystem,
                            ThemeMode.LIGHT to s.themeLight,
                            ThemeMode.DARK to s.themeDark
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            themes.forEachIndexed { idx, (mode, label) ->
                                SegmentedButton(
                                    selected = prefs.themeMode == mode,
                                    onClick = { onThemeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, themes.size),
                                    modifier = Modifier.testTag("theme_${mode.code.lowercase()}")
                                ) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }

                        Text(text = s.languageLabel, style = MaterialTheme.typography.labelLarge)
                        val langs = listOf(
                            AppLanguage.SYSTEM to s.langSystem,
                            AppLanguage.RU to "RU",
                            AppLanguage.EN to "EN",
                            AppLanguage.JA to "日本語"
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            langs.forEachIndexed { idx, (lang, label) ->
                                SegmentedButton(
                                    selected = prefs.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, langs.size),
                                    modifier = Modifier.testTag("lang_${lang.code.lowercase()}")
                                ) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // SRS Engine Settings
            item {
                WashiPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = s.sectionSrs,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(text = s.schedulerLabel, style = MaterialTheme.typography.labelLarge)
                        val engines = listOf(
                            SchedulerType.FSRS_V5 to "FSRS v5",
                            SchedulerType.SM2 to "SM-2"
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            engines.forEachIndexed { idx, (engine, label) ->
                                SegmentedButton(
                                    selected = prefs.schedulerType == engine,
                                    onClick = { onSchedulerChange(engine) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, engines.size),
                                    modifier = Modifier.testTag("scheduler_${engine.code.lowercase()}")
                                ) {
                                    Text(label)
                                }
                            }
                        }
                        Text(
                            text = if (prefs.schedulerType == SchedulerType.FSRS_V5) s.schedulerFsrsDesc else s.schedulerSm2Desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (prefs.schedulerType == SchedulerType.FSRS_V5) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(s.desiredRetentionLabel, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = "${(prefs.desiredRetention * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = prefs.desiredRetention,
                                    onValueChange = onRetentionChange,
                                    valueRange = 0.75f..0.97f,
                                    modifier = Modifier.testTag("retention_slider")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = stepsDraft,
                                onValueChange = { stepsDraft = it },
                                label = { Text(s.learningStepsLabel) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onLearningStepsChange(stepsDraft) }) {
                                Text(s.save)
                            }
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(s.dailyNewLimitLabel, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "${prefs.dailyNewLimit}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = prefs.dailyNewLimit.toFloat(),
                                onValueChange = { onDailyNewLimitChange(it.toInt()) },
                                valueRange = 5f..100f
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(s.dailyReviewLimitLabel, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "${prefs.dailyReviewLimit}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = prefs.dailyReviewLimit.toFloat(),
                                onValueChange = { onDailyReviewLimitChange(it.toInt()) },
                                valueRange = 20f..500f
                            )
                        }
                    }
                }
            }

            // Japanese Display Settings
            item {
                WashiPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = s.sectionDisplay,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(text = s.furiganaLabel, style = MaterialTheme.typography.labelLarge)
                        val fModes = listOf(
                            FuriganaMode.ALWAYS to s.furiganaAlways,
                            FuriganaMode.BACK_ONLY to s.furiganaBackOnly,
                            FuriganaMode.HIDDEN to s.furiganaHidden
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            fModes.forEachIndexed { idx, (mode, label) ->
                                SegmentedButton(
                                    selected = prefs.furiganaMode == mode,
                                    onClick = { onFuriganaModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, fModes.size)
                                ) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.showRomajiLabel, style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = prefs.showRomaji,
                                onCheckedChange = onShowRomajiChange,
                                modifier = Modifier.testTag("switch_romaji")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.autoAudioLabel, style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = prefs.autoPlayAudio,
                                onCheckedChange = onAutoAudioChange,
                                modifier = Modifier.testTag("switch_auto_audio")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.systemTtsLabel, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = ttsEngineLabel.ifBlank { s.systemTtsDefaultValue },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onOpenSystemTtsSettings,
                                modifier = Modifier.testTag("open_system_tts_settings_button")
                            ) {
                                Text(s.openSystemTtsSettings)
                            }
                        }
                    }
                }
            }

            // Data Import/Export & Optional Cloud Sync
            item {
                WashiPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = s.sectionDataCloud,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onImportTsv,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_tsv_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.importTsv, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onExportTsv,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_tsv_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.exportTsv, maxLines = 1)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (currentUser != null) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = if (currentUser != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = s.cloudTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (currentUser == null) {
                            Text(
                                text = s.cloudSubtitleSignedOut,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onSignInGoogle,
                                enabled = !isAuthLoading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_sign_in_button")
                            ) {
                                if (isAuthLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(s.signInWithGoogle)
                                }
                            }
                        } else {
                            Text(
                                text = String.format(
                                    s.cloudSubtitleSignedIn,
                                    currentUser.email ?: currentUser.displayName ?: currentUser.uid.take(8)
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val syncTimeText = if (prefs.lastCloudSyncAtMillis > 0L) {
                                val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault())
                                String.format(s.lastSyncedFormat, fmt.format(Date(prefs.lastCloudSyncAtMillis)))
                            } else {
                                s.neverSynced
                            }
                            Text(
                                text = syncTimeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onSyncNow,
                                    enabled = syncStatus !is SyncStatus.Syncing,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cloud_sync_now_button")
                                ) {
                                    if (syncStatus is SyncStatus.Syncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(s.syncing, maxLines = 1)
                                    } else {
                                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.syncNow, maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("cloud_sign_out_button")
                                ) {
                                    Text(s.signOut)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
