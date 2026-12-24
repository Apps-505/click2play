# 0013. Cercle de progression dessiné par une barre native

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Un cercle blanc doit indiquer, autour du widget, l'avancée de la lecture. Android ne permet pas à un widget d'animer un tel cercle : l'application doit renvoyer le widget au lanceur à chaque étape. Glance n'a qu'un indicateur rond qui tourne sans fin.

## Décision

- Le cercle est une `ProgressBar` native, dont le dessin est un anneau, insérée dans le widget Glance par `AndroidRemoteViews`.
- Il est blanc, sur un anneau sombre semi-transparent qui le garde visible sur un fond ou une image clairs.
- Il mesure la durée totale de la playlist, en 720 pas (un par demi-degré, environ un pixel).
- Le service relève sa position une fois par pas, entre 50 et 500 ms selon la durée de la playlist, écran allumé seulement ; le widget n'est redessiné que si le pas change.
- Chaque pas demande un redessin à Glance (`update`) : il passe alors de 5 à 20 images par seconde, son maximum.
- La progression est gardée en mémoire, comme les positions de reprise (ADR 0004).

## Conséquences

- Le lanceur dessine le cercle : net à toutes les tailles, et seul un nombre change à chaque étape.
- Au plus 20 images par seconde : sur un son de quelques secondes, le cercle avance encore par petits pas. C'est la limite de Glance.
- Plus la playlist est longue, moins le widget est redessiné : 4 fois par seconde pour trois minutes.
- Après la 1.3.0, le relevé fixe toutes les 500 ms a été abandonné : le cercle avançait par à-coups visibles.
- Si Android ferme l'application, le cercle peut rester affiché jusqu'au prochain appui.
- Écarté : dessiner le cercle dans une image envoyée à chaque étape (plus lourd, flou au redimensionnement).
