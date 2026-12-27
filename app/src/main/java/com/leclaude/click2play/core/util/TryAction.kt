package com.leclaude.click2play.core.util

import android.util.Log
import kotlinx.coroutines.CancellationException

/**
 * Exécute l'action [block] de l'utilisateur. Renvoie faux si elle a échoué : l'écran doit alors le dire.
 * Contrairement à `runCatching`, laisse passer l'annulation (écran quitté), qui n'est pas un échec.
 */
@Suppress("TooGenericExceptionCaught") // Frontière : quelle que soit l'erreur, l'utilisateur doit être prévenu.
suspend fun tryAction(block: suspend () -> Unit): Boolean = try {
    block()
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w("TryAction", "Action failed", e)
    false
}
