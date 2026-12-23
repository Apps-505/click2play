# 0011. CI allégée sur les PR

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Chaque PR passait par toute la CI, même pour une correction de documentation, et par les tests sur émulateur même pour un simple changement d'écran. papayo-reloaded a déjà allégé ces deux cas (son ADR 0022) ; le propriétaire a demandé la même chose ici.

Un filtre `paths` sur le workflow ne convient pas : un check exigé qui ne se lance pas reste en attente et bloque la PR. Un job sauté par une condition compte, lui, comme réussi.

## Décision

- Un job « Portée » classe les fichiers modifiés de la PR avec l'action partagée `portee-ci` du repo Apps-505/standards :
  - **documentation seule** : aucun autre job de la CI ;
  - **rien qui touche la base** (écrans, son, widget, textes, tests JVM) : pas de tests sur émulateur ;
  - **fichier commun copié de standards** : la compilation est lancée, car elle le compare à sa référence, mais pas l'émulateur.
- Les chemins sans effet sur la base sont listés dans `.github/portee-ci.txt`, avec des exemples vérifiés à chaque passage.
- **Dans le doute, on teste** : tout fichier non listé lance tout. Si le job « Portée » échoue, les autres jobs tournent.
- **Sur `main` et à la demande, tout est vérifié.**

## Conséquences

- Noms des checks inchangés : le ruleset n'est pas à modifier.
- Une PR de documentation seule n'a pas d'APK de test.
- Une erreur de classement ne se verrait qu'après la fusion, sur `main`. Si les tests instrumentés couvrent un jour le son, les écrans ou le widget, retirer le dossier concerné de la liste.
