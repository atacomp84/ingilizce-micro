package com.ingilizce.mikro.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ingilizce.mikro.data.PhraseRepository
import com.ingilizce.mikro.data.SrsStore
import com.ingilizce.mikro.speech.OneShotSpeaker
import com.ingilizce.mikro.widget.LearnWidget

/** Handles the buttons on the flashcard notification. */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(Notifier.EXTRA_ID) ?: return
        val phrase = PhraseRepository.byId(context, id) ?: return
        when (intent.action) {
            Notifier.ACTION_REVEAL -> Notifier.showAnswer(context, phrase)
            Notifier.ACTION_KNEW -> {
                SrsStore.answer(context, id, correct = true)
                GoalReminder.onAnswered(context)
                Notifier.cancel(context)
                LearnWidget.refreshAll(context)
            }
            Notifier.ACTION_DIDNT -> {
                SrsStore.answer(context, id, correct = false)
                GoalReminder.onAnswered(context)
                Notifier.cancel(context)
                LearnWidget.refreshAll(context)
            }
            Notifier.ACTION_LATER -> Notifier.cancel(context)
            Notifier.ACTION_SPEAK -> {
                val pending = goAsync()
                OneShotSpeaker.speak(context, phrase.english) { pending.finish() }
            }
        }
    }
}
