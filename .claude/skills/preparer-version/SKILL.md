---
name: preparer-version
description: Prépare une version publiable de l'appli (CHANGELOG, numéro de version, PR), puis guide le propriétaire pour la publier depuis son téléphone. À utiliser pour toute demande du type « prépare la version 1.2.0 », « on publie », « sors une nouvelle version », « fais une release », « je veux l'APK de la nouvelle version ».
---

# Préparer une version

**Annoncer la procédure** : la première ligne de la réponse au propriétaire est « Procédure suivie : `preparer-version` », même si la réponse ne contient que des questions.

Règles : `regles/publication.md` du repo standards (§ 10). L'agent prépare ; **seul le propriétaire publie la Release** (l'agent ne peut pas créer d'étiquette).

## 1. Vérifier

- La section « Non publié » de `CHANGELOG.md` n'est pas vide. Vide : le dire et s'arrêter.
- La CI du dernier commit de `main` est verte. Rouge : corriger d'abord, dans une PR à part.
- PR encore ouvertes : les lister.

## 2. Demander ce qui manque

En une seule fois, avec une recommandation pour chaque question :

- **Numéro** s'il n'est pas donné. Proposer d'après « Non publié » (SemVer) : correction seule → Z ; nouveauté → Y ; rupture (données ou sauvegardes incompatibles) → X.
- **PR ouvertes** : les attendre ou non.
- **Version d'essai** (« pre-release ») ou version normale.
- **Première version publiée de l'appli** (aucune Release sur GitHub) : la clé de publication `RELEASE_KEYSTORE_*` est-elle créée et sauvegardée à deux endroits ? Ne jamais demander la clé ni un mot de passe dans la conversation.

## 3. Modifier, dans une seule PR

- `CHANGELOG.md` : « Non publié » devient `## [X.Y.Z] - AAAA-MM-JJ` (date du jour) ; remettre au-dessus une section `## [Non publié]` vide ; mettre à jour les liens en bas de fichier. Relire les entrées : retirer ce qui n'est plus vrai.
- `gradle.properties` : la propriété du nom de version (`propriete-version-name` dans `.github/workflows/release.yml`) à `X.Y.Z`. Ne pas toucher au `versionCode`, calculé par la CI.
- Chercher l'ancien numéro dans la documentation et le corriger là où il désigne la version courante.

PR : `build: prépare la version X.Y.Z`. Fusion automatique, CI verte, puis CI de `main` verte.

## 4. Essai à blanc

Lancer le workflow « Release » (`release.yml`, `workflow_dispatch`) sur `main` et attendre qu'il soit vert. Rouge : corriger avant de continuer.

## 5. Donner les étapes au propriétaire

Pas-à-pas pour navigateur mobile, avec le lien direct `https://github.com/Apps-505/<repo>/releases/new?tag=vX.Y.Z&title=vX.Y.Z` (ajouter `&prerelease=1` pour une version d'essai) :

1. vérifier que l'étiquette `vX.Y.Z` est choisie, avec **Create new tag: vX.Y.Z on publish**, sur `main` ;
2. **Generate release notes**, relire ;
3. version d'essai : **Set as a pre-release** coché ;
4. **Publish release**, puis prévenir l'agent.

## 6. Après la publication

Vérifier que le workflow « Release » est vert et que les APK sont joints à la Release. Description qui commence par « ⚠️ APK non joints » : lire le journal, corriger, relancer. Terminer par le lien de la Release et ce qui a été publié (APK, et version web pour une appli qui en a une).
