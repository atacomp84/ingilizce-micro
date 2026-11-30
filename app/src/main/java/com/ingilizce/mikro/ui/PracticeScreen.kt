package com.ingilizce.mikro.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ingilizce.mikro.R
import com.ingilizce.mikro.data.Phrase
import com.ingilizce.mikro.data.PhraseRepository
import com.ingilizce.mikro.data.SrsStore
import com.ingilizce.mikro.data.dailyProgress
import com.ingilizce.mikro.notify.GoalReminder
import com.ingilizce.mikro.speech.Speaker
import com.ingilizce.mikro.widget.LearnWidget
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun PracticeScreen(speaker: Speaker) {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    val phrases = remember(version) { PhraseRepository.all(context) }
    val stats = remember(version) { SrsStore.stats(context, phrases) }
    val today = remember(version) { dailyProgress(context) }

    var current by remember { mutableStateOf(SrsStore.nextAndMark(context, PhraseRepository.all(context))) }
    var revealed by remember { mutableStateOf(false) }
    var trToEn by remember { mutableStateOf(Random.nextInt(3) != 0) }
    var widgetPlaced by remember { mutableStateOf(LearnWidget.hasWidgets(context)) }

    fun answer(correct: Boolean) {
        current?.let { SrsStore.answer(context, it.id, correct) }
        GoalReminder.onAnswered(context)
        LearnWidget.refreshAll(context)
        current = SrsStore.nextAndMark(context, PhraseRepository.all(context))
        revealed = false
        trToEn = Random.nextInt(3) != 0
        version++
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        ScreenHeader(
            title = "Pratik",
            subtitle = if (today.reached) "Günün hedefi tamam" else "Bugün ${today.left} kalıp kaldı",
        )

        if (today.reached) {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🏆", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Günün kalıpları tamam!", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${today.done} kalıp çalıştın. İstersen devam edebilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Bugün", "${today.done}/${today.goal}", Modifier.weight(1f))
            StatTile("Öğrenilen", stats.learned.toString(), Modifier.weight(1f))
            StatTile("Tekrar", stats.due.toString(), Modifier.weight(1f))
        }

        val ratio = (today.done.toFloat() / today.goal).coerceAtMost(1f)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Günlük hedef", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text(
                    "%${(ratio * 100).roundToInt()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }

        val p = current
        if (p == null) {
            Text("Henüz kalıp yok. Kalıplar sekmesinden ekleyebilirsin.")
        } else {
            Flashcard(
                p = p,
                trToEn = trToEn,
                revealed = revealed,
                speaker = speaker,
                onReveal = { revealed = true },
                onAnswer = { answer(it) },
            )
        }

        if (!widgetPlaced) {
            SectionCard {
                Text("Ana ekrana widget ekle", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Telefonu her açtığında bir kalıp görürsün.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(onClick = {
                    if (LearnWidget.requestPin(context)) {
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
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Flashcard(
    p: Phrase,
    trToEn: Boolean,
    revealed: Boolean,
    speaker: Speaker,
    onReveal: () -> Unit,
    onAnswer: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            // Question area on the brand gradient
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(HeroGradient)
                    .padding(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(p.category, style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            levelLabel(p.level),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (trToEn) "İngilizcesi ne?" else "Türkçesi ne?",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (trToEn) p.turkish else p.english,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        if (!trToEn) {
                            IconButton(onClick = { speaker.speak(p.english) }) {
                                Icon(
                                    painterResource(R.drawable.ic_volume),
                                    contentDescription = "Dinle",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            // Answer area
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!revealed) {
                    Button(
                        onClick = onReveal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) { Text("Cevabı göster", style = MaterialTheme.typography.labelLarge) }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(p.english, style = MaterialTheme.typography.titleLarge)
                            Text(
                                p.turkish,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (p.pronunciation.isNotBlank()) {
                                Text(
                                    "Okunuş: ${p.pronunciation}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (p.pattern.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Tag(
                                    "Kalıp: ${p.pattern}",
                                    MaterialTheme.colorScheme.tertiaryContainer,
                                    MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalIconButton(
                            onClick = { speaker.speak(p.english) },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_volume), contentDescription = "Dinle")
                        }
                    }
                    TextButton(
                        onClick = { speaker.speak(p.english, slow = true) },
                        modifier = Modifier.padding(0.dp),
                    ) { Text("Yavaş dinle") }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { onAnswer(false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bilemedim")
                        }
                        Button(
                            onClick = { onAnswer(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bildim")
                        }
                    }
                }
            }
        }
    }
}
