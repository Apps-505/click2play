# Click2Play

Application Android qui crée des **widgets d'écran d'accueil** lisant une liste de fichiers audio à l'appui.

- Les fichiers audio sont importés depuis l'explorateur de fichiers du téléphone (sélection multiple) et **copiés** dans l'application.
- Chaque widget est rond ; il a un nom facultatif, une icône (le symbole ▶, un emoji ou une image importée), une couleur de fond et une **playlist ordonnée** (doublons permis).
- **Appuis sur un widget :**
  - à l'arrêt : reprise là où la lecture s'était arrêtée, ou lecture depuis le début ;
  - pendant la lecture : pause (la notification propose Reprendre et Arrêter) ;
  - double appui (moins de 0,4 s) : relance depuis le premier fichier ;
  - un appui sur un autre widget met le premier en pause et lance le second ; chaque widget garde sa position tant que l'application reste en mémoire.
- Un cercle blanc ou noir, selon le fond, autour du widget indique l'avancée de la lecture dans la playlist.
- La bibliothèque donne un emoji à chaque son et permet de rechercher, trier (nom, date d'ajout), écouter, renommer, changer l'emoji, **découper** (nouveau fichier, original conservé) et supprimer (refusé si le fichier est utilisé par un widget).

## Prérequis

| Outil | Version |
|---|---|
| Android Studio | Version récente compatible avec Android Gradle Plugin 9.5 |
| JDK | 17 (fourni par Android Studio) |
| SDK Android | API 37.1 (Android 17), installée automatiquement par Android Studio |
| Appareil / émulateur | Android 12 (API 31) minimum |

## Démarrer

1. Ouvrir le dossier `Click2Play` dans Android Studio et laisser la synchronisation Gradle se terminer.
2. Lancer la configuration **app** sur un appareil ou un émulateur.
3. Ajouter quelques fichiers audio dans l'onglet *Sons*.
4. Sur l'écran d'accueil : appui long sur un espace vide → *Widgets* → *Click2Play*. L'écran de configuration s'ouvre à la pose.

En ligne de commande :

```bash
./gradlew assembleDebug              # APK de test : app/build/outputs/apk/debug/
./gradlew testDebugUnitTest          # tests unitaires (JVM)
./gradlew verifyRoborazziDebug       # tests d'écran : comparaison aux images de référence
./gradlew recordRoborazziDebug       # tests d'écran : mise à jour des images de référence
./gradlew koverVerifyDebug           # couverture minimale (CI)
./gradlew koverHtmlReportDebug       # couverture : app/build/reports/kover/htmlDebug/
./gradlew connectedDebugAndroidTest  # tests instrumentés (appareil ou émulateur)
./gradlew :releasetest:connectedReleaseAndroidTest -PtestSignedRelease  # version release (R8)
./gradlew ktlintCheck detekt         # style et analyse statique (ktlintFormat corrige le style)
./gradlew lintDebug                  # lint Android (les avertissements sont bloquants)
CI=true ./gradlew assembleDebug      # comme la CI : les avertissements du compilateur sont bloquants
```

Le guide pour les utilisateurs est dans [docs/GUIDE.md](docs/GUIDE.md), les règles que l'application doit suivre dans [docs/REGLES.md](docs/REGLES.md).

## Modifier un widget

- **Android 12+** : appui long sur le widget → *Reconfigurer* (crayon). Certains lanceurs ne proposent pas cette option.
- **Toujours possible** : onglet *Widgets* de l'application → appui sur le widget.

## Organisation du code

```
app/src/main/java/com/leclaude/click2play/
├── di/            Liste des modules Koin chargés au démarrage
├── core/          Utilitaires transverses (injection des coroutines, formatage, couleurs, catalogue d'emojis)
├── domain/        Modèles, interfaces de dépôts, règles métier pures
├── data/          Room (entités, DAO), stockage de fichiers, implémentations des dépôts
├── media/         Décodage PCM, forme d'onde, découpage, service de lecture, aperçu
├── widget/        Widget Glance, récepteur système, rafraîchissement
├── feature/       Un paquet par écran : library, trim, widgets, widgetconfig
└── ui/            Thème, navigation, composants partagés
```

Le détail des choix techniques est dans [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

Les emojis sont générés : voir [tools/emojis](tools/emojis/README.md).

## Tests

| Type | Emplacement | Couvre |
|---|---|---|
| Unitaires (JVM) | `app/src/test` | Nommage des copies et des widgets sans nom, recherche et tri, règles d'appui (pause, reprise, double appui), positions mémorisées, progression affichée, calculs PCM, forme d'onde, en-tête WAV, choix du format de découpage, bornes de sélection, contraste, catalogue d'emojis (images, recherche, tirage), ViewModels Bibliothèque et Découpage, câblage de l'injection de dépendances (Koin) |
| Écran (Roborazzi + Robolectric) | `app/src/test/.../screenshot`, images dans `app/src/test/screenshots/` | Bibliothèque (pleine et vide), découpage, configuration d'un widget, onglet Widgets, choix d'un emoji, en clair et en sombre ; choix clair ou sombre, aperçus du widget, widget tel qu'envoyé au lanceur, logo |
| Instrumentés | `app/src/androidTest` | Schéma Room : ordre et doublons, CASCADE, RESTRICT, widgets sans nom ; migrations 1 → 2 et 2 → 3, emojis ; forme d'onde et découpage avec les décodeurs d'Android ; fluidité du cercle sur un widget posé ; enchaînement des fichiers |
| Version release | `releasetest` | Application réduite par R8 : le widget posé sort de l'image de chargement |

Après une modification volontaire de l'interface, mettre à jour les images avec le workflow « Captures de référence » (onglet *Actions* → *Run workflow*, sur la branche de la PR), puis vérifier chaque image dans le commentaire qu'il ajoute à la PR. Un commit d'agent (vide au besoin) lance ensuite la CI et débloque la PR.

La couverture est mesurée par Kover (le code généré par Room est exclu).

## Conventions

- Kotlin, style ktlint **Android Studio** (`ktlint_code_style = android_studio`), commun aux projets Apps-505 ; règles de formatage dans `.editorconfig`, d'analyse dans `config/detekt/detekt.yml` et `detekt-compose.yml`. Ces fichiers sont des copies de la [référence commune](https://github.com/Apps-505/standards#fichiers-communs), vérifiées par la CI.
- Identifiants et noms de fichiers en anglais ; documentation (KDoc, docs) en français.
- Découpage des fichiers et des fonctions : [règles communes](https://github.com/Apps-505/standards/blob/main/regles/code.md#découpage-et-noms), contrôlées par la CI. Suffixes `ViewModel`, `Screen`/`Route`, `Repository`, `Dao`, `Entity`.
- Toute modification du schéma Room incrémente la version de la base et fournit une migration ; les schémas sont exportés dans `app/schemas/`, enregistrés par le workflow « Captures de référence » et vérifiés par la CI.
- Chaînes d'interface uniquement dans `res/values` (anglais, par défaut) et `res/values-fr` (français).

## Signature

Les versions de test sont signées avec une clé fixe, rangée dans les *Secrets* GitHub (`DEBUG_KEYSTORE_BASE64` : fichier de clé encodé en base64, `DEBUG_KEYSTORE_PASSWORD`) et jamais dans le dépôt, qui est public : chaque nouvel APK produit par la CI s'installe par-dessus le précédent sans perdre les données. Sans ces secrets (PR de Dependabot, compilation locale), l'APK est signé avec une clé jetable et ne s'installe pas par-dessus. Cette clé ne doit pas servir à publier l'application : une publication demande une clé secrète distincte. Voir l'[ADR 0009](docs/adr/0009-cle-de-test-dans-les-secrets.md).

La version release est signée seulement si ces Secrets GitHub du dépôt existent : `RELEASE_KEYSTORE_BASE64` (fichier de clé encodé en base64), `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`. Cette clé est propre à click2play. Sans elle, l'APK release n'est pas compilé à la release (non signé, il ne s'installerait pas) et seul l'APK de test est joint. Les deux APK ont des clés différentes : passer de l'un à l'autre oblige à désinstaller l'application.

## Intégration continue

| Workflow | Déclenchement | Étapes |
|---|---|---|
| `ci.yml` | Push sur `main`, pull request | ktlint, detekt, build debug (APK téléchargeable), tests unitaires et d'écran, couverture, lint, build release (R8) ; tests instrumentés et test de la version release sur émulateur Android 12 dans un second job |
| `release.yml` | Publication d'une Release GitHub ; à la main ou PR qui le modifie (essai à blanc) | Contrôle de l'étiquette et du CHANGELOG, ktlint, detekt, tests, lint, APK joint à la Release (workflow commun `release-android.yml` du repo standards) |
| `nettoyer-branches.yml` | Chaque lundi ; à la main (à blanc par défaut) | Supprime les branches terminées et signale les autres (fichier commun, [README du repo standards](https://github.com/Apps-505/standards#nettoyage-des-branches)) |
| `screenshots.yml` (« Captures de référence ») | À la main, sur la branche d'une PR | Enregistre et committe les images de référence et le schéma Room, commente la PR avec les images avant et après (workflow commun `captures-reference.yml` du repo standards) |

Sur une PR, `ci.yml` ne lance que l'utile : rien pour de la documentation seule, pas d'émulateur si rien ne touche la base, le widget ni les décodeurs (chemins dans `.github/portee-ci.txt`, [ADR 0011](docs/adr/0011-ci-allegee-sur-les-pr.md)). Sur `main`, tout est vérifié.

Les étapes communes aux applis d'Apps-505 (préparation Java et Gradle, version, clé de test, tests sur émulateur, tri des vérifications, fusion automatique des PR de Dependabot) sont des actions partagées du repo [Apps-505/standards](https://github.com/Apps-505/standards#actions-de-ci-partagées).

Dependabot (`.github/dependabot.yml`) propose chaque semaine les mises à jour des bibliothèques et des actions.

## Versions et publication

- Le nom de version (`appVersionName`) est dans `gradle.properties` ; le code de version est le nombre de commits, calculé par le CI, donc toujours croissant.
- Pour publier : un agent prépare la version (section `## [X.Y.Z]` du CHANGELOG, `appVersionName` dans `gradle.properties`), puis sur GitHub *Releases* → *Draft a new release*, créer l'étiquette `vX.Y.Z`, *Generate release notes* et publier. L'APK `click2play-X.Y.Z.apk` (plus `click2play-X.Y.Z-release.apk` si la clé de publication existe) est joint automatiquement quelques minutes plus tard ; en cas d'échec, la description de la Release commence par « ⚠️ APK non joints ». Procédure détaillée : [README du repo standards](https://github.com/Apps-505/standards#publier-une-version-depuis-un-téléphone).

## Documentation

- [Guide d'utilisation](docs/GUIDE.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Décisions d'architecture (ADR)](docs/adr/README.md)
- [Politique de confidentialité](PRIVACY.md)
- [Journal des modifications](CHANGELOG.md)
- [Règles de travail des agents](AGENTS.md)

## Contribuer

Les évolutions passent par une pull request (modèle fourni) ; les bugs et idées par une issue (formulaires fournis).

## Licence

Tous droits réservés : voir [`LICENSE`](LICENSE). Les éléments de tiers gardent leur licence.
