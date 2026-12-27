package com.focusblock.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.focusblock.data.BlockState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WebScreen(
    state: BlockState,
    onBack: () -> Unit,
    onToggleFilter: (Boolean) -> Unit,
    onToggleAdult: (Boolean) -> Unit,
    onAddDomain: (String) -> Unit,
    onRemoveDomain: (String) -> Unit,
    onAddKeyword: (String) -> Unit,
    onRemoveKeyword: (String) -> Unit,
) {
    var domainInput by remember { mutableStateOf("") }
    var keywordInput by remember { mutableStateOf("") }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    text = "Blocked websites",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        item {
            ToggleCard(
                icon = ModernIcons.Dns,
                tint = MaterialTheme.colorScheme.primary,
                title = "DNS filtering",
                subtitle = "On-device DNS filter. No traffic leaves your phone and nothing is logged.",
                checked = state.siteFilterEnabled,
                onCheckedChange = onToggleFilter,
            )
        }

        item {
            ToggleCard(
                icon = ModernIcons.Shield,
                tint = MaterialTheme.colorScheme.error,
                title = "Adult domains",
                subtitle = "Blocks the built-in list of adult sites and their subdomains.",
                checked = state.adultBlockEnabled,
                onCheckedChange = onToggleAdult,
            )
        }

        item { SectionLabel("Your websites") }

        item {
            AddField(
                value = domainInput,
                onValueChange = { domainInput = it },
                placeholder = "example.com",
                onAdd = {
                    onAddDomain(domainInput)
                    domainInput = ""
                },
            )
        }

        items(state.customDomains.sorted()) { domain ->
            ChipRow(text = domain, onRemove = { onRemoveDomain(domain) })
        }

        if (state.customDomains.isEmpty()) {
            item { EmptyHint("No custom domains yet. Subdomains are blocked automatically.") }
        }

        item { SectionLabel("Keywords") }

        item {
            AddField(
                value = keywordInput,
                onValueChange = { keywordInput = it },
                placeholder = "casino",
                onAdd = {
                    onAddKeyword(keywordInput)
                    keywordInput = ""
                },
            )
        }

        items(state.keywords.sorted()) { keyword ->
            ChipRow(text = keyword, onRemove = { onRemoveKeyword(keyword) })
        }

        if (state.keywords.isEmpty()) {
            item { EmptyHint("Any domain containing one of these words is blocked.") }
        }

        item {
            Text(
                text = "Turn off Private DNS (Settings > Network > Private DNS) and any browser's secure DNS, otherwise those lookups bypass the filter.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 9.dp, end = 9.dp, top = 12.dp),
            )
        }
    }
    }
}

@Composable
private fun AddField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrimitiveInputField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = onAdd,
            enabled = value.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .padding(start = 8.dp)
                .height(48.dp),
        ) {
            Text("Add")
        }
    }
}
