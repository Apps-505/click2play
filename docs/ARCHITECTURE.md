# Architecture de Click2Play

## Vue d'ensemble

L'application suit l'architecture recommandée par Google (*Guide to app architecture*) : couche **UI** (Compose + ViewModel), couche **domaine** (modèles et règles), couche **données** (Room + fichiers). Les dépendances sont injectées avec **Hilt**.

```
 ┌──────────── UI ─────────────┐     ┌──── Widget (Glance) ────┐
 │ Screen ⇄ ViewModel (StateFlow)│     │ Click2PlayWidget        │
 └──────────────┬──────────────┘     └───────────┬─────────────┘
                │ interfaces du domaine           │ appui
                ▼                                 ▼
 ┌────────── domain ───────────┐     ┌──── PlaybackService ────┐
 │ AudioLibraryRepository       │◄────│ PlaybackQueue           │
 │ WidgetRepository             │     │ AudioFocusController    │
 │ règles pures (tri, nommage)  │     └─────────────────────────┘
 └──────────────┬──────────────┘
                ▼
 ┌─────────── data ────────────┐     ┌───────── media ─────────┐
 │ Room (DAO, entités)          │     │ PcmDecoder              │
 │ AppFileStorage               │────►│ WaveformExtractor       │
 │ Default*Repository           │     │ AudioTrimmer            │
 └─────────────────────────────┘     └─────────────────────────┘
```

Règle de dépendance : `feature` → `domain` ← `data`. Les ViewModels ne connaissent que les interfaces du domaine (`AudioLibraryRepository`, `WidgetRepository`, `WidgetRefresher`), ce qui permet de les tester avec des doublures en mémoire.

## Données

### Base Room (`click2play.db`)

| Table | Rôle | Clés |
|---|---|---|
| `audio_clips` | Fichiers importés | `id` auto |
| `widgets` | Configuration d'un widget | `app_widget_id` (attribué par Android) |
| `widget_items` | Playlist d'un widget | `id` auto, `position` pour l'ordre |

- `widget_items.app_widget_id` → `widgets` en **CASCADE** : supprimer un widget supprime sa playlist.
- `widget_items.clip_id` → `audio_clips` en **RESTRICT** : la base refuse de supprimer un clip utilisé. Le dépôt vérifie aussi en amont pour afficher les noms des widgets concernés.
- Les doublons sont naturels : chaque élément a sa propre clé.

### Fichiers

Stockage privé (`filesDir`), invisible des autres applications :

- `audio/` : copies des fichiers importés et fichiers découpés (noms UUID).
- `icons/` : icônes personnalisées, réduites à 256 px et enregistrées en PNG (limite de taille des `RemoteViews`).

Une icône importée mais non retenue (édition annulée, icône remplacée) est supprimée.

## Lecture

`PlaybackService` est un service de premier plan de type `mediaPlayback`, démarré par le `PendingIntent` du widget (autorisé sur Android 12+ car déclenché par une interaction utilisateur).

- **Règles de file** (`PlaybackQueue`, testée unitairement) : tout appui remplace la file et repart du premier fichier — couvre « réappui = recommencer » et « autre widget = arrêter et lancer ».
- **Focus audio** (`AudioFocusController`) : `AUDIOFOCUS_GAIN_TRANSIENT`, les autres applications se mettent en pause puis reprennent à la fin.
- **Notification** obligatoire : nom du widget et bouton *Arrêter*. Sur Android 13+, l'autorisation de notification est demandée au premier lancement ; sans elle, la lecture fonctionne mais la notification est masquée.
- Un compteur de *génération* invalide les rappels `MediaPlayer` d'une lecture remplacée.

## Découpage

1. `WaveformExtractor` décode le fichier en PCM (`PcmDecoder`, `MediaCodec`) et garde le pic de chaque colonne (`PeakAccumulator`).
2. L'utilisateur place deux poignées sur la forme d'onde (`WaveformSelector`) ; durée minimale 100 ms.
3. `AudioTrimmer` choisit la sortie selon le codec (`TrimOutput`) :

| Codec source | Sortie | Méthode |
|---|---|---|
| AAC | `.m4a` | copie des trames, sans réencodage |
| Opus | `.ogg` | copie des trames |
| Vorbis | `.webm` | copie des trames |
| PCM (WAV) | `.wav` | découpe exacte sans perte |
| autres (MP3, FLAC…) | `.m4a` | décodage puis encodage AAC |

En copie sans réencodage, la découpe se fait à la trame compressée près (environ 20 ms). Si le téléphone refuse le conteneur, on se rabat sur l'encodage AAC.

Le nouveau fichier est nommé par `CopyNameGenerator` : « Nom (2) », « Nom (3) »…

## Widget

- **Glance** (`Click2PlayWidget`) avec `SizeMode.Exact` : le nom s'affiche sous l'icône quand la hauteur atteint 100 dp (masqué en 1×1 sur la plupart des lanceurs). Constante : `Click2PlayWidget.LABEL_MIN_HEIGHT`.
- Le widget observe la configuration en base (`Flow`), il se met donc à jour seul pendant qu'une session Glance est active ; `WidgetRefresher.refresh` force le redessin après un enregistrement.
- `widgetFeatures="reconfigurable"` active l'option *Reconfigurer* des lanceurs Android 12+.
- Un widget sans configuration (ex. restauré sur un nouvel appareil) affiche « Appuyer pour configurer ».

## Faire évoluer l'application

- **Nouvel écran** : créer `feature/<nom>/` avec `<Nom>Screen.kt` (Route + Screen sans état) et `<Nom>ViewModel.kt`, puis ajouter la destination dans `ui/navigation/Click2PlayNavHost.kt`.
- **Nouvelle source de données** (cloud, synchronisation) : nouvelle implémentation des interfaces du domaine, liée dans `data/di/DataModule.kt`. Les ViewModels ne changent pas.
- **Schéma Room** : incrémenter `Click2PlayDatabase.version` et ajouter une migration ; le schéma exporté dans `app/schemas/` sert aux tests de migration.
- **Modularisation** : les paquets `core`, `domain`, `data`, `media` et `feature/*` ont été pensés pour devenir des modules Gradle (`:core`, `:domain`, `:data`, `:feature:library`…) quand le projet grandira.
- **Nouvelle langue** : ajouter `res/values-<code>/strings.xml`.
