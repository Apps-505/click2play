# 0015. Choix de l'affichage clair ou sombre

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

L'interface suivait seulement le réglage clair ou sombre du téléphone. Le propriétaire veut aussi pouvoir choisir à la main.

## Décision

- Trois choix : *Comme le téléphone* (par défaut), *Clair*, *Sombre*. Avec deux choix seulement, on ne pourrait plus revenir au réglage du téléphone.
- Un bouton dans la barre du haut des deux onglets, sans écran *Paramètres* tant qu'il n'y a qu'un réglage.
- Réglage rangé dans les `SharedPreferences`, lues sans attente au lancement : l'application s'ouvre directement dans le bon affichage. Une table Room ou DataStore, lues en différé, feraient apparaître un instant l'autre affichage et ajouteraient une migration ou une dépendance.

## Conséquences

- Les widgets et la notification ne sont pas concernés.
- L'écran de démarrage, dessiné par Android avant l'application, suit toujours le téléphone.
- Le réglage fait partie de la sauvegarde automatique d'Android.
