# Journal des modifications

Toutes les évolutions notables de Click2Play sont consignées ici.
Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/) ; versions : [SemVer](https://semver.org/lang/fr/).

## [Non publié]

### Projet

- Test du cercle de lecture sur émulateur : n'échoue plus quand Android réinitialise les widgets juste après l'installation.
- Agents : le hook de rappel leur donne aussi la stratégie de test commune (`regles/tests.md`) (fichiers communs).
- Agents : hook de rappel mis à jour (fichier commun). Sans effet ici : il concerne les applis de jeux.
- Agents : le hook de rappel leur donne aussi les règles de design (`regles/design.md`, `regles/pages.md`) quand ils touchent à un écran, un widget, un texte ou une image (fichier commun).

## [1.6.0] - 2026-12-27

### Ajouté

- *À propos* : « Signaler un problème », par e-mail ou sur GitHub, avec la version et le téléphone déjà remplis.

### Corrigé

- Onglet *Sons* et réglages d'un widget : les noms longs des sons s'affichent en entier, sur plusieurs lignes.
- Découpage : un nom trop long pour le titre se termine par « … ».
- Une action qui échoue (renommer, supprimer, changer l'emoji, importer, nommer un extrait) affiche un message au lieu de fermer l'application.

### Projet

- Réglages d'un widget : écran découpé en trois fichiers, sans changement d'affichage.
- Fonctions Compose limitées à moins de 100 lignes, vérifié par detekt (`detektCompose`).
- Noms et taille des fichiers contrôlés par la CI (`verifier-decoupage`).
- Bibliothèque, service de lecture et tests d'écran découpés en fichiers de moins de 300 lignes, sans changement de comportement.
- Agents : le hook de rappel des règles leur donne aussi les pièges connus du code (fichier commun).
- Écran des widgets testé, raison donnée à chaque `@Suppress`, et couverture des tests qui ne peut plus baisser sous 72 % (CI).
- Couche `domain` sans dépendance à Android : les fichiers à importer y sont désignés par leur adresse en texte. Couches, tests des ViewModels et erreurs signalées contrôlés par la CI (`verifier-robustesse`).
- Modèle de PR : un bug corrigé vient avec un test qui échouait avant la correction (fichier commun).

## [1.5.2] - 2026-12-26

### Modifié

- Widget : le cercle de lecture n'a plus de liseré sombre. Il devient noir quand la couleur ou l'image du widget est trop claire pour le blanc (ADR 0019).
- Widget : le symbole ▶ a la même couleur que le cercle. Il devient blanc sur les couleurs vives, comme le rouge ou le bleu, où il était noir (ADR 0020).
- Fenêtres : « Supprimer » (un son) et « Abandonner » (des changements) sont en rouge.

### Corrigé

- Widget : plus de pixels visibles autour du rond et du cercle de lecture.
- Réglages d'un widget et découpage : ce qui n'est pas encore enregistré est retrouvé si Android ferme l'application en arrière-plan (ADR 0021).

## [1.5.1] - 2026-12-25

### Modifié

- Fond de l'application bleu-violet très pâle, à la place du crème (ADR 0018).
- Widget : le cercle blanc est plus fin.
- Widget : un fichier MIDI est sauté, le nouveau lecteur ne le lit pas.

### Corrigé

- Widget : plus d'à-coup ni de saut du cercle entre deux fichiers, même de formats différents. La lecture utilise un nouveau lecteur (ADR 0017).

## [1.5.0] - 2026-12-25

### Ajouté

- Widget : un emoji peut servir d'icône, parmi 1 021 (visages, fêtes et sports, nature, nourriture, voyages, objets), avec une recherche en français et en anglais.
- Sons : chacun a un emoji, tiré au hasard à l'import et modifiable. Les sons déjà présents en reçoivent un.

### Modifié

- Application plus chaleureuse : fond crème, cartes arrondies, titres et boutons colorés, écrans vides illustrés. L'affichage sombre suit le même esprit.
- Onglet *Widgets* : les widgets s'affichent en grand, comme sur l'écran d'accueil.
- Le triangle de lecture a des angles arrondis, dans les widgets, l'application, le logo et la notification.
- « Bibliothèque » devient « Sons », « Importer » devient « Ajouter un son » ; textes plus simples.

## [1.4.1] - 2026-12-24

### Corrigé

- Widget : le son et le cercle ne marquent plus de pause entre deux fichiers. Le suivant est préparé à l'avance.

## [1.4.0] - 2026-12-24

### Modifié

- Widget : le cercle de progression avance de façon plus fluide, jusqu'à 20 fois par seconde au lieu de 2.

## [1.3.0] - 2026-12-24

### Modifié

- Découpage : une disquette remplace le bouton « Enregistrer en nouveau fichier », qui s'affichait mal en français.
- Découpage : le nom de l'extrait est demandé à l'enregistrement ; « Nom (2) » reste proposé.

### Corrigé

- Découpage : la forme d'onde était plate, un débordement de calcul faisant ignorer tout le son.
- Widgets bloqués sur l'image de chargement dans la version release : R8 retirait un constructeur dont WorkManager a besoin pour les dessiner. La CI pose désormais un widget de la version release sur un émulateur.

## [1.2.0] - 2026-12-24

### Sécurité

- Première version signée avec la clé de publication propre à click2play : installer `click2play-1.2.0-release.apk`. **Désinstaller une fois l'appli avant** (les sons et les widgets sont à refaire) : Android refuse une mise à jour signée avec une autre clé. Les versions suivantes s'installeront par-dessus.
- La clé de signature des versions de test n'est plus dans le dépôt, devenu public : elle est rangée dans les Secrets GitHub.

### Modifié
- Nettoyage hebdomadaire des branches terminées, commun aux repos d'Apps-505. Aucun effet sur l'application.
- Sessions cloud : bibliothèques téléchargées par un miroir de Maven Central, qui refuse par moments les requêtes (hook commun). Aucun effet sur l'application.
- Guide : effet d'une liste modifiée pendant la lecture corrigé, sauvegarde d'Android expliquée.
- Nouveau logo : un bouton de lecture qui émet du son, sur fond bleu-violet, repris dans la notification (ADR 0014).
- Couleurs de l'interface et des nouveaux widgets accordées au logo ; l'interface ne suit plus les couleurs du fond d'écran. Les widgets déjà posés gardent leur couleur.
- Réglages d'un widget : « Icône de l'application » devient « Symbole ▶ ».
- Modèle de PR : cases pour la documentation fonctionnelle et pour les pièges trouvés en travaillant (règles communes). Aucun effet sur l'application.
- Widgets toujours ronds, y compris ceux déjà posés : le réglage *Forme* disparaît (ADR 0012). L'image choisie remplit le rond, l'icône par défaut est le symbole ▶ seul et le nom s'affiche sous le rond. Aperçus de l'application et du sélecteur de widgets mis à jour.
- Hook de rappel : l'agent reçoit les règles communes au moment où son action en relève. Aucun effet sur l'application.
- La CI refuse tout avertissement du compilateur Kotlin ; la compilation locale les signale sans échouer.
- CI plus rapide sur les PR : rien à compiler pour de la documentation seule, tests sur émulateur seulement si la base peut être touchée ; tout reste vérifié sur `main` (ADR 0011).
- Les ViewModels ne dépendent plus que d'interfaces : lecteur d'aperçu et forme d'onde passent par `PreviewPlayer` et `WaveformExtractor` (domaine). Tests du ViewModel de découpage. Aucun changement visible.
- Fichiers communs aux applis d'Apps-505, copiés du repo standards et comparés par la CI : hook de démarrage, procédures pour les agents (`.claude/skills/`), modèle de PR, formulaire d'évolution, modèle d'ADR. Formulaire de bug aligné entre les applis.
- Hook de démarrage et `AGENTS.md` adaptés aux règles communes découpées par sujet (`regles/` du repo standards).
- Avertissements du compilateur Kotlin corrigés : une erreur à la libération d'un lecteur ou d'un codec est désormais journalisée au lieu d'être ignorée. Aucun changement visible.
- Dispatcher des lectures d'icônes injecté par Koin dans le widget et son aperçu, au lieu d'être écrit en dur (règle commune). Aucun changement visible.
- `.editorconfig` et `detekt.yml` communs aux applis d'Apps-505, comparés à la référence par la CI ; detekt analyse aussi les tests instrumentés. Code adapté aux limites plus strictes, sans changement de comportement.
- Workflow « Captures de référence », commun aux applis d'Apps-505 : enregistre les images de référence et le schéma Room depuis l'onglet Actions, et commente la PR avec les images avant et après. La CI vérifie que le schéma Room est enregistré et qu'un schéma publié ne change pas.
- Release : workflow commun d'Apps-505/standards. Vérifications (ktlint, detekt, tests, lint) avant le build ; l'étiquette doit avoir la forme `vX.Y.Z` et le CHANGELOG une section pour la version ; avertissement dans la Release en cas d'échec ; essai à blanc possible depuis l'onglet Actions.
- CI : étapes communes (préparation, version, clé de test, tests sur émulateur, Dependabot) reprises des actions partagées d'Apps-505/standards ; nouvelles tentatives de téléchargement en cas d'erreur 429 de Maven Central.
- Code reformaté au style ktlint Android Studio, commun aux projets Apps-505. Aucun changement de comportement.
- Injection de dépendances : Koin 4.2 remplace Hilt, comme dans papayo-reloaded (ADR 0010). Aucun changement visible dans l'appli ; le câblage est vérifié par un test.
- Mise à jour groupée de la chaîne d'outils : Gradle 9.9, Android Gradle Plugin 9.5 (Kotlin intégré), Kotlin 2.5 (aligné sur papayo-reloaded, possible depuis le retrait de Hilt), KSP 2.3, compilation et cible Android 17 (API 37).
- Mise à jour des bibliothèques : Compose (BOM 2026.12), Room 2.8, Glance 1.2, Navigation 2.10, coroutines 1.11, Robolectric 4.18, Roborazzi 1.82, Kover 0.9.11, ktlint-gradle 15.
- Dependabot regroupe désormais toutes les dépendances Gradle dans une seule pull request (et les actions GitHub dans une autre).
- Corrections demandées par les nouvelles vérifications du lint (ressources lues via `LocalResources`, `toUri`).
- Moteur ktlint 2.0.0, version fixée dans le catalogue de versions, comme dans papayo-reloaded.

### Ajouté
- « À propos », par l'icône ⓘ en haut à droite des onglets : version, licences et lien vers la politique de confidentialité (`PRIVACY.md`), avec une adresse de contact dédiée aux applis.
- `LICENSE` : tous droits réservés, le repo restant public pour être consulté. Décision du propriétaire du 2026-12-24.
- Import : si un son est déjà dans la bibliothèque, même sous un autre nom, l'application demande s'il faut l'importer quand même. Une seule question pour tous les doublons.
- Confirmation avant de quitter les réglages d'un widget ou le découpage sans enregistrer, si quelque chose a changé.
- `docs/REGLES.md` : règles fonctionnelles validées par le propriétaire, qui font foi en cas d'écart avec le code.
- Bouton en haut à droite de l'application pour choisir l'affichage : comme le téléphone, clair ou sombre (ADR 0015).
- Cercle blanc autour du widget pendant la lecture : il indique l'avancée dans toute la liste de fichiers, se fige en pause et disparaît une seconde après la fin (ADR 0013).
- `AGENTS.md` et `CLAUDE.md` : les agents lisent les règles communes des projets Apps-505 (`RULES.md` du repo `standards`).
- Hook de démarrage Claude Code : les règles communes (`RULES.md` du repo standards) sont chargées à chaque session, avec un avertissement si elles sont inaccessibles.

### Corrigé
- Écouter un son dans l'application met en pause la musique des autres applications et le widget en cours de lecture, au lieu de s'y mélanger. La musique reprend ensuite, le widget reste en pause.
- Débrancher ou déconnecter le casque met le widget en pause, au lieu de continuer sur le haut-parleur.
- Un appui pendant un appel ne fait plus perdre la position d'un widget en pause, et ne relance plus le son par-dessus l'appel.
- Retirer un widget de l'écran d'accueil arrête sa lecture ; s'il était en pause, sa notification disparaît.

## [1.1.0] - 2026-12-20

### Ajouté
- Forme du widget au choix : carré arrondi ou rond.
- Appuis sur le widget : pause pendant la lecture, reprise à la position mémorisée, relance depuis le début par double appui.
- Notification « En pause » avec les boutons Reprendre et Arrêter.
- Découpage : boutons −/+ pour ajuster le début et la fin de 0,1 s.
- Signature des versions de test avec une clé fixe : les mises à jour s'installent par-dessus.
- Analyse du code dans le CI : ktlint (style), detekt (mauvaises pratiques), lint Android bloquant.
- Tests d'écran (Roborazzi) avec images de référence, mesure de couverture (Kover), tests instrumentés sur émulateur dans le CI.
- Compilation de la version finale (R8) dans le CI.
- Publication : une Release GitHub (étiquette `vX.Y.Z`) joint automatiquement l'APK.
- Numéro de version calculé automatiquement (nombre de commits).
- Dependabot, modèles d'issues et de pull requests.
- Documentation : guide d'utilisation, décisions d'architecture (ADR), ce journal.

### Modifié
- Le nom du widget est facultatif ; un widget sans nom est désigné par son premier fichier.
- Découpage : marge sur les côtés et glissement relatif des poignées.
- Pendant une pause, la musique des autres applications reste en pause.

### Corrigé
- Erreur du lint dans l'aperçu du widget.

## [1.0.0] - 2026-12-20

### Ajouté
- Bibliothèque audio : import multiple, recherche, tri, écoute, renommage, découpage, suppression protégée.
- Widgets configurables : nom, icône, couleur, playlist ordonnée avec doublons.
- Lecture en service de premier plan avec notification et gestion du focus audio.
- Interface en français et en anglais.

[Non publié]: https://github.com/Apps-505/click2play/compare/v1.6.0...HEAD
[1.6.0]: https://github.com/Apps-505/click2play/compare/v1.5.2...v1.6.0
[1.5.2]: https://github.com/Apps-505/click2play/compare/v1.5.1...v1.5.2
[1.5.1]: https://github.com/Apps-505/click2play/compare/v1.5.0...v1.5.1
[1.5.0]: https://github.com/Apps-505/click2play/compare/v1.4.1...v1.5.0
[1.4.1]: https://github.com/Apps-505/click2play/compare/v1.4.0...v1.4.1
[1.4.0]: https://github.com/Apps-505/click2play/compare/v1.3.0...v1.4.0
[1.3.0]: https://github.com/Apps-505/click2play/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/Apps-505/click2play/releases/tag/v1.2.0
