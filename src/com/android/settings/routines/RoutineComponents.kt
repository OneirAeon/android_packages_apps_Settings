/*
 * Copyright (C) 2025-2026 AxionOS
 * Copyright (C) 2026 OneirAeon
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.android.settings.routines

import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun AxionScaffold(
    title: String,
    onBackClick: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = title) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
        content = content,
    )
}

internal class PreferenceGroupScope {
    val items = mutableListOf<@Composable () -> Unit>()

    fun item(content: @Composable () -> Unit) {
        items.add(content)
    }
}

@Composable
internal fun PreferenceGroup(
    title: String? = null,
    content: PreferenceGroupScope.() -> Unit,
) {
    val scope = remember(content) { PreferenceGroupScope().apply(content) }
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!title.isNullOrEmpty()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                scope.items.forEach { itemComposable ->
                    itemComposable()
                }
            }
        }
    }
}

@Composable
internal fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
internal fun SecureSettingSwitch(
    settingKey: String,
    title: String,
    summary: String? = null,
    icon: ImageVector? = null,
    defaultValue: Boolean = false,
) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val defaultInt = if (defaultValue) 1 else 0

    var checked by remember(settingKey) {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                resolver, settingKey, defaultInt, UserHandle.USER_CURRENT,
            ) == 1
        )
    }

    DisposableEffect(settingKey) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                checked = Settings.Secure.getIntForUser(
                    resolver, settingKey, defaultInt, UserHandle.USER_CURRENT,
                ) == 1
            }
        }
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(settingKey),
            false,
            observer,
            UserHandle.USER_CURRENT,
        )
        onDispose { resolver.unregisterContentObserver(observer) }
    }

    val toggle: (Boolean) -> Unit = { newValue ->
        checked = newValue
        Settings.Secure.putIntForUser(
            resolver, settingKey, if (newValue) 1 else 0, UserHandle.USER_CURRENT,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { toggle(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (!summary.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        ExpressiveSwitch(checked = checked, onCheckedChange = toggle)
    }
}

@Composable
internal fun ClickablePreference(
    title: String,
    summary: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (!summary.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal enum class AppFilter {
    LAUNCHABLE_ONLY,
    NO_OVERLAYS,
}

internal data class RoutineAppEntry(
    val packageName: String,
    val label: String,
)

@Composable
internal fun rememberFilteredAppList(
    query: String,
    vararg filters: AppFilter,
): State<List<RoutineAppEntry>> {
    val context = LocalContext.current
    val allAppsState = remember { mutableStateOf<List<RoutineAppEntry>>(emptyList()) }
    val filterSet = remember(filters.contentHashCode()) { filters.toSet() }

    LaunchedEffect(context, filterSet) {
        val loaded = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launchablePkgs = if (AppFilter.LAUNCHABLE_ONLY in filterSet) {
                val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                pm.queryIntentActivities(mainIntent, 0)
                    .mapNotNull { it.activityInfo?.packageName }
                    .toSet()
            } else {
                null
            }
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .asSequence()
                .filter { info ->
                    if (AppFilter.NO_OVERLAYS in filterSet && info.isResourceOverlay) {
                        return@filter false
                    }
                    if (launchablePkgs != null && info.packageName !in launchablePkgs) {
                        return@filter false
                    }
                    true
                }
                .map { info ->
                    RoutineAppEntry(
                        packageName = info.packageName,
                        label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
                            ?: info.packageName,
                    )
                }
                .sortedBy { it.label.lowercase() }
                .toList()
        }
        allAppsState.value = loaded
    }

    val filtered = remember(allAppsState.value, query) {
        val q = query.trim().lowercase()
        mutableStateOf(
            if (q.isEmpty()) {
                allAppsState.value
            } else {
                allAppsState.value.filter {
                    it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                }
            }
        )
    }
    return filtered
}
