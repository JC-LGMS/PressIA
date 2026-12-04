// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.remote

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Attend une requête OkHttp **sans bloquer le fil** et annule l'appel si la coroutine l'est.
 *
 * `execute()` dans `withContext(Dispatchers.IO)` ne réagit pas à l'annulation : une déconnexion
 * pendant la passe images ou la synchro des flux locaux attendait le délai total de l'appel
 * (20 s par image, 90 s par flux), verrou tenu. Ici, `invokeOnCancellation` appelle `cancel()`.
 */
internal suspend fun Call.awaitResponse(): Response = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { runCatching { cancel() } }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (cont.isActive) cont.resumeWithException(e)
        }

        override fun onResponse(call: Call, response: Response) {
            // Réponse arrivée après l'annulation : elle doit être refermée, sinon la connexion
            // reste occupée dans le pool.
            if (cont.isActive) cont.resume(response) else response.close()
        }
    })
}
