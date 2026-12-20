# 0007. Migrations Room écrites et testées, schémas versionnés

- Statut : Acceptée
- Date : 2026-12-20

## Contexte

Le schéma de la base évolue (ex. ajout de la forme du widget en version 2). Les données des utilisateurs (bibliothèque, widgets) doivent survivre aux mises à jour.

## Décision

- Chaque changement de schéma incrémente la version et fournit une migration explicite (`MIGRATION_1_2`…), déclarée dans `ALL_MIGRATIONS`.
- Les schémas JSON générés par Room sont enregistrés dans `app/schemas/`.
- Chaque migration est vérifiée par `MigrationTest` (tests instrumentés, exécutés dans le CI sur émulateur).
- Pas de `fallbackToDestructiveMigration` : en cas d'oubli, l'application plante en test plutôt que d'effacer les données.

## Conséquences

- Mises à jour sans perte de données.
- Un peu de travail à chaque évolution du schéma.
