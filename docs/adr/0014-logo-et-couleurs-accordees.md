# 0014. Logo « bouton sonore » et couleurs accordées

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Le premier logo, un ▶ dans un cercle blanc sur fond bleu, ressemblait à un widget et à beaucoup d'autres lecteurs. L'interface suivait les couleurs dynamiques d'Android, tirées du fond d'écran.

## Décision

- Logo choisi par le propriétaire parmi cinq formes et cinq couleurs : un bouton de lecture qui émet du son, blanc sur un dégradé bleu-violet.
- L'icône de notification reprend ce dessin.
- Un widget sans image garde le symbole ▶ seul : des ondes gêneraient le cercle de progression (ADR 0013). Le choix s'appelle « Symbole ▶ » dans les réglages, et non plus « Icône de l'application ».
- L'interface et les nouveaux widgets prennent le bleu-violet `#3949AB`, déjà présent dans les couleurs proposées. Les couleurs dynamiques ne sont plus utilisées.
- Les widgets déjà posés gardent leur couleur.

## Conséquences

- Le contour du logo dépend du lanceur (rond, carré arrondi…) : le dessin reste au centre pour n'être jamais coupé.
- Même apparence sur tous les téléphones, en clair comme en sombre.
- L'interface ne s'adapte plus au fond d'écran.
- Le logo, lui, suit toujours le réglage « icônes à thème » d'Android.
