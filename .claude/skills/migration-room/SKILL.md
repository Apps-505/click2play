---
name: migration-room
description: Fait évoluer la base de données Room sans perdre les données (version, migration, test, schéma enregistré). À utiliser dès qu'une demande oblige à enregistrer une nouvelle information ou à modifier une table, une colonne, un index ou une entité, même si le propriétaire ne parle pas de base de données (« garde en mémoire… », « ajoute un champ… »).
---

# Changer le schéma Room

**Annoncer la procédure** : la première ligne de la réponse au propriétaire est « Procédure suivie : `migration-room` », même si la réponse ne contient que des questions.

Règles : `regles/code.md` du repo standards (§ 7). Jamais `fallbackToDestructiveMigration` ; un schéma déjà sur `main` ne change jamais.

## 1. Demander ce qui n'est pas dit

En une seule fois, avec une recommandation pour chaque question :

- valeur de la nouvelle donnée pour ce qui est **déjà enregistré** ;
- valeur par défaut, valeur vide permise ou non ;
- donnée retirée : perte acceptée ou non ;
- présence dans les sauvegardes exportées, et import d'une ancienne sauvegarde qui ne la contient pas.

## 2. Coder

1. Vérifier sur `main` et dans les PR ouvertes que le prochain numéro de version est libre.
2. Modifier les entités, incrémenter `version` dans la classe `*Database` (une seule fois par PR).
3. Ajouter la migration à la suite des précédentes : `AutoMigration` pour un ajout simple avec valeur par défaut ; migration écrite à la main si des données sont transformées, renommées ou supprimées. Migration manuelle : la déclarer dans la liste passée à la base.
4. Adapter DAO, conversions, dépôts et sauvegarde.

## 3. Tester

Dans `MigrationTest` (tests instrumentés) : créer la base à l'ancienne version, y insérer des données réalistes, migrer, puis vérifier que les anciennes données sont intactes **et** que la nouvelle a la valeur décidée. Sauvegardes : tester l'import d'un fichier d'une version précédente.

## 4. Enregistrer le schéma

Dérouler la procédure `captures-reference` sur la branche de la PR : le workflow committe aussi le nouveau `<version>.json`. Vérifier qu'un seul schéma est ajouté et qu'aucun n'est modifié, puis pousser le commit qui débloque la PR. Tant que le schéma manque, la CI échoue : c'est normal.

## 5. Documenter

Dans la même PR : tableau des versions du schéma dans `docs/ARCHITECTURE.md`, `CHANGELOG.md`, ADR si le choix est structurant.
