# 0011. CI allégée sur les PR

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Chaque PR passait par toute la CI, même pour une correction de documentation, et par les tests sur émulateur même pour un simple changement d'écran. papayo-reloaded a déjà allégé ces deux cas (son ADR 0022) ; le propriétaire a demandé la même chose ici.

Un filtre `paths` sur le workflow ne convient pas : un check exigé qui ne se lance pas reste en attente et bloque la PR. Un job sauté par une condition compte, lui, comme réussi.

## Décision

- Un job « Portée » classe les fichiers modifiés de la PR avec l'action partagée `portee-ci` du repo Apps-505/standards :
  - **documentation seule** : aucun autre job de la CI ;
  - **rien qui touche la base, le widget ni les décodeurs** (écrans, lecture, textes, tests JVM) : pas de tests sur émulateur ;
  - **fichier commun copié de standards** : la compilation est lancée, car elle le compare à sa référence, mais pas l'émulateur.
- Les chemins sans effet sur la base, le widget ni les décodeurs sont listés dans `.github/portee-ci.txt`, avec des exemples vérifiés à chaque passage.
- **Dans le doute, on teste** : tout fichier non listé lance tout. Si le job « Portée » échoue, les autres jobs tournent.
- **Sur `main` et à la demande, tout est vérifié.**

## Conséquences

- Noms des checks inchangés : le ruleset n'est pas à modifier.
- Le dossier du widget a été retiré de la liste après la 1.2.0 : R8 avait cassé les widgets de la version release, sans qu'aucun test ne le voie. Le module `releasetest` pose désormais un widget sur l'émulateur.
- Une PR de documentation seule n'a pas d'APK de test.
- Une erreur de classement ne se verrait qu'après la fusion, sur `main`. Si les tests instrumentés couvrent un jour la lecture ou les écrans, retirer le dossier concerné de la liste.
