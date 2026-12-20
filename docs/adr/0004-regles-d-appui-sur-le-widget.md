# 0004. Règles d'appui : pause, reprise, double appui sans délai

- Statut : Acceptée
- Date : 2026-12-20

## Contexte

Un widget Android ne reçoit que des appuis simples : il ne connaît ni le double appui ni l'appui long (ce dernier est réservé au lanceur). On veut pourtant : un appui pour mettre en pause ou reprendre, un double appui pour relancer depuis le début.

## Décision

`TapPolicy` décide à chaque appui, sans attendre :

- deux appuis sur le même widget à moins de 400 ms → relance depuis le début ;
- sinon, widget en cours de lecture → pause ;
- sinon → reprise à la position mémorisée (si la playlist n'a pas changé), ou départ au début.

Les positions sont gardées par widget dans `PlaybackMemory`, en mémoire uniquement. Elles sont effacées en fin de liste et par le bouton Arrêter.

## Conséquences

- Réaction immédiate au premier appui.
- En double-cliquant pendant la lecture, le son se coupe une fraction de seconde avant de repartir du début.
- Les positions sont perdues si Android ferme l'application (choix assumé).
- Écarté : attendre 400 ms après chaque appui pour savoir s'il y en aura un second (application qui paraît lente).
