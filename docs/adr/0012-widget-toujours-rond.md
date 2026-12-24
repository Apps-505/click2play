# 0012. Widget toujours rond

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Le widget avait deux formes au choix, carré arrondi (par défaut) et rond. Les lanceurs ont des cases plus hautes que larges : le carré arrondi y était étiré, et une image ronde (logo) flottait sur la couleur de fond. Le tour du widget doit aussi pouvoir afficher la progression de la lecture.

## Décision

- Une seule forme : le rond, pour tous les widgets, y compris ceux déjà posés. Le réglage *Forme* disparaît.
- Une image personnalisée remplit le rond, ses coins sont coupés. La couleur de fond n'apparaît que sous ses parties transparentes.
- L'icône par défaut est le symbole de lecture seul, sans cercle autour.
- Le nom passe sous le rond, si la place le permet (100 dp de haut).
- La colonne `widgets.shape` reste dans la base sans être lue ; elle reçoit toujours `CIRCLE`.

## Conséquences

- Rendu identique sur tous les lanceurs, sans déformation.
- Les coins d'une image carrée ne sont plus visibles.
- Le nom est posé sur le fond d'écran : il est blanc et ombré, quelle que soit la couleur du widget.
- Écarté : supprimer la colonne. SQLite ne le permet directement que depuis la version 3.35, absente d'Android 12 et 13 ; il faudrait recréer la table, liée aux playlists par une suppression en cascade, pour aucun gain visible.
