# 0019. Cercle de progression blanc ou noir, sans liseré

- Statut : Acceptée (remplace les couleurs du cercle de [0013](0013-cercle-de-progression.md))
- Date : 2026-12-26

## Contexte

Le cercle blanc était bordé d'un anneau sombre, qui le gardait visible sur un fond clair. Des pixels apparaissaient autour : la couleur du rond, l'anneau et la découpe avaient leur bord au même endroit, et la couleur de fond dépassait. Le liseré, large de 2 à 3 pixels, accentuait l'effet.

## Décision

- Le cercle est en retrait du bord, sans liseré. Un seul dessin forme le bord du rond : un ovale teinté, ou l'image de l'utilisateur déjà posée sur la couleur de fond.
- Le cercle est blanc si son contraste avec ce qu'il recouvre est d'au moins 3 (seuil WCAG d'un élément graphique) ; sinon, la plus visible des deux couleurs, blanc ou noir.
- Pour une image, 360 pixels sont relevés sous le cercle. Le contraste retenu est celui atteint sur 90 % d'entre eux : une moyenne se tromperait sur une image rouge et blanche.
- Le calcul est fait une fois, au chargement de l'image.

## Conséquences

- Aucun réglage à faire, et rien de plus à calculer pendant la lecture.
- Sur un fond uni, le cercle peut être blanc alors que le symbole ▶ est noir (rouge, bleu) : le symbole prend toujours la couleur la plus lisible.
- Sur une image qui mêle noir et blanc sous le cercle, aucune couleur ne se voit partout.
- Écartés : garder le liseré en décalant le cercle, élargir la bande sombre, faire toujours comme le symbole ▶.
