# 0020. Symbole ▶ et cercle de la même couleur

- Statut : Acceptée (complète [0019](0019-couleur-du-cercle.md))
- Date : 2026-12-26

## Contexte

Sur certains fonds unis, comme le rouge, le cercle de progression était blanc et le symbole ▶ noir : le premier gardait le blanc tant qu'il se voyait assez, le second prenait toujours la couleur la plus contrastée. Le propriétaire a demandé de les accorder.

## Décision

- Une seule règle, celle de l'ADR 0019 : blanc si son contraste avec le fond est d'au moins 3, sinon la plus visible des deux couleurs.
- Elle vaut pour le symbole ▶ du widget et de ses aperçus, et pour les coches et l'icône de palette des réglages.

## Conséquences

- Le symbole ▶ des widgets déjà posés devient blanc sur les couleurs vives où il était noir.
- Son contraste y est plus faible qu'en noir, mais reste au-dessus du seuil d'un élément graphique.
- Écarté : passer le cercle au noir sur ces couleurs, contraire au choix de garder le blanc.
