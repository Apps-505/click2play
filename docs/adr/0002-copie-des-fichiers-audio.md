# 0002. Copier les fichiers audio importés dans l'application

- Statut : Acceptée
- Date : 2026-12-20

## Contexte

Les fichiers sont choisis dans l'explorateur du téléphone. On peut soit les copier, soit garder un lien (URI persistant) vers l'original.

## Décision

Chaque fichier importé est **copié** dans le stockage privé de l'application (`files/audio`, nom UUID). Les métadonnées (nom affiché, durée, type) sont en base.

## Conséquences

- Les widgets fonctionnent même si l'original est déplacé, renommé ou supprimé.
- Le découpage peut écrire de nouveaux fichiers au même endroit.
- Coût : place occupée en double sur le téléphone.
- Écarté : URI persistants (pas de copie, mais widgets cassés si l'original disparaît, et droits d'accès perdus avec certains explorateurs).
