# Architecture de Click2Play

## Vue d'ensemble

L'application suit l'architecture recommandée par Google (*Guide to app architecture*) : couche **UI** (Compose + ViewModel), couche **domaine** (modèles et règles), couche **données** (Room + fichiers). Les dépendances sont injectées avec **Koin** ([ADR 0010](adr/0010-injection-koin.md)).

```
 ┌──────────── UI ─────────────┐     ┌──── Widget (Glance) ────┐
 │ Screen ⇄ ViewModel (StateFlow)│     │ Click2PlayWidget        │
 └──────────────┬──────────────┘     └───────────┬─────────────┘
                │ interfaces du domaine           │ appui
                ▼                                 ▼
 ┌────────── domain ───────────┐     ┌──── PlaybackService ────┐
 │ AudioLibraryRepository       │◄────│ PlaylistPlayer          │
 │ WidgetRepository             │     │ AudioFocusController    │
 │ règles pures (tri, nommage)  │     └─────────────────────────┘
 └──────────────┬──────────────┘
                ▼
 ┌─────────── data ────────────┐     ┌───────── media ─────────┐
 │ Room (DAO, entités)          │     │ PcmDecoder              │
 │ AppFileStorage               │────►│ DefaultWaveformExtractor│
 │ Default*Repository           │     │ AudioTrimmer            │
 └─────────────────────────────┘     └─────────────────────────┘
```

Règle de dépendance : `feature` → `domain` ← `data`, `media`. `domain` n'importe rien d'Android. La CI le vérifie (`verifier-robustesse`). Les ViewModels ne connaissent que les interfaces du domaine (`AudioLibraryRepository`, `WidgetRepository`, `SettingsRepository`, `WidgetRefresher`, `PreviewPlayer`, `WaveformExtractor`), ce qui permet de les tester avec des doublures en mémoire.

## Injection de dépendances (Koin)

`Click2PlayApplication` démarre Koin avec `appModules` (`di/AppModules.kt`) :

| Module | Fichier | Contenu |
|---|---|---|
| `coroutinesModule` | `core/di/CoroutinesModule.kt` | Dispatchers (`named<IoDispatcher>()`, `named<DefaultDispatcher>()`), portée de l'application (`named<ApplicationScope>()`) |
| `databaseModule` | `data/di/DataModule.kt` | Base Room et DAO |
| `repositoryModule` | `data/di/DataModule.kt` | Stockage de fichiers, réglages de l'application, implémentations des dépôts du domaine |
| `mediaModule` | `media/di/MediaModule.kt` | Décodage, découpage, forme d'onde, mémoire de lecture, progression affichée, focus audio, lecteur d'aperçu |
| `widgetModule` | `widget/GlanceWidgetRefresher.kt` | Implémentation Glance de `WidgetRefresher` |
| `viewModelModule` | `feature/di/ViewModelModule.kt` | ViewModels des écrans |

- Durées de vie : `single` (une instance pour l'application) ou `factory` (une instance à chaque demande, ex. `PreviewPlayer` propre à chaque écran).
- Les écrans obtiennent leur ViewModel par `koinViewModel()`, `WidgetConfigActivity` par `by viewModel()` ; le `SavedStateHandle` est fourni par Koin.
- Le widget Glance et son récepteur implémentent `KoinComponent` ; `PlaybackService` utilise `by inject()`.
- `KoinModulesTest` vérifie que chaque dépendance a une définition : une définition manquante échoue en test et non au lancement.

## Données

### Base Room (`click2play.db`)

| Table | Rôle | Clés |
|---|---|---|
| `audio_clips` | Fichiers importés | `id` auto |
| `widgets` | Configuration d'un widget (nom facultatif, icône, couleur) | `app_widget_id` (attribué par Android) |
| `widget_items` | Playlist d'un widget | `id` auto, `position` pour l'ordre |

- `widget_items.app_widget_id` → `widgets` en **CASCADE** : supprimer un widget supprime sa playlist.
- `widget_items.clip_id` → `audio_clips` en **RESTRICT** : la base refuse de supprimer un clip utilisé. Le dépôt vérifie aussi en amont pour afficher les noms des widgets concernés.
- `widgets.shape` n'est plus lue depuis que tous les widgets sont ronds ([ADR 0012](adr/0012-widget-toujours-rond.md)) ; elle est gardée pour ne pas migrer la base.
- Les doublons sont naturels : chaque élément a sa propre clé.

- `audio_clips.emoji` et `widgets.icon_emoji` contiennent l'identifiant d'un emoji du catalogue. Les sons sans emoji (importés avant la version 3) en reçoivent un au lancement (`assignMissingEmojis`, appelé par `Click2PlayApplication`), et non dans la migration, qui ne connaît pas le catalogue.
- L'icône d'un widget est, dans cet ordre : `icon_file_name`, `icon_emoji`, sinon le symbole de lecture.

### Versions du schéma

| Version | Changement | Migration |
|---|---|---|
| 1 | Schéma initial | — |
| 2 | Colonne `widgets.shape` (`ROUNDED_SQUARE` par défaut) | `MIGRATION_1_2`, testée par `MigrationTest` |
| 3 | Colonnes `audio_clips.emoji` et `widgets.icon_emoji` (vides) | `MIGRATION_2_3`, testée par `MigrationTest` |

### Fichiers

Stockage privé (`filesDir`), invisible des autres applications :

- `audio/` : copies des fichiers importés et fichiers découpés (noms UUID).
- `icons/` : icônes personnalisées, réduites à 256 px et enregistrées en PNG (limite de taille des `RemoteViews`).

Une icône importée mais non retenue (édition annulée, icône remplacée) est supprimée.

## Lecture

`PlaybackService` est un service de premier plan de type `mediaPlayback`, démarré par le `PendingIntent` du widget (autorisé sur Android 12+ car déclenché par une interaction utilisateur). Il délègue sa notification (`PlaybackNotification`), ses intentions (`PlaybackIntents`), le suivi de la progression (`ProgressTracker`) et l'écoute du casque débranché (`NoisyAudioReceiver`).

- **Règles d'appui** (`TapPolicy`, testée unitairement) :
  - appui pendant la lecture du widget → pause ;
  - appui à l'arrêt → reprise à la position mémorisée, ou départ au début ;
  - deux appuis à moins de 400 ms → relance depuis le début. Le premier appui agit tout de suite (pas de délai d'attente) : en double-cliquant pendant la lecture, le son se coupe brièvement avant de repartir.
- **Positions** (`PlaybackMemory`, singleton en mémoire) : une par widget, conservée quand un autre widget joue, perdue si Android ferme l'application. Une position n'est réutilisée que si la playlist n'a pas changé (`SavedPosition.applicableTo`). Elle est effacée en fin de liste et par le bouton Arrêter.
- **Pause** : la position est enregistrée, le focus audio est **gardé** (la musique des autres applications reste en pause), la notification passe en « En pause » avec *Reprendre* et *Arrêter*, puis le service s'arrête (`STOP_FOREGROUND_DETACH`). Les instances successives du service partagent `PlaybackMemory`.
- **Focus audio** (`AudioFocusController`, singleton pour survivre à l'arrêt du service en pause) : `AUDIOFOCUS_GAIN_TRANSIENT`. Il est rendu en fin de liste et par *Arrêter* (les autres applications reprennent alors). Une perte définitive du focus (une autre application joue) met le widget en pause ; une perte passagère suspend le son et le reprend. Pendant une perte passagère, un appui redemande le focus : Android le refuse pendant un appel, et un widget en pause le reste, avec sa position.
- **Casque débranché** : le service écoute `ACTION_AUDIO_BECOMING_NOISY` et se met en pause.
- **Widget retiré** (`RemovedWidgetStopper`, singleton appelé par `Click2PlayWidgetReceiver`) : arrête la lecture du service actif ou, pendant une pause, rend le focus et retire la notification sans relancer le service, ce qu'Android interdit en arrière-plan.
- **Écoute dans l'application** (`DefaultPreviewPlayer`) : met en pause le widget en cours de lecture par `PlaybackMemory.activePlayback`, puis demande son propre focus transitoire, rendu à la fin. Un widget en pause garde le sien dessous. Toute perte du focus arrête l'écoute.
- **Notification** obligatoire pendant la lecture : nom du widget (ou du premier fichier) et bouton *Arrêter*. Sur Android 13+, l'autorisation de notification est demandée au premier lancement ; sans elle, la lecture fonctionne mais la notification est masquée.
- **Progression** ([ADR 0013](adr/0013-cercle-de-progression.md)) : une fois par pas (50 à 500 ms selon la durée de la playlist), écran allumé et son en cours, le service transmet sa position, lissée sur l'horloge par `SmoothPosition`, à `ProgressReporter`. Celui-ci la convertit en demi-degrés de la durée totale de la playlist (`WidgetProgress.at`), la range dans `WidgetProgressStore` (singleton en mémoire) et redessine le widget seulement si elle a changé. Il travaille dans la portée de l'application, car le service s'arrête avant le dernier dessin (pause, cercle complet gardé 1 s en fin de liste).
- **Enchaînement** (`PlaylistPlayer`, `ExoPlaylistPlayer`, [ADR 0017](adr/0017-lecture-avec-exoplayer.md)) : ExoPlayer reçoit toute la playlist et prépare le fichier suivant à l'avance. Une seule sortie audio sert pour toute la liste : les fichiers sont ramenés en stéréo, à la fréquence du premier (`SteadyFormatProcessors.kt`). Un fichier illisible est sauté. L'écoute et la découpe dans l'application gardent `MediaPlayer`.
- Un compteur de *génération* invalide le chargement d'une lecture remplacée.

## Découpage

1. `DefaultWaveformExtractor` décode le fichier en PCM (`PcmDecoder`, `MediaCodec`) et garde le pic de chaque colonne (`PeakAccumulator`).
2. L'utilisateur place deux poignées sur la forme d'onde (`WaveformSelector`) ; durée minimale 100 ms. Une marge de 28 dp éloigne les poignées des bords de l'écran (gestes système), le glissement est relatif (la poignée suit le déplacement du doigt sans sauter), et des boutons −/+ ajustent chaque poignée de 0,1 s.
3. `AudioTrimmer` choisit la sortie selon le codec (`TrimOutput`) :

| Codec source | Sortie | Méthode |
|---|---|---|
| AAC | `.m4a` | copie des trames, sans réencodage |
| Opus | `.ogg` | copie des trames |
| Vorbis | `.webm` | copie des trames |
| PCM (WAV) | `.wav` | découpe exacte sans perte |
| autres (MP3, FLAC…) | `.m4a` | décodage puis encodage AAC |

En copie sans réencodage, la découpe se fait à la trame compressée près (environ 20 ms). Si le téléphone refuse le conteneur, on se rabat sur l'encodage AAC.

Le nom est demandé à l'enregistrement ; `CopyNameGenerator` propose « Nom (2) », « Nom (3) »…

## Emojis

- Catalogue ([ADR 0016](adr/0016-emojis-et-ambiance-chaleureuse.md)) : 1 021 images vectorielles dans `res-emoji/drawable` et `core/emoji/EmojiCatalog.kt`, générés par [`tools/emojis`](../tools/emojis/README.md). Ne pas les modifier à la main.
- `Emojis` donne la recherche (français et anglais, noms avant mots-clés) et le tirage au hasard.
- Un identifiant est enregistré en base : ne jamais le renommer ni le retirer. Un identifiant inconnu affiche les notes de musique pour un son, le symbole ▶ pour un widget.
- `EmojiPickerDialog` sert aux sons et aux widgets ; `EmojiTile` affiche l'emoji d'un son sur une couleur pastel tirée de son identifiant.

## Widget

- **Glance** (`Click2PlayWidget`, contenu dans `WidgetContent`) avec `SizeMode.Exact`. Toujours un cercle inscrit dans la place disponible ([ADR 0012](adr/0012-widget-toujours-rond.md)). La couleur de fond est un ovale teinté (`drawable/widget_disc.xml`) ; une image personnalisée le remplace (`ContentScale.Crop`, coins coupés par `cornerRadius`), déjà posée sur la couleur de fond. Jamais deux dessins au bord du rond : leurs bords lissés se superposeraient en pixels visibles ; le symbole de lecture par défaut a une marge de 17 % du diamètre, un emoji de 21 % pour ne pas toucher le cercle de progression.
- Le nom est facultatif. S'il est renseigné, il s'affiche sous le rond, qui rétrécit d'autant, quand le widget mesure au moins 100 dp de haut. Constantes : `WidgetLayout`. Il est blanc et ombré comme les noms du lanceur, car il est posé sur le fond d'écran (`layout/widget_label.xml`, Glance ne sachant pas ombrer un texte). Dans l'application, un widget sans nom est désigné par le nom de son premier fichier (`WidgetNaming`).
- L'icône par défaut est blanche ou noire selon la couleur de fond, par la même règle que le cercle de progression (`ColorUtils.contentColorFor`, [ADR 0020](adr/0020-symbole-et-cercle-de-meme-couleur.md)). Une icône personnalisée n'est pas teintée.
- Réglages validés par le propriétaire le 2026-12-23 : double appui 400 ms, nom affiché dès 100 dp, extrait d'au moins 100 ms, marge de la forme d'onde 28 dp, icônes réduites à 256 px, couleur automatique de l'icône par défaut.
- Cercle de progression : `ProgressBar` native (`layout/widget_progress.xml`) posée sur le rond, en retrait du bord, blanche ou noire (`layout/widget_progress_dark.xml`) selon `ColorUtils.contentColorFor` ([ADR 0019](adr/0019-couleur-du-cercle.md)). Pour une image, `DiscImage` relève les pixels sous le cercle, une fois au chargement. Une progression figée n'est plus affichée si la playlist a changé (`WidgetProgress.appliesTo`).
- Le widget observe la configuration en base et la progression (`Flow`), il se met donc à jour seul pendant qu'une session Glance est active ; `WidgetRefresher.refresh` force le redessin après un enregistrement.
- `widgetFeatures="reconfigurable"` active l'option *Reconfigurer* des lanceurs Android 12+.
- Un widget sans configuration (ex. restauré sur un nouvel appareil) affiche « Appuyer pour configurer ».

## Logo et couleurs

- Logo ([ADR 0014](adr/0014-logo-et-couleurs-accordees.md)) : icône adaptative (`mipmap-anydpi/ic_launcher.xml`), fond dégradé `ic_launcher_background`, dessin `ic_launcher_foreground` qui sert aussi aux « icônes à thème » d'Android. `ic_notification` reprend le même dessin, agrandi et sans transparence.
- Thème (`ui/theme/Theme.kt`) : couleurs fixes, accordées au logo, claires ou sombres ; formes arrondies ; titres en Space Grotesk ([ADR 0016](adr/0016-emojis-et-ambiance-chaleureuse.md), [ADR 0018](adr/0018-fond-teinte.md)). L'orange (`tertiary`) est réservé à l'action principale et à l'arrêt d'un son ; tous les textes ont un contraste d'au moins 4,5 (`ThemeContrastTest`). Les couleurs dynamiques d'Android ne sont pas utilisées.
- Clair ou sombre ([ADR 0015](adr/0015-choix-clair-ou-sombre.md)) : `SettingsRepository` expose le `ThemeMode` choisi. Chaque activité affiche son contenu par `setThemedContent`, qui applique ce choix au thème et aux barres du système. Le bouton est `ThemeModeButton`.
- `ColorUtils.DEFAULT_BACKGROUND` (nouveau widget) et `widget_default_background` (aperçu du sélecteur) doivent rester identiques.

## Faire évoluer l'application

- **Doublon à l'import** : `DefaultAudioLibraryRepository` compare le contenu du fichier copié à ceux de même taille (`size_bytes`), sans empreinte en base. Un doublon n'est pas gardé ; s'il est accepté, il est relu depuis son `Uri`, dont l'accès dure autant que l'écran.
- **Écran à enregistrer** : `leaveGuard` (`ui/components`) demande confirmation avant de quitter, d'après la propriété `hasChanges` de l'état. La saisie en cours est gardée dans le `SavedStateHandle` (`SavedWidgetDraft`, `TrimViewModel`), pour survivre à une fermeture par Android ([ADR 0021](adr/0021-saisie-gardee-par-android.md)). Bouton qui efface : `DestructiveTextButton`.
- **Nouvel écran** : créer `feature/<nom>/` avec `<Nom>Screen.kt` (Route + Screen sans état) et `<Nom>ViewModel.kt`, déclarer le ViewModel dans `feature/di/ViewModelModule.kt`, puis ajouter la destination dans `ui/navigation/Click2PlayNavHost.kt`.
- **Nouvelle source de données** (cloud, synchronisation) : nouvelle implémentation des interfaces du domaine, déclarée dans `repositoryModule` (`data/di/DataModule.kt`). Les ViewModels ne changent pas.
- **Schéma Room** : incrémenter `Click2PlayDatabase.version` et ajouter une migration ; le schéma exporté dans `app/schemas/` sert aux tests de migration ; il est enregistré par le workflow « Captures de référence » et vérifié par la CI.
- **Modularisation** : les paquets `core`, `domain`, `data`, `media` et `feature/*` ont été pensés pour devenir des modules Gradle (`:core`, `:domain`, `:data`, `:feature:library`…) quand le projet grandira.
- **Nouvelle langue** : ajouter `res/values-<code>/strings.xml`.
