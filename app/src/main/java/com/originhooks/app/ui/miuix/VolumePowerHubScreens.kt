package com.originhooks.app.ui.miuix

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.originhooks.app.ui.AppIcons
import com.originhooks.app.ui.LocalAppStrings
import com.originhooks.app.ui.adaptive.Card
import com.originhooks.app.ui.adaptive.HorizontalDivider
import com.originhooks.app.ui.adaptive.Scaffold
import com.originhooks.app.ui.adaptive.SmallTitle
import com.originhooks.app.ui.adaptive.SwitchPreference
import com.originhooks.app.ui.adaptive.TopAppBar
import com.originhooks.app.ui.theme.originTopBarColor
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Build 211: top-level "Volume panel settings" container row.
 * Keeps child feature IDs/prefs untouched while grouping safe-media-volume unlock and AOSP volume panel.
 */
@Composable
fun VolumePanelSettingsScreen(
    volumeUnlockEnabled: Boolean,
    volumeUnlockScopeGranted: Boolean,
    aospVolumeEnabled: Boolean,
    aospVolumeScopeGranted: Boolean,
    onToggleVolumeUnlock: (Boolean) -> Unit,
    onToggleAospVolume: (Boolean) -> Unit,
    onForceStopSystemUi: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                color = originTopBarColor(),
                title = strings.volumePanelSettingsTitle,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = AppIcons.Back,
                            contentDescription = strings.back,
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 20.dp,
                start = 12.dp,
                end = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HubFooterHint(text = strings.volumePanelSettingsDesc)
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        title = strings.volumeUnlockToggleTitle,
                        summary = strings.featSafeMediaVolumeDesc,
                        checked = volumeUnlockEnabled,
                        enabled = volumeUnlockScopeGranted,
                        onCheckedChange = onToggleVolumeUnlock,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SimpleStatusRow(
                        label = "System Framework (system)",
                        value = if (volumeUnlockScopeGranted) strings.bgNetScopeReady else strings.bgNetScopeMissing,
                        color = if (volumeUnlockScopeGranted) {
                            androidx.compose.ui.graphics.Color(0xFF2E9E5B)
                        } else {
                            androidx.compose.ui.graphics.Color(0xFFD97706)
                        },
                    )
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        title = strings.featAospVolumeTitle,
                        summary = strings.featAospVolumeDesc,
                        checked = aospVolumeEnabled,
                        enabled = aospVolumeScopeGranted,
                        onCheckedChange = onToggleAospVolume,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SimpleStatusRow(
                        label = "SystemUI (com.android.systemui)",
                        value = if (aospVolumeScopeGranted) strings.bgNetScopeReady else strings.bgNetScopeMissing,
                        color = if (aospVolumeScopeGranted) {
                            androidx.compose.ui.graphics.Color(0xFF2E9E5B)
                        } else {
                            androidx.compose.ui.graphics.Color(0xFFD97706)
                        },
                    )
                }
            }
            item {
                HubFooterHint(text = strings.volumePowerRestartNote)
            }
            item {
                TextButton(
                    text = strings.actionRestartSystemUi,
                    onClick = onForceStopSystemUi,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Build 211: top-level "Power menu" container row.
 * Hosts the AOSP power menu switch and opens the existing Power Menu+ settings screen.
 */
@Composable
fun PowerMenuHubSettingsScreen(
    aospPowerEnabled: Boolean,
    aospPowerScopeGranted: Boolean,
    plusEnabled: Boolean,
    plusScopeGranted: Boolean,
    plusSystemScopeGranted: Boolean,
    plusSystemUiScopeGranted: Boolean,
    plusSystemUiPluginScopeGranted: Boolean,
    onToggleAospPower: (Boolean) -> Unit,
    onTogglePlus: (Boolean) -> Unit,
    onForceStopSystemUi: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var openPlus by rememberSaveable { mutableStateOf(false) }

    if (openPlus) {
        PowerMenuSettingsScreen(
            isFeatureEnabled = plusEnabled,
            isSystemScopeGranted = plusSystemScopeGranted,
            isSystemUiScopeGranted = plusSystemUiScopeGranted,
            isSystemUiPluginScopeGranted = plusSystemUiPluginScopeGranted,
            onBack = { openPlus = false },
        )
        return
    }

    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                color = originTopBarColor(),
                title = strings.powerMenuHubTitle,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = AppIcons.Back,
                            contentDescription = strings.back,
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 20.dp,
                start = 12.dp,
                end = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HubFooterHint(text = strings.powerMenuHubDesc)
            }
            item {
                SmallTitle(text = strings.featAospPowerTitle)
                Card(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        title = strings.powerMenuAospToggleTitle,
                        summary = strings.featAospPowerDesc,
                        checked = aospPowerEnabled,
                        enabled = aospPowerScopeGranted,
                        onCheckedChange = onToggleAospPower,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SimpleStatusRow(
                        label = "SystemUI (com.android.systemui)",
                        value = if (aospPowerScopeGranted) strings.bgNetScopeReady else strings.bgNetScopeMissing,
                        color = if (aospPowerScopeGranted) {
                            androidx.compose.ui.graphics.Color(0xFF2E9E5B)
                        } else {
                            androidx.compose.ui.graphics.Color(0xFFD97706)
                        },
                    )
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        title = strings.featPowerMenuTitle,
                        summary = strings.featPowerMenuDesc,
                        checked = plusEnabled,
                        enabled = plusScopeGranted,
                        onCheckedChange = onTogglePlus,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openPlus = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.featureOpenSettings,
                                style = MiuixTheme.textStyles.body1,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.powerMenuPlusRowDesc,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            item {
                HubFooterHint(text = strings.volumePowerRestartNote)
            }
            item {
                TextButton(
                    text = strings.actionRestartSystemUi,
                    onClick = onForceStopSystemUi,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun HubFooterHint(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
    )
}
