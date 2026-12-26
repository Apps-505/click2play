# Décisions d'architecture (ADR)

Chaque fiche explique une décision importante : le contexte, le choix fait et ses conséquences.
Une décision n'est jamais modifiée après coup : si elle change, une nouvelle fiche la remplace
et l'ancienne passe au statut « Remplacée par … ».

| N° | Décision | Statut |
|---|---|---|
| [0001](0001-architecture-en-couches-et-hilt.md) | Architecture en couches et injection de dépendances avec Hilt | Remplacée en partie par [0010](0010-injection-koin.md) |
| [0002](0002-copie-des-fichiers-audio.md) | Copier les fichiers audio importés dans l'application | Acceptée |
| [0003](0003-format-du-decoupage.md) | Conserver le format d'origine au découpage quand c'est possible | Acceptée |
| [0004](0004-regles-d-appui-sur-le-widget.md) | Règles d'appui : pause, reprise, double appui sans délai | Acceptée |
| [0005](0005-focus-audio-garde-en-pause.md) | Garder le focus audio pendant une pause | Acceptée |
| [0006](0006-cle-de-signature-de-test-fixe.md) | Clé de signature de test fixe et versionnée | Remplacée par [0009](0009-cle-de-test-dans-les-secrets.md) |
| [0007](0007-migrations-room-explicites.md) | Migrations Room écrites et testées, schémas versionnés | Acceptée |
| [0008](0008-mises-a-jour-groupees.md) | Mettre à jour les dépendances Gradle ensemble | Remplacée en partie par [0010](0010-injection-koin.md) |
| [0009](0009-cle-de-test-dans-les-secrets.md) | Clé de signature de test rangée dans les Secrets GitHub | Acceptée |
| [0010](0010-injection-koin.md) | Injection de dépendances avec Koin | Acceptée |
| [0011](0011-ci-allegee-sur-les-pr.md) | CI allégée sur les PR | Acceptée |
| [0012](0012-widget-toujours-rond.md) | Widget toujours rond | Acceptée |
| [0013](0013-cercle-de-progression.md) | Cercle de progression dessiné par une barre native | Acceptée (couleurs remplacées par 0019) |
| [0014](0014-logo-et-couleurs-accordees.md) | Logo « bouton sonore » et couleurs accordées | Acceptée |
| [0015](0015-choix-clair-ou-sombre.md) | Choix de l'affichage clair ou sombre | Acceptée |
| [0016](0016-emojis-et-ambiance-chaleureuse.md) | Emojis fournis et ambiance chaleureuse | Acceptée (fond crème remplacé par 0018) |
| [0017](0017-lecture-avec-exoplayer.md) | Lecture des widgets avec ExoPlayer | Acceptée |
| [0018](0018-fond-teinte.md) | Fond à la teinte de l'application | Acceptée |
| [0019](0019-couleur-du-cercle.md) | Cercle de progression blanc ou noir, sans liseré | Acceptée (complétée par 0020) |
| [0020](0020-symbole-et-cercle-de-meme-couleur.md) | Symbole ▶ et cercle de la même couleur | Acceptée |
| [0021](0021-saisie-gardee-par-android.md) | Saisie non enregistrée gardée par Android | Acceptée |

Modèle d'une nouvelle fiche : [template.md](template.md).
