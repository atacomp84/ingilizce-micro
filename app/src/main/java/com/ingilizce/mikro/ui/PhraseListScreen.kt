package com.ingilizce.mikro.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ingilizce.mikro.data.PhraseRepository
import com.ingilizce.mikro.data.SrsStore
import com.ingilizce.mikro.speech.Speaker

@Composable
fun PhraseListScreen(speaker: Speaker) {
    val context = LocalContext.current
    val groups = remember { PhraseRepository.all(context).groupBy { it.category } }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.forEach { (category, list) ->
            item(key = "h-$category") {
                Text(
                    "$category (${list.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
            }
            items(list, key = { it.id }) { p ->
                val state = SrsStore.get(context, p.id)
                Card(
                    Modifier
                        .fillMaxWidth()
                        .clickable { speaker.speak(p.english) }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p.english, fontWeight = FontWeight.SemiBold)
                        Text(p.turkish, style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "🗣 ${p.pronunciation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                progressDots(state.box, state.reviews),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun progressDots(box: Int, reviews: Int): String {
    if (reviews == 0) return "yeni"
    return "●".repeat(box) + "○".repeat(SrsStore.MAX_BOX - box)
}
