package com.focusblock.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusblock.data.BlockState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpecificBlockingScreen(
    state: BlockState,
    onOpenApps: () -> Unit,
    onOpenWebsites: () -> Unit,
    onOpenKeywords: () -> Unit,
) {
    val appCount = state.blockedApps.size
    val siteCount = state.customDomains.size
    val keywordCount = state.keywords.size

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(
                    title = "Specific blocking",
                    subtitle = "Choose apps, websites, or keywords to block.",
                )
            }

            item {
                NavCard(
                    icon = Icons.Filled.Apps,
                    title = "Block apps",
                    subtitle = "$appCount ${if (appCount == 1) "app" else "apps"} blocked",
                    onClick = onOpenApps,
                    plainIcon = true,
                )
            }

            item {
                NavCard(
                    icon = Icons.Filled.Language,
                    title = "Block websites",
                    subtitle = "$siteCount ${if (siteCount == 1) "website" else "websites"} blocked",
                    onClick = onOpenWebsites,
                    plainIcon = true,
                )
            }

            item {
                NavCard(
                    icon = Icons.Filled.Tag,
                    title = "Block keywords",
                    subtitle = "$keywordCount ${if (keywordCount == 1) "keyword" else "keywords"} blocked",
                    onClick = onOpenKeywords,
                    plainIcon = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlockWebsitesScreen(
    state: BlockState,
    onBack: () -> Unit,
    onAddDomain: (String) -> Unit,
    onRemoveDomain: (String) -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val backHandlerRef = onBack
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    var domainInput by remember { mutableStateOf("") }

    fun addMultiple(raw: String) {
        raw.split(',', '\n', ';')
            .map { it.trim().removePrefix("https://").removePrefix("http://").removePrefix("www.") }
            .filter { it.isNotEmpty() }
            .take(50)
            .forEach { onAddDomain(it) }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { content ->
                addMultiple(content)
            }
        }
    }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(title = "Block websites")
            }

            item {
                GuideHeaderSection(
                    guideLines = listOf(
                        "1. Enter the domain name or URL without \"www.\"\n\nInstead of adding \"www.facebook.com\", just add \"facebook.com\"",
                        "2. If you want to block a specific webpage, copy-paste or enter the full URL. (For Example: \"reddit.com/r/google\")",
                        "• Multiple items can be added using comma separated values.",
                        "• Option to upload from csv (max 50 items).",
                    ),
                    inputLabel = "Enter URL here",
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BeamInputBar(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        placeholder = "Eg: facebook.com",
                        onSubmit = {
                            addMultiple(domainInput)
                            domainInput = ""
                        },
                        modifier = Modifier.weight(1f),
                    )
                    CsvPaperclipButton(
                        onClick = {
                            csvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                        },
                    )
                }
            }

            items(state.customDomains.sorted()) { domain ->
                ChipRow(text = domain, onRemove = { onRemoveDomain(domain) })
            }

            item {
                AntiMetalButton(
                    label = "Add",
                    onClick = {
                        addMultiple(domainInput)
                        domainInput = ""
                    },
                )
            }

            if (state.customDomains.isEmpty()) {
                item {
                    Text(
                        text = "No custom domains yet. Subdomains are blocked automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            item {
                Text(
                    text = "Turn off Private DNS (Settings > Network > Private DNS) and any browser's secure DNS, otherwise those lookups bypass the filter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlockKeywordsScreen(
    state: BlockState,
    onBack: () -> Unit,
    onAddKeyword: (String) -> Unit,
    onRemoveKeyword: (String) -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val backHandlerRef = onBack
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    var keywordInput by remember { mutableStateOf("") }

    fun addMultiple(raw: String) {
        raw.split(',', '\n', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(50)
            .forEach { onAddKeyword(it) }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { content ->
                addMultiple(content)
            }
        }
    }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(title = "Block keywords")
            }

            item {
                GuideHeaderSection(
                    guideLines = listOf(
                        "1) We recommend adding words/phrases containing a minimum of 5 characters for optimal blocking.",
                        "2) Don't add words which are commonly used. This will result in unwanted blocking. E.g. if you block the word \"hot\", then it will block any pages containing the words \"photo\", \"shot\" etc. as these words contain the word \"hot\"",
                        "3) Add phrases instead of words. E.g. instead of blocking \"hot\" add \"hotgirl\",\"hotvideo\",\"hotclips\" etc.",
                        "• Multiple items can be added using comma separated values.",
                        "• Option to upload from csv (max 50 items).",
                    ),
                    inputLabel = "Enter keyword here",
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BeamInputBar(
                        value = keywordInput,
                        onValueChange = { keywordInput = it },
                        placeholder = "Eg: hotgirl, hotvideo",
                        onSubmit = {
                            addMultiple(keywordInput)
                            keywordInput = ""
                        },
                        modifier = Modifier.weight(1f),
                    )
                    CsvPaperclipButton(
                        onClick = {
                            csvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                        },
                    )
                }
            }

            items(state.keywords.sorted()) { keyword ->
                ChipRow(text = keyword, onRemove = { onRemoveKeyword(keyword) })
            }

            item {
                AntiMetalButton(
                    label = "Add",
                    onClick = {
                        addMultiple(keywordInput)
                        keywordInput = ""
                    },
                )
            }

            if (state.keywords.isEmpty()) {
                item {
                    Text(
                        text = "Any domain containing one of these words is blocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideHeaderSection(
    guideLines: List<String>,
    inputLabel: String,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 9.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Guide",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.onBackground,
        )

        guideLines.forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 19.sp,
                color = scheme.onSurfaceVariant,
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = scheme.onBackground.copy(alpha = 0.12f),
        )

        Text(
            text = inputLabel,
            style = MaterialTheme.typography.labelLarge,
            color = scheme.onBackground,
        )
    }
}
