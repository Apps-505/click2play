# 0005. Garder le focus audio pendant une pause

- Statut : Acceptée
- Date : 2026-12-20

## Contexte

À l'appui sur un widget, la musique des autres applications est mise en pause (focus audio transitoire). Pendant une pause du widget, elle pourrait reprendre ou rester en pause.

## Décision

Le focus est **gardé** pendant une pause : la musique des autres applications ne reprend qu'à la fin de la liste ou à l'appui sur Arrêter. `AudioFocusController` est un singleton, car le service de lecture s'arrête pendant la pause.

## Conséquences

- Pas de musique qui repart entre deux sons d'un même widget.
- Si l'utilisateur relance lui-même une autre application, elle reprend le focus et le widget reste en pause.
- Si Android ferme Click2Play, le système rend le focus et l'autre musique reprend.
- Écarté : rendre le focus à chaque pause (choix initial, modifié à la demande).
