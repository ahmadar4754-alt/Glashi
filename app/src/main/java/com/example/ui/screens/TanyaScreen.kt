package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.KisiEntry
import com.example.ui.AnswerUiState
import com.example.ui.components.BasisBadge
import com.example.ui.components.CitationEntryCard
import com.example.ui.components.KisiEntryDetailDialog
import com.example.ui.components.KisiFormatters
import com.example.ui.theme.CyanBright
import com.example.ui.theme.DeepNavy
import java.io.File

@Composable
fun TanyaScreen(
    questionInput: String,
    attachedScreenshotPath: String?,
    answerState: AnswerUiState,
    totalEntries: Int,
    totalModules: Int,
    onQuestionChange: (String) -> Unit,
    onPickScreenshot: (android.net.Uri) -> Unit,
    onRemoveScreenshot: () -> Unit,
    onSubmitQuestion: () -> Unit,
    onLoadSamplePack: () -> Unit,
    onNavigateToVault: () -> Unit,
    onResetAnswer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickScreenshot(uri)
        }
    }

    var selectedCitation by remember { mutableStateOf<KisiEntry?>(null) }

    val isBusy = answerState is AnswerUiState.ExtractingScreenshot ||
        answerState is AnswerUiState.SearchingLocalBank ||
        answerState is AnswerUiState.AnalyzingWithAi

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = DeepNavy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(DeepNavy, Color(0xFF123B58))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "KisiAI v2.0",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Penjawab Soal Berbasis Bank Kisi-Kisi Lokal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFBAE6FD)
                                    )
                                }
                                Surface(
                                    color = Color(0x2622D3EE),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0x4D22D3EE))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LibraryBooks,
                                            contentDescription = null,
                                            tint = CyanBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${KisiFormatters.formatCount(totalEntries)} Kisi • $totalModules Modul",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            if (totalEntries == 0) {
                                Surface(
                                    color = Color(0x1FFFFFFF),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Bank kisi-kisi lokal Anda masih kosong. Impor file .xlsx/.json atau muat 12 soal contoh ritel untuk menguji sitasi lokal.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE2E8F0)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilledTonalButton(
                                                onClick = onNavigateToVault,
                                                modifier = Modifier.testTag("hero_goto_vault_button")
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
                                                border = BorderStroke(1.dp, Color(0x80BAE6FD)),
                                                modifier = Modifier.testTag("hero_load_sample_button")
                                            ) {
                                                Text(
                                                    text = "Muat 12 Contoh",
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Ajukan Soal Teks atau Screenshot",
                            style = MaterialTheme.typography.titleMedium
                        )

                        OutlinedTextField(
                            value = questionInput,
                            onValueChange = onQuestionChange,
                            label = { Text("Tulis / tempel pertanyaan ujian atau evaluasi") },
                            placeholder = {
                                Text("Contoh: Apa syarat utama pelanggan dapat melakukan retur barang di toko?")
                            },
                            minLines = 3,
                            maxLines = 6,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("question_input")
                        )

                        AnimatedVisibility(visible = attachedScreenshotPath != null) {
                            if (attachedScreenshotPath != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    AsyncImage(
                                        model = File(attachedScreenshotPath),
                                        contentDescription = stringResource(R.string.cd_screenshot_preview),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                    )
                                    IconButton(
                                        onClick = onRemoveScreenshot,
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(48.dp)
                                            .background(
                                                color = Color(0xB30F172A),
                                                shape = CircleShape
                                            )
                                            .testTag("remove_screenshot_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_remove_screenshot),
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pick_screenshot_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (attachedScreenshotPath == null) "Screenshot" else "Ganti Foto")
                            }

                            Button(
                                onClick = onSubmitQuestion,
                                enabled = !isBusy && (questionInput.isNotBlank() || attachedScreenshotPath != null),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("submit_question_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Jawab Soal")
                            }
                        }
                    }
                }
            }

            when (answerState) {
                AnswerUiState.Idle -> {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_kisi_hero_1796692490907),
                                    contentDescription = stringResource(R.string.cd_hero_banner),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Sitasi Terarah Tanpa Halusinasi",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "KisiAI membaca teks soal atau tangkapan layar Anda, mencocokkannya dengan indeks FTS4 di perangkat, lalu menyusun jawaban disertai kode modul resmi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                AnswerUiState.ExtractingScreenshot,
                AnswerUiState.SearchingLocalBank,
                is AnswerUiState.AnalyzingWithAi -> {
                    val stageText = when (answerState) {
                        AnswerUiState.ExtractingScreenshot ->
                            "Tahap 1/3: Membaca teks & opsi pada tangkapan layar..."
                        AnswerUiState.SearchingLocalBank ->
                            "Tahap 2/3: Mencari referensi di Bank Kisi-Kisi Lokal..."
                        is AnswerUiState.AnalyzingWithAi ->
                            "Tahap 3/3: Menyusun jawaban (${answerState.matchedLocalCount} referensi ditemukan)..."
                        else -> ""
                    }
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                Column {
                                    Text(
                                        text = "Memproses Soal",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = stageText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                is AnswerUiState.Error -> {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = "Kesalahan",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = "Analisis Gagal",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Text(
                                    text = answerState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onSubmitQuestion,
                                        modifier = Modifier.testTag("retry_answer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Coba Lagi")
                                    }
                                    TextButton(onClick = onResetAnswer) {
                                        Text("Tutup")
                                    }
                                }
                            }
                        }
                    }
                }

                is AnswerUiState.Success -> {
                    val res = answerState.result
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("answer_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BasisBadge(
                                    statusBasis = res.statusBasis,
                                    confidenceLabel = res.tingkatKeyakinan
                                )

                                if (res.ringkasanSoal.isNotBlank()) {
                                    Text(
                                        text = "Soal Terdeteksi: ${res.ringkasanSoal}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "JAWABAN AKURAT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = res.jawabanUtama,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                if (res.penjelasan.isNotBlank()) {
                                    HorizontalDivider()
                                    Text(
                                        text = "Pembahasan",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = res.penjelasan,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (res.citedEntries.isNotEmpty()) {
                        item {
                            Text(
                                text = "Sitasi Modul Lokal (${res.citedEntries.size})",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(res.citedEntries, key = { it.id }) { citation ->
                            CitationEntryCard(
                                entry = citation,
                                onClick = { selectedCitation = citation }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedCitation?.let { entry ->
        KisiEntryDetailDialog(
            entry = entry,
            onDismiss = { selectedCitation = null }
        )
    }
}
