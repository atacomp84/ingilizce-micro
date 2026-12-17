package com.ingilizce.mikro.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ingilizce.mikro.data.AppSettings
import com.ingilizce.mikro.data.Settings
import com.ingilizce.mikro.notify.Notifier
import com.ingilizce.mikro.notify.Reminder
import com.ingilizce.mikro.widget.LearnWidget
import kotlin.math.roundToInt

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var s by remember { mutableStateOf(AppSettings.load(context)) }

    fun update(n: Settings) {
        s = n
        AppSettings.save(context, n)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(context, "Bildirim izni verilmedi. Widget yine çalışır.", Toast.LENGTH_LONG).show()
        }
    }

    fun ensurePermission(): Boolean {
        if (Notifier.canNotify(context)) return true
        if (Build.VERSION.SDK_INT >= 33) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            Toast.makeText(context, "Bildirimler kapalı. Telefon ayarlarından aç.", Toast.LENGTH_LONG).show()
        }
        return false
    }

    val paused = s.pausedUntil > System.currentTimeMillis()
    var widgetTest by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader("Ayarlar")

        SectionCard {
            Text("Uygulama teması", style = MaterialTheme.typography.titleMedium)
            Text("Mod", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Sistem", "Açık", "Koyu").forEachIndexed { i, label ->
                    Pill(label, s.themeMode == i) {
                        update(s.copy(themeMode = i))
                        ThemeState.mode = i
                    }
                }
            }
            Text("Renk", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Accents.forEachIndexed { i, a ->
                    AccentDot(a, s.accent == i) {
                        update(s.copy(accent = i))
                        ThemeState.accent = i
                        LearnWidget.refreshAll(context)
                    }
                }
            }
            Text(
                accentOf(s.accent).name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard {
            Text("Widget", style = MaterialTheme.typography.titleMedium)
            Text("Görünüm", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Koyu saydam", "Açık saydam", "Renkli").forEachIndexed { i, label ->
                    Pill(label, s.widgetTheme == i) {
                        update(s.copy(widgetTheme = i))
                        LearnWidget.refreshAll(context)
                    }
                }
            }
            Text(
                if (LearnWidget.hasWidgets(context)) "Ana ekranda widget var." else "Ana ekranda henüz widget yok.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    val error = LearnWidget.selfTest(context)
                    LearnWidget.refreshAll(context)
                    widgetTest = error?.let { "Hata: $it" } ?: "Widget testi başarılı."
                }) { Text("Widget'ı test et") }
                FilledTonalButton(onClick = {
                    if (!LearnWidget.requestPin(context)) {
                        Toast.makeText(
                            context,
                            "Ana ekranda boş bir yere basılı tut → Widget'lar → İngilizce Mikro",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }) { Text("Widget ekle") }
            }
            Text(
                "Son widget dokunuşu: " + (LearnWidget.lastTap(context) ?: "henüz yok"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val shown = widgetTest ?: LearnWidget.lastError(context)?.let { "Son widget hatası: $it" }
            if (shown != null) {
                Text(
                    shown,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (shown.startsWith("Widget testi başarılı")) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
        }

        SectionCard {
            Text("Günlük hedef", style = MaterialTheme.typography.titleMedium)
            SettingSlider(
                label = "Günde",
                value = "${s.dailyGoal} kalıp",
                sliderValue = s.dailyGoal.toFloat(),
                range = 5f..100f,
                steps = 18,
            ) {
                update(s.copy(dailyGoal = (it / 5f).roundToInt() * 5))
                LearnWidget.refreshAll(context)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("12:00 ve 20:00 hatırlatıcısı", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Hedef bitmediyse bildirim gelir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = s.goalReminder, onCheckedChange = { on ->
                    update(s.copy(goalReminder = on))
                    if (on) ensurePermission()
                })
            }
        }

        SectionCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Gün içi bildirimler", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Gün içinde sessiz kartlar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = s.enabled, onCheckedChange = { on ->
                    update(s.copy(enabled = on))
                    if (on) ensurePermission()
                })
            }
        }

        if (s.enabled) {
            SectionCard {
                Text("Zamanlama", style = MaterialTheme.typography.titleMedium)
                SettingSlider(
                    label = "Başlangıç",
                    value = hh(s.startHour),
                    sliderValue = s.startHour.toFloat(),
                    range = 0f..23f,
                    steps = 22,
                ) { update(s.copy(startHour = it.roundToInt())) }
                SettingSlider(
                    label = "Bitiş",
                    value = hh(s.endHour),
                    sliderValue = s.endHour.toFloat(),
                    range = 1f..24f,
                    steps = 22,
                ) { update(s.copy(endHour = it.roundToInt())) }
                SettingSlider(
                    label = "Günlük kart",
                    value = "${s.perDay} kart · ~${Reminder.intervalMinutes(s)} dk arayla",
                    sliderValue = s.perDay.toFloat(),
                    range = 1f..50f,
                    steps = 48,
                ) { update(s.copy(perDay = it.roundToInt())) }
            }

            SectionCard {
                Text("Rahatsız etmeme", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Rahatsız Etmeyin / Odak modu açıkken kart gelmez. Yeni kart eskisinin yerine geçer, " +
                        "bildirimler birikmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (paused) {
                        OutlinedButton(onClick = { update(s.copy(pausedUntil = 0L)) }) {
                            Text("Susturmayı kaldır")
                        }
                    } else {
                        OutlinedButton(onClick = { update(s.copy(pausedUntil = Reminder.endOfToday())) }) {
                            Text("Bugün sustur")
                        }
                    }
                    FilledTonalButton(onClick = {
                        if (ensurePermission()) Notifier.showQuestion(context)
                    }) { Text("Deneme kartı") }
                }
                if (paused) {
                    Text(
                        "Bugün için susturuldu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccentDot(accent: Accent, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(accent.gradStart, accent.gradEnd)))
            .then(
                if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Filled.Check, contentDescription = accent.name, tint = Color.White)
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: String,
    sliderValue: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = sliderValue, onValueChange = onChange, valueRange = range, steps = steps)
    }
}

private fun hh(hour: Int): String = "%02d:00".format(hour % 24)
