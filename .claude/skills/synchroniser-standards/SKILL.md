---
name: synchroniser-standards
description: Remet à jour les fichiers communs copiés depuis le repo Apps-505/standards (hooks, procédures, modèles, .editorconfig, detekt.yml), ou modifie un de ces fichiers dans toutes les applis. À utiliser pour « synchronise les règles », « mets à jour les fichiers communs », un changement de modèle ou de procédure, et quand la CI signale qu'un fichier « diffère de la référence ».
---

# Synchroniser les fichiers communs

**Annoncer la procédure** : la première ligne de la réponse au propriétaire est « Procédure suivie : `synchroniser-standards` », même si la réponse ne contient que des questions.

Les références sont dans le repo `Apps-505/standards` : `copies/` (même chemin que dans l'appli) et `configs/`. **Ne jamais modifier la copie d'une appli** : la CI échoue.

## 1. Modifier la référence, si c'est la demande

1. Fichier de `configs/` : mesurer d'abord l'effet du réglage sur chaque appli.
2. PR dans `standards`, à fusionner en premier. Dès sa fusion, la CI des applis est rouge jusqu'à l'étape 2 : enchaîner sans attendre.

Besoin propre à une seule appli : ne pas toucher au fichier commun. Le dire au propriétaire et proposer un autre endroit (`AGENTS.md` de l'appli, par exemple).

## 2. Mettre à jour les copies

Dans chaque appli (click2play, papayo-reloaded), sur une branche partie de `main` à jour, avec un clone à jour de `standards` à côté :

```bash
../standards/.github/actions/verifier-copies/copies.sh --copier   # remplace les copies par les références
git diff                                                          # relire ce qui change
../standards/.github/actions/verifier-copies/copies.sh            # doit afficher « Fichiers communs : OK »
```

Fichier retiré de `standards` : le supprimer à la main dans les applis, le script ne le fait pas.

Réglage de style ou d'analyse modifié : corriger le code concerné dans la même PR.

## 3. Terminer

Une PR par appli : `build: synchronise les fichiers communs` (ou un titre plus précis), CHANGELOG complété, documentation qui décrit le fichier corrigée. CI verte et PR fusionnée dans **toutes** les applis.
