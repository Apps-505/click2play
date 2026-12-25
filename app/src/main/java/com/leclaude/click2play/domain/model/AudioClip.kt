package com.leclaude.click2play.domain.model

/**
 * Fichier audio importé dans la bibliothèque de l'application.
 *
 * Le contenu est une copie privée de l'original : il reste disponible même si
 * le fichier source est supprimé ou déplacé sur le téléphone.
 *
 * @property id identifiant stable en base.
 * @property displayName nom affiché, modifiable par l'utilisateur.
 * @property fileName nom du fichier dans le stockage privé de l'application.
 * @property mimeType type MIME détecté à l'import, s'il est connu.
 * @property durationMs durée en millisecondes.
 * @property sizeBytes taille du fichier en octets.
 * @property importedAtEpochMs date d'import (horodatage Unix en ms).
 * @property emoji identifiant d'un emoji du catalogue ; `null` tant qu'il n'est pas attribué.
 */
data class AudioClip(
    val id: Long,
    val displayName: String,
    val fileName: String,
    val mimeType: String?,
    val durationMs: Long,
    val sizeBytes: Long,
    val importedAtEpochMs: Long,
    val emoji: String? = null,
)
