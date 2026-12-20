# 0003. Conserver le format d'origine au découpage quand c'est possible

- Statut : Acceptée
- Date : 2026-12-20

## Contexte

Le découpage crée un nouveau fichier. Android ne sait réécrire sans réencodage que certains formats (`MediaMuxer` : MP4, Ogg/Opus, WebM). Le MP3 et le FLAC, par exemple, ne peuvent pas être réécrits tels quels.

## Décision

Choix selon le codec de la source (`TrimOutput`) :

- AAC → `.m4a`, Opus → `.ogg`, Vorbis → `.webm` : copie des trames, sans réencodage ni perte ;
- PCM (WAV) → `.wav` : découpe exacte ;
- autres → décodage puis encodage AAC en `.m4a`.

Si la copie sans réencodage échoue sur un téléphone, repli sur l'encodage AAC.

## Conséquences

- Aucune perte de qualité dans les cas courants (M4A, Opus).
- En copie sans réencodage, la découpe se fait à la trame près (environ 20 ms).
- Un MP3 découpé devient un M4A.
- Écarté : toujours réencoder (perte de qualité inutile) ; toujours WAV (fichiers très lourds) ; bibliothèque FFmpeg (APK beaucoup plus gros, licences).
