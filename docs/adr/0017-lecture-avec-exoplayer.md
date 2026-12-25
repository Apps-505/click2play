# 0017. Lecture des widgets avec ExoPlayer

- Statut : Acceptée
- Date : 2026-12-25

## Contexte

Entre deux fichiers, le cercle marquait un à-coup puis sautait. Le lecteur d'Android (`MediaPlayer`), même avec le fichier suivant préparé à l'avance (1.4.1), en est la cause : mesurée sur l'émulateur, sa position avance d'un coup d'environ une demi-seconde à chaque changement de fichier.

## Décision

- Les widgets sont lus par ExoPlayer (AndroidX Media3, licence Apache 2.0), réduit au son et aux fichiers locaux. Il reçoit toute la playlist.
- Tous les fichiers sont ramenés en stéréo, à la fréquence du premier (au moins 44,1 kHz), pour garder une seule sortie audio.
- Le cercle suit la proportion lue de chaque fichier : un écart entre la durée enregistrée et la durée réelle ne le fait plus sauter.
- Le cercle avance avec l'horloge et rejoint peu à peu la position du lecteur (`SmoothPosition`) : sur l'émulateur, celle-ci avance par paliers d'environ 250 ms, même avec un seul fichier.
- Le focus audio et le casque débranché restent gérés par le service.

## Conséquences

- Un test d'émulateur compare la position à l'horloge, sur des fichiers de formats différents, et échoue en cas de saut.
- L'application est un peu plus lourde.
- Les formats lus dépendent d'ExoPlayer ; les fichiers MIDI ne sont plus lus par un widget.
- L'écoute et la découpe dans l'application gardent `MediaPlayer` : elles ne lisent qu'un fichier.
- Écarté : lisser le cercle en gardant `MediaPlayer` ; le lissage aurait caché le saut sans corriger l'enchaînement.
