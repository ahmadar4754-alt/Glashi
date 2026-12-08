package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.KisiEntry
import com.example.ui.theme.AmberCitation
import com.example.ui.theme.AmberContainerLight
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainerLight
import com.example.ui.theme.EmeraldContainerLight
import com.example.ui.theme.EmeraldVerified
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object KisiFormatters {
    private val indonesiaLocale = Locale("id", "ID")

    fun formatCount(value: Int): String =
        NumberFormat.getIntegerInstance(indonesiaLocale).format(value)

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(indonesiaLocale, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(indonesiaLocale, "%.2f MB", mb)
        val gb = mb / 1024.0
        return String.format(indonesiaLocale, "%.2f GB", gb)
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", indonesiaLocale)
        return sdf.format(Date(millis))
    }
}

@Composable
fun BasisBadge(
    statusBasis: String,
    confidenceLabel: String,
    modifier: Modifier = Modifier
) {
    val (bgColor, fgColor, icon, label) = when (statusBasis) {
        "TERVERIFIKASI_LOKAL" -> Quadruple(
            EmeraldContainerLight,
            EmeraldVerified,
            Icons.Rounded.Verified,
            "Terverifikasi Bank Kisi-Kisi"
        )
        "SEBAGIAN_RELEVAN" -> Quadruple(
            CyanContainerLight,
            CyanAccent,
            Icons.Rounded.MenuBook,
            "Relevan Sebagian (Kisi-Kisi)"
        )
        else -> Quadruple(
            AmberContainerLight,
            AmberCitation,
            Icons.Rounded.WarningAmber,
            "Pengetahuan Umum AI"
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = bgColor,
            shape = RoundedCornerShape(999.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = fgColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(999.dp)
        ) {
            Text(
                text = "Keyakinan: $confidenceLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun CitationEntryCard(
    entry: KisiEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = entry.kodeModul,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = entry.kategori,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.modulName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.pertanyaan,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Kunci: ${entry.jawaban}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun KisiEntryDetailDialog(
    entry: KisiEntry,
    onDismiss: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${entry.kodeModul} • ${entry.kategori}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = entry.modulName,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pertanyaan / Indikator",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.pertanyaan,
                    style = MaterialTheme.typography.bodyLarge
                )
                HorizontalDivider()
                Text(
                    text = "Jawaban Resmi",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = entry.jawaban,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (entry.penjelasan.isNotBlank()) {
                    HorizontalDivider()
                    Text(
                        text = "Penjelasan & Referensi",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = entry.penjelasan,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                HorizontalDivider()
                Text(
                    text = "Sumber: ${entry.sumberFile}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onEdit != null) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_entry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Ubah",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ubah")
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_detail_button")
                ) {
                    Text("Tutup")
                }
            }
        },
        dismissButton = {
            if (onDelete != null) {
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("delete_entry_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Hapus",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hapus")
                }
            }
        }
    )
}

@Composable
fun KisiEntryEditorDialog(
    initialEntry: KisiEntry?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        kodeModul: String,
        modulName: String,
        kategori: String,
        pertanyaan: String,
        jawaban: String,
        penjelasan: String
    ) -> Unit
) {
    var kodeModul by remember(initialEntry) { mutableStateOf(initialEntry?.kodeModul ?: "") }
    var modulName by remember(initialEntry) { mutableStateOf(initialEntry?.modulName ?: "") }
    var kategori by remember(initialEntry) { mutableStateOf(initialEntry?.kategori ?: "Umum") }
    var pertanyaan by remember(initialEntry) { mutableStateOf(initialEntry?.pertanyaan ?: "") }
    var jawaban by remember(initialEntry) { mutableStateOf(initialEntry?.jawaban ?: "") }
    var penjelasan by remember(initialEntry) { mutableStateOf(initialEntry?.penjelasan ?: "") }

    val canSave = pertanyaan.isNotBlank() && jawaban.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialEntry == null) "Tambah Kisi-Kisi Baru" else "Perbarui Kisi-Kisi",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = kodeModul,
                    onValueChange = { kodeModul = it },
                    label = { Text("Kode Modul (opsional)") },
                    placeholder = { Text("cth: SOP-POS-01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_kode_modul")
                )
                OutlinedTextField(
                    value = modulName,
                    onValueChange = { modulName = it },
                    label = { Text("Nama Modul / Topik") },
                    placeholder = { Text("cth: Prosedur Retur Kasir") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_modul_name")
                )
                OutlinedTextField(
                    value = kategori,
                    onValueChange = { kategori = it },
                    label = { Text("Kategori") },
                    placeholder = { Text("cth: Ritel & Kasir") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_kategori")
                )
                OutlinedTextField(
                    value = pertanyaan,
                    onValueChange = { pertanyaan = it },
                    label = { Text("Pertanyaan / Soal Kisi-Kisi *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("editor_pertanyaan")
                )
                OutlinedTextField(
                    value = jawaban,
                    onValueChange = { jawaban = it },
                    label = { Text("Jawaban Resmi *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("editor_jawaban")
                )
                OutlinedTextField(
                    value = penjelasan,
                    onValueChange = { penjelasan = it },
                    label = { Text("Penjelasan / Dasar Aturan") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("editor_penjelasan")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialEntry?.id ?: 0L,
                        kodeModul,
                        modulName,
                        kategori,
                        pertanyaan,
                        jawaban,
                        penjelasan
                    )
                },
                enabled = canSave,
                modifier = Modifier.testTag("editor_save_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("editor_cancel_button")
            ) {
                Text("Batal")
            }
        }
    )
}
