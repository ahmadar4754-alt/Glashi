package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.KisiEntry
import com.example.data.repository.VaultStorageStats
import com.example.ui.components.CitationEntryCard
import com.example.ui.components.KisiEntryDetailDialog
import com.example.ui.components.KisiEntryEditorDialog
import com.example.ui.components.KisiFormatters

@Composable
fun BankScreen(
    searchQuery: String,
    selectedCategory: String,
    categories: List<String>,
    entries: List<KisiEntry>,
    storageStats: VaultStorageStats,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSaveEntry: (Long, String, String, String, String, String, String) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onLoadSamplePack: () -> Unit,
    onNavigateToVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    var detailEntry by remember { mutableStateOf<KisiEntry?>(null) }
    var editingEntry by remember { mutableStateOf<KisiEntry?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val allCategories = remember(categories) { listOf("Semua") + categories }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("add_kisi_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Tambah kisi-kisi manual"
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Bank Kisi-Kisi Lokal",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${KisiFormatters.formatCount(storageStats.totalEntries)} soal • ${storageStats.totalModules} modul",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "${KisiFormatters.formatBytes(storageStats.totalUsedBytes)} / 10,00 GB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { storageStats.usageFraction.coerceAtLeast(0.005f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Hapus pencarian"
                                    )
                                }
                            }
                        },
                        placeholder = { Text("Cari pertanyaan, kode modul, atau kunci jawaban...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_search_input")
                    )
                }

                if (allCategories.size > 1) {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(allCategories) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { onCategorySelected(cat) },
                                    label = { Text(cat) },
                                    modifier = Modifier.testTag("category_chip_$cat")
                                )
                            }
                        }
                    }
                }

                if (entries.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_kisi_hero_1796692490907),
                                    contentDescription = stringResource(R.string.cd_hero_banner),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                )
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "Belum Ada Data Kisi-Kisi"
                                    } else {
                                        "Tidak Ada Hasil untuk \"$searchQuery\""
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "Impor ribuan baris dari Microsoft Excel (.xlsx), pulihkan pencadangan JSON, atau tambahkan entri secara manual."
                                    } else {
                                        "Coba gunakan kata kunci yang lebih singkat atau pilih kategori Semua."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (searchQuery.isBlank()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = onNavigateToVault,
                                            modifier = Modifier.testTag("bank_empty_import_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.FolderOpen,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Impor .xlsx")
                                        }
                                        OutlinedButton(
                                            onClick = onLoadSamplePack,
                                            modifier = Modifier.testTag("bank_empty_sample_button")
                                        ) {
                                            Text("Muat Contoh Ritel")
                                        }
                                    }
                                } else {
                                    TextButton(onClick = { onSearchQueryChange("") }) {
                                        Text("Reset Pencarian")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(entries, key = { it.id }) { entry ->
                        CitationEntryCard(
                            entry = entry,
                            onClick = { detailEntry = entry }
                        )
                    }
                }
            }
        }
    }

    detailEntry?.let { entry ->
        KisiEntryDetailDialog(
            entry = entry,
            onDismiss = { detailEntry = null },
            onEdit = {
                editingEntry = entry
                detailEntry = null
            },
            onDelete = {
                onDeleteEntry(entry.id)
                detailEntry = null
            }
        )
    }

    if (showAddDialog || editingEntry != null) {
        KisiEntryEditorDialog(
            initialEntry = editingEntry,
            onDismiss = {
                showAddDialog = false
                editingEntry = null
            },
            onSave = { id, kode, modul, cat, tanya, jawab, jelas ->
                onSaveEntry(id, kode, modul, cat, tanya, jawab, jelas)
                showAddDialog = false
                editingEntry = null
            }
        )
    }
}
