package com.ingilizce.mikro.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ingilizce.mikro.data.NewPhrase
import com.ingilizce.mikro.data.PhraseRepository

/**
 * Add phrases one by one or by pasting a list ("English – Türkçe" per line).
 * Phrases whose English text already exists are never added.
 */
@Composable
fun AddPhraseDialog(
    existingCategories: List<String>,
    onDismiss: () -> Unit,
    onAdded: () -> Unit,
) {
    val context = LocalContext.current
    var bulk by remember { mutableStateOf(false) }
    var english by remember { mutableStateOf("") }
    var turkish by remember { mutableStateOf("") }
    var pronunciation by remember { mutableStateOf("") }
    var bulkText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PhraseRepository.DEFAULT_CATEGORY) }
    var level by remember { mutableIntStateOf(1) }

    val singleDuplicate = remember(english) {
        english.isNotBlank() && PhraseRepository.isDuplicate(context, english)
    }
    val preview = remember(bulkText) { PhraseRepository.parseBulk(context, bulkText) }

    val canSave = if (bulk) {
        preview.fresh.isNotEmpty()
    } else {
        english.isNotBlank() && turkish.isNotBlank() && !singleDuplicate
    }

    fun save() {
        val items = if (bulk) {
            preview.fresh.map { it.copy(category = category, level = level) }
        } else {
            listOf(NewPhrase(english, turkish, category, level, pronunciation))
        }
        val result = PhraseRepository.addAll(context, items)
        val skipped = result.duplicates + if (bulk) preview.duplicates.size else 0
        val msg = buildString {
            append("${result.added} kalıp eklendi")
            if (skipped > 0) append(", $skipped tanesi zaten vardı (alınmadı)")
        }
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        onAdded()
        onDismiss()
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Yeni kalıp", style = MaterialTheme.typography.headlineSmall)
                Segmented("Tek tek", "Toplu yapıştır", rightSelected = bulk) { bulk = it }

                if (!bulk) {
                    OutlinedTextField(
                        value = english,
                        onValueChange = { english = it },
                        label = { Text("İngilizce *") },
                        isError = singleDuplicate,
                        supportingText = if (singleDuplicate) {
                            { Text("Bu kalıp zaten listede, tekrar eklenmez.") }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = turkish,
                        onValueChange = { turkish = it },
                        label = { Text("Türkçe anlamı *") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = pronunciation,
                        onValueChange = { pronunciation = it },
                        label = { Text("Okunuş (isteğe bağlı)") },
                        placeholder = { Text("ör. vat daz dis vörd miin?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                } else {
                    Text(
                        "Her satıra bir kalıp: İngilizce – Türkçe. İstersen üçüncü kısım olarak okunuşu da ekle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = bulkText,
                        onValueChange = { bulkText = it },
                        placeholder = {
                            Text("I didn't catch that. – Onu anlayamadım.\nNow I understand. – Şimdi anladım.")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                    if (bulkText.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${preview.fresh.size} yeni kalıp eklenecek",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (preview.duplicates.isNotEmpty()) {
                                Text(
                                    "${preview.duplicates.size} tanesi zaten var, alınmayacak: " +
                                        preview.duplicates.take(4).joinToString(", ") +
                                        if (preview.duplicates.size > 4) "…" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (preview.invalid.isNotEmpty()) {
                                Text(
                                    "${preview.invalid.size} satır okunamadı (\"İngilizce – Türkçe\" biçiminde değil)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }

                Text("Kategori", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((listOf(PhraseRepository.DEFAULT_CATEGORY) + existingCategories).distinct()) { c ->
                        Pill(c, c == category) { category = c }
                    }
                }

                Text("Seviye", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { v -> Pill(levelLabel(v), level == v) { level = v } }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) { Text("Vazgeç") }
                    Button(onClick = { save() }, enabled = canSave, shape = RoundedCornerShape(14.dp)) {
                        Text(if (bulk && preview.fresh.isNotEmpty()) "${preview.fresh.size} kalıbı ekle" else "Ekle")
                    }
                }
            }
        }
    }
}
