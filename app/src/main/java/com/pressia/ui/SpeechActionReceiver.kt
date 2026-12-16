// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Boutons « précédent / lecture-pause / suivant » de la notification de lecture vocale.
 *
 * `MediaButtonReceiver` d'AndroidX exige un service média que PressIA n'a pas : ses intentions ne
 * menaient à rien. Celui-ci remet l'action à la session de lecture ouverte.
 */
class SpeechActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ArticleSpeech.onAction(intent.action)
    }
}
