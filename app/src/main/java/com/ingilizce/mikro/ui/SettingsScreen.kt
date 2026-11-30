package com.ingilizce.mikro.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ingilizce.mikro.data.AppSettings
import com.ingilizce.mikro.data.Settings
import com.ingilizce.mikro.notify.Notifier
import com.ingilizce.mikro.notify.Reminder
import kotlin.math.roundToInt

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var s by remember { mutableStateOf(AppSettings.load(context)) }

    fun update(n: Settings) {
        s = n
        AppSettings.save(context, n)
    }

    val paused = s.pausedUntil > System.currentTimeMillis()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Öğrenme bildirimleri", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Sessiz gelir: ses ve titreşim yok.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(checked = s.enabled, onCheckedChange = { update(s.copy(enabled = it)) })
        }

        HorizontalDivider()

        Text("Aktif saatler: ${hh(s.startHour)} – ${hh(s.endHour)}", style = MaterialTheme.typography.titleSmall)
        Text("Başlangıç", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = s.startHour.toFloat(),
            onValueChange = { update(s.copy(startHour = it.roundToInt())) },
            valueRange = 0f..23f,
            steps = 22,
        )
        Text("Bitiş", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = s.endHour.toFloat(),
            onValueChange = { update(s.copy(endHour = it.roundToInt())) },
            valueRange = 1f..24f,
            steps = 22,
        )

        Text("Günde ${s.perDay} kart", style = MaterialTheme.typography.titleSmall)
        Slider(
            value = s.perDay.toFloat(),
            onValueChange = { update(s.copy(perDay = it.roundToInt())) },
            valueRange = 1f..20f,
            steps = 18,
        )
        Text(
            "≈ her ${Reminder.intervalMinutes(s)} dakikada bir kart",
            style = MaterialTheme.typography.bodySmall,
        )

        HorizontalDivider()

        Text(
            "İşini bölmemesi için:\n" +
                "• Rahatsız Etmeyin / Odak modu açıkken kart gönderilmez.\n" +
                "• Kartlar sessizdir; telefonu açtığında bildirimlerde seni bekler.\n" +
                "• Yeni kart gelince eskisinin yerine geçer, birikme olmaz.",
            style = MaterialTheme.typography.bodySmall,
        )

        if (paused) {
            Text("Bugün için susturuldu.", color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = { update(s.copy(pausedUntil = 0L)) }) {
                Text("Susturmayı kaldır")
            }
        } else {
            OutlinedButton(onClick = { update(s.copy(pausedUntil = Reminder.endOfToday())) }) {
                Text("🔕 Bugün sustur")
            }
        }

        Button(onClick = {
            val sent = Notifier.showQuestion(context)
            if (!sent) {
                Toast.makeText(context, "Bildirim izni kapalı. Telefon ayarlarından aç.", Toast.LENGTH_LONG).show()
            }
        }) {
            Text("Deneme kartı gönder")
        }
    }
}

private fun hh(hour: Int): String = "%02d:00".format(hour % 24)
