# 0018. Fond à la teinte de l'application

- Statut : Acceptée (remplace le fond crème de [0016](0016-emojis-et-ambiance-chaleureuse.md))
- Date : 2026-12-25

## Contexte

Le fond crème de la 1.5.0 ne convenait plus au propriétaire. Le choix vaut pour toutes ses applis (`regles/design.md` du repo standards).

## Décision

- En affichage clair, le fond prend la couleur principale de l'application, très pâle : bleu-violet `#F2F4FE`. Les champs et les traits suivent la même teinte ; les cartes restent blanches.
- L'affichage sombre ne change pas.
- Choisi parmi quatre fonds montrés sur les vrais écrans : crème, teinte de l'application, blanc avec cartes teintées, rose pâle.

## Conséquences

- Chaque application se reconnaît à sa couleur.
- Un test vérifie que chaque texte garde un contraste d'au moins 4,5 avec son fond.
