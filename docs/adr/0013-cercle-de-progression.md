# 0013. Cercle de progression dessiné par une barre native

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Un cercle blanc doit indiquer, autour du widget, l'avancée de la lecture. Android ne permet pas à un widget d'animer un tel cercle : l'application doit renvoyer le widget au lanceur à chaque étape. Glance n'a qu'un indicateur rond qui tourne sans fin.

## Décision

- Le cercle est une `ProgressBar` native, dont le dessin est un anneau, insérée dans le widget Glance par `AndroidRemoteViews`.
- Il est blanc, sur un anneau sombre semi-transparent qui le garde visible sur un fond ou une image clairs.
- Il mesure la durée totale de la playlist, en 360 pas (un par degré).
- Le service relève sa position toutes les 500 ms, écran allumé seulement ; le widget n'est redessiné que si le pas change.
- La progression est gardée en mémoire, comme les positions de reprise (ADR 0004).

## Conséquences

- Le lanceur dessine le cercle : net à toutes les tailles, et seul un nombre change à chaque étape.
- Sur un son de quelques secondes, le cercle avance par à-coups.
- Sur une longue playlist, le widget est redessiné moins de deux fois par seconde, sans différence visible.
- Si Android ferme l'application, le cercle peut rester affiché jusqu'au prochain appui.
- Écarté : dessiner le cercle dans une image envoyée à chaque étape (plus lourd, flou au redimensionnement).
