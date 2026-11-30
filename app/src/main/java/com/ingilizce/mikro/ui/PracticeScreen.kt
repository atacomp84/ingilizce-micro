package com.ingilizce.mikro.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ingilizce.mikro.data.PhraseRepository
import com.ingilizce.mikro.data.SrsStore
import com.ingilizce.mikro.speech.Speaker
import com.ingilizce.mikro.widget.LearnWidget
import kotlin.random.Random

@Composable
fun PracticeScreen(speaker: Speaker) {
    val context = LocalContext.current
    val phrases = remember { PhraseRepository.all(context) }

    var current by remember { mutableStateOf(SrsStore.nextAndMark(context, phrases)) }
    var revealed by remember { mutableStateOf(false) }
    var trToEn by remember { mutableStateOf(Random.nextInt(3) != 0) }
    var version by remember { mutableIntStateOf(0) }
    val stats = remember(version) { SrsStore.stats(context, phrases) }
    var widgetPlaced by remember { mutableStateOf(LearnWidget.hasWidgets(context)) }

    fun answer(correct: Boolean) {
        current?.let { SrsStore.answer(context, it.id, correct) }
        current = SrsStore.nextAndMark(context, phrases)
        revealed = false
        trToEn = Random.nextInt(3) != 0
        version++
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!widgetPlaced) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ana ekrana widget ekle", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Asıl çalışma widget'tan döner: telefonu her açtığında bir kalıp görürsün, " +
                            "cevabı tek dokunuşla açarsın.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(onClick = {
                        val ok = LearnWidget.requestPin(context)
                        if (ok) {
                            widgetPlaced = true
                        } else {
                            Toast.makeText(
                                context,
                                "Ana ekranda boş bir yere basılı tut → Widget'lar → İngilizce Mikro",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }) { Text("Widget'ı ekle") }
                }
            }
        }

        Text("Bugünkü durum", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatChip("Öğrenilen", "${stats.learned}/${phrases.size}")
            StatChip("Tekrar", "${stats.due}")
            StatChip("Yeni", "${stats.fresh}")
        }
        LinearProgressIndicator(
            progress = { if (phrases.isEmpty()) 0f else stats.learned.toFloat() / phrases.size },
            modifier = Modifier.fillMaxWidth(),
        )

        val p = current
        if (p == null) {
            Text("Henüz kalıp yok.")
            return@Column
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${p.category} · Seviye ${p.level}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (trToEn) "İngilizcesi ne?" else "Türkçesi ne?",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    if (trToEn) p.turkish else p.english,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!trToEn) {
                    OutlinedButton(onClick = { speaker.speak(p.english) }) { Text("🔊 Dinle") }
                }

                if (!revealed) {
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Cevabı göster")
                    }
                } else {
                    HorizontalDivider()
                    Text(
                        p.english,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(p.turkish, style = MaterialTheme.typography.bodyLarge)
                    if (p.pronunciation.isNotBlank()) {
                        Text(
                            "🗣 ${p.pronunciation}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { speaker.speak(p.english) }) { Text("🔊 Dinle") }
                        OutlinedButton(onClick = { speaker.speak(p.english, slow = true) }) {
                            Text("🐢 Yavaş")
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = { answer(false) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                        ) { Text("✗ Bilemedim") }
                        Button(onClick = { answer(true) }, modifier = Modifier.weight(1f)) {
                            Text("✓ Bildim")
                        }
                    }
                }
            }
        }

        Text(
            "İpucu: Uygulamayı açmana gerek yok. Ana ekrandaki widget'tan çalışabilirsin; " +
                "istersen Ayarlar'dan gün içi bildirimleri de açabilirsin.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
