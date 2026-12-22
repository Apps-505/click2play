# 0006. Clé de signature de test fixe et versionnée

- Statut : Remplacée par [0009](0009-cle-de-test-dans-les-secrets.md)
- Date : 2026-12-20

## Contexte

Chaque machine de compilation (dont celles de GitHub Actions) génère sa propre clé de test. Android refuse d'installer une mise à jour signée avec une autre clé : il fallait désinstaller l'application, et perdre ses données, à chaque nouvelle version.

## Décision

Une clé de test fixe, `app/debug.keystore`, est enregistrée dans le dépôt et utilisée pour toutes les versions de test.

## Conséquences

- Les mises à jour s'installent par-dessus la version précédente.
- Toute personne ayant accès au dépôt peut signer un APK accepté comme mise à jour : acceptable tant que le dépôt est privé ; la clé est à remplacer s'il devient public.
- Cette clé ne sert jamais à publier : une publication sur le Play Store demandera une clé secrète, rangée dans les *Secrets* GitHub.
