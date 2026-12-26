# 0021. Saisie non enregistrée gardée par Android

- Statut : Acceptée
- Date : 2026-12-26

## Contexte

Les réglages d'un widget et la sélection d'un découpage étaient perdus si Android fermait l'application en arrière-plan avant l'enregistrement, par exemple pendant le choix d'une image.

## Décision

- La saisie en cours est confiée à Android (`SavedStateHandle`), à chaque changement : nom, icône, couleur et liste de sons d'un widget ; début et fin d'un découpage.
- Au retour, elle remplace les réglages enregistrés dans l'écran. Un son supprimé entre-temps n'est pas repris.
- Quitter l'écran la fait oublier, comme avant.

## Conséquences

- La base de données ne change pas, et aucun brouillon ne traîne.
- Une saisie est perdue si l'utilisateur ferme lui-même l'application ou redémarre le téléphone.
- Les fenêtres ouvertes (nom de l'extrait, choix des sons) peuvent être à rouvrir.
- Écarté : enregistrer un brouillon en base, comme Papayoo Reloaded pour une manche. Il faudrait décider quand l'effacer, pour une saisie de quelques secondes.
