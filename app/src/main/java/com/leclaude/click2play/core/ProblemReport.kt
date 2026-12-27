package com.leclaude.click2play.core

import android.net.Uri

/** Signalement d'un problème : un e-mail ou un formulaire GitHub, que l'utilisateur relit et envoie lui-même. */
object ProblemReport {
    const val EMAIL = "apps505@proton.me"
    private const val NEW_ISSUE_URL = "https://github.com/Apps-505/click2play/issues/new"

    fun emailUri(subject: String, body: String): String =
        // Les retours à la ligne d'un lien mailto s'écrivent CR LF (RFC 6068).
        "mailto:$EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body.replace("\n", "\r\n"))}"

    /** Les paramètres `version` et `device` sont des champs de `.github/ISSUE_TEMPLATE/bug_report.yml`. */
    fun issueUri(version: String, device: String): String =
        "$NEW_ISSUE_URL?template=bug_report.yml&version=${Uri.encode(version)}&device=${Uri.encode(device)}"
}
