package com.originhooks.app.ui.material

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.originhooks.app.model.FeatureRegistry
import com.originhooks.app.model.FeatureRuntimeState
import com.originhooks.app.model.FeatureUnavailableReason
import com.originhooks.app.ui.AppIcons
import com.originhooks.app.ui.LocalAppStrings
import com.originhooks.app.ui.miuix.categoryAccent
import com.originhooks.app.ui.miuix.categoryIcon
import com.originhooks.app.ui.miuix.categoryTitle

@Composable
fun MaterialFeatureSearchDialog(
    features: List<FeatureRuntimeState>,
    onOpenSettings: (String) -> Unit,
    onForceStopPackages: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf<FeatureRuntimeState?>(null) }

    val q = query.trim().lowercase()
    val results = remember(features, q) {
        val visible = features.filter { !it.feature.hiddenFromList }
        if (q.isEmpty()) {
            visible
        } else {
            visible.filter { item ->
                val f = item.feature
                f.titleProvider(strings).lowercase().contains(q) ||
                    f.descriptionProvider(strings).lowercase().contains(q) ||
                    f.targetPackage.lowercase().contains(q) ||
                    f.targetAppLabel.lowercase().contains(q) ||
                    f.id.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            val active = detail
            Text(
                text = active?.feature?.titleProvider(strings) ?: strings.featureSearchBtnDesc,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            val active = detail
            if (active != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${categoryTitle(strings, active.feature.category)} • ${active.feature.targetPackage}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = active.feature.descriptionProvider(strings),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (active.unavailableReason == FeatureUnavailableReason.ORIGIN_OS7_ONLY) {
                        Text(
                            text = strings.featUgmpOsRestriction,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD97706),
                        )
                    }
                    if (active.feature.requiresLsposed) {
                        Text(
                            text = active.feature.lsposedInstructionProvider(strings),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (active.feature.hasSettings) {
                        TextButton(
                            onClick = {
                                detail = null
                                onOpenSettings(active.feature.id)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(strings.featureOpenSettings)
                        }
                    }
                    if (active.feature.requiresSystemUiRestart) {
                        TextButton(
                            onClick = { onForceStopPackages(listOf(FeatureRegistry.PKG_SYSTEMUI)) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(strings.actionRestartSystemUi)
                        }
                    }
                    TextButton(
                        onClick = { detail = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.back)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = strings.featureSearchHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        },
                    )
                    if (results.isEmpty()) {
                        Text(
                            text = strings.featureSearchNoResults,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            items(results, key = { it.feature.id }) { item ->
                                val unavailable = item.unavailableReason != null
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (item.feature.hasSettings) {
                                                onOpenSettings(item.feature.id)
                                            } else {
                                                detail = item
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (unavailable) {
                                            AppIcons.Info
                                        } else {
                                            categoryIcon(item.feature.category)
                                        },
                                        contentDescription = null,
                                        tint = if (unavailable) {
                                            Color(0xFFD97706)
                                        } else {
                                            categoryAccent(item.feature.category)
                                        },
                                        modifier = Modifier.padding(end = 10.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.feature.titleProvider(strings),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "${categoryTitle(strings, item.feature.category)} • ${item.feature.targetPackage}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (item.feature.hasSettings) {
                                        Icon(
                                            imageVector = AppIcons.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.done)
            }
        },
    )
}
