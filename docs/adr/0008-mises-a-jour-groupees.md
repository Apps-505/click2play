# 0008. Mettre à jour les dépendances Gradle ensemble

- Statut : Remplacée en partie par [0010](0010-injection-koin.md) (contrainte sur la version de Kotlin)
- Date : 2026-12-20

## Contexte

Dependabot proposait une pull request par bibliothèque. Ces mises à jour dépendent les unes des autres : Kotlin 2.5 exige un Gradle plus récent, Roborazzi est compilé avec Kotlin 2.3, Navigation et Compose exigent Android 17, Hilt doit savoir lire les métadonnées de la version de Kotlin utilisée… Fusionnées une par une, elles échouaient toutes.

## Décision

- Dependabot regroupe toutes les dépendances Gradle dans **une seule** pull request hebdomadaire, et les actions GitHub dans une autre.
- Une mise à jour n'est fusionnée que si le CI complet passe (build, tests unitaires et d'écran, tests sur émulateur, ktlint, detekt, lint, version finale).
- Kotlin est maintenu à la plus haute version que Hilt sait lire (2.4.x tant que Hilt 2.61 ne lit pas les métadonnées 2.5).

## Conséquences

- Une seule pull request à examiner ; elle peut demander des corrections de code (nouvelles règles du lint, API dépréciées).
- Un échec bloque toutes les mises à jour de la semaine : la pull request groupée sert alors de point de départ pour les corrections.
