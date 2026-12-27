package com.focusblock.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.focusblock.data.AppEntry
import com.focusblock.data.BlockState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppsScreen(
    state: BlockState,
    apps: List<AppEntry>,
    onBack: () -> Unit,
    onToggleApp: (String, Boolean) -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val backHandlerRef = onBack
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                ScreenTitle(title = "Block apps")
            }

            item {
                BeamSearchBar(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search apps",
                )
            }

            items(filtered, key = { it.packageName }, contentType = { "app" }) { app ->
                val isBlocked = app.packageName in state.blockedApps
                AppCardRow(
                    packageName = app.packageName,
                    title = app.label,
                    subtitle = null,
                    onClick = { onToggleApp(app.packageName, !isBlocked) },
                ) {
                    GlassToggle(
                        checked = isBlocked,
                        onCheckedChange = { onToggleApp(app.packageName, it) },
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 9.dp)) {
                        Spacer(Modifier.width(0.dp))
                        Text(
                            "No apps match \"$query\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
