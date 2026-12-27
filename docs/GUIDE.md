# Guide d'utilisation de Click2Play

Click2Play place sur l'écran d'accueil des widgets qui jouent une liste de sons quand on appuie dessus.

## 1. Installer l'application

1. Sur GitHub, ouvrez la dernière *Release* du dépôt et téléchargez le fichier `click2play-X.Y.Z-release.apk` (l'autre, sans `-release`, sert aux essais).
2. Touchez le fichier téléchargé. Si Android le demande, autorisez l'installation depuis cette source.
3. Au premier lancement, autorisez les notifications : elles affichent la lecture en cours et ses boutons.

Les versions suivantes s'installent par-dessus, sans perdre vos sons ni vos widgets. Seule exception : si une version d'essai ou une version antérieure à la 1.2.0 est installée, désinstallez-la d'abord ; vos sons et vos widgets seront à refaire.

### Affichage clair ou sombre

L'icône en haut à droite des onglets *Sons* et *Widgets* ouvre trois choix : **Comme le téléphone** (au départ), **Clair** ou **Sombre**. L'application garde votre choix ; les widgets de l'écran d'accueil ne changent pas.

## 2. Ajouter des sons

1. Onglet **Sons** → **Ajouter un son**.
2. Choisissez un ou plusieurs fichiers audio (MP3, M4A, OGG, WAV, FLAC…).

Les fichiers sont copiés dans l'application : vous pouvez supprimer ou déplacer les originaux.

Si un son est déjà dans la bibliothèque, même sous un autre nom, l'application demande s'il faut l'ajouter quand même ou l'ignorer. Les autres fichiers sont déjà ajoutés.

Chaque son reçoit un emoji au hasard, pour le repérer d'un coup d'œil.

Dans l'onglet *Sons* :

| Action | Comment |
|---|---|
| Écouter | Bouton ▶ à droite du son (■ pour arrêter) |
| Écouter pendant une musique | La musique se met en pause, puis reprend. Un widget en cours de lecture se met en pause et y reste : touchez-le pour reprendre |
| Rechercher | Champ *Rechercher un son* en haut ; les accents et majuscules sont ignorés |
| Trier | Icône de tri : par nom ou par date d'ajout. Choisir de nouveau le même critère inverse l'ordre |
| Renommer | Menu ⋮ → *Renommer* |
| Changer l'emoji | Touchez l'emoji, ou menu ⋮ → *Changer d'emoji*. Choisissez une catégorie ou cherchez un mot : rire, chien, cloche… |
| Découper | Menu ⋮ → *Découper* (voir ci-dessous) |
| Supprimer | Menu ⋮ → *Supprimer*. Impossible si le fichier est utilisé par un widget : retirez-le d'abord de ces widgets |

## 3. Découper un son

1. Menu ⋮ du fichier → **Découper**.
2. Faites glisser les poignées (pastilles en bas de la forme d'onde) : la poignée la plus proche du doigt suit son mouvement.
3. Ajustez finement avec les boutons **−** et **+** sous *Début* et *Fin* (pas de 0,1 s).
4. **Écouter la sélection** pour vérifier.
5. **Disquette** à droite : gardez le nom proposé (« Nom (2) », « Nom (3) »…) ou changez-le, puis **Enregistrer**. L'extrait est ajouté à la bibliothèque ; l'original est conservé.

Si vous quittez sans enregistrer, l'application demande confirmation dès que la sélection a changé.

## 4. Créer un widget

1. Sur l'écran d'accueil, appui long sur un espace vide → **Widgets** → **Click2Play**, puis posez le widget.
2. L'écran de configuration s'ouvre :
   - **Nom** (facultatif) : affiché sous le widget s'il est assez grand ;
   - **Icône** : le symbole ▶, un **emoji** (par catégorie ou par recherche), ou une de vos images, qui remplit alors tout le rond (ses coins sont coupés) ;
   - **Couleur de fond** : une des couleurs proposées, ou la palette pour une couleur personnalisée ; un nouveau widget est bleu-violet, comme le logo. Avec une image, elle n'apparaît que sous ses parties transparentes ;
   - **Sons** : *Ajouter des sons*, puis touchez chaque son autant de fois que vous voulez l'entendre. Réordonnez avec la poignée ≡, retirez avec ✕.
3. **Enregistrer**.

Le widget est toujours rond. Il peut être redimensionné comme les autres (appui long, puis poignées du lanceur) : le rond prend la plus grande taille possible.

## 5. Utiliser un widget

| Geste | Effet |
|---|---|
| Appui à l'arrêt | Reprend là où la lecture s'était arrêtée, ou commence au premier fichier |
| Appui pendant la lecture | Met en pause |
| Double appui (rapide) | Recommence au premier fichier |
| Appui sur un autre widget | Met le premier en pause et lance le second ; chacun garde sa position |

Un **cercle blanc** se dessine autour du widget pendant la lecture ; il est **noir** si la couleur ou l'image du widget est trop claire. Il part du haut, tourne dans le sens des aiguilles d'une montre et mesure l'avancée dans **toute la liste** de fichiers.

| Moment | Cercle |
|---|---|
| Lecture | Avance de façon continue, écran allumé |
| Pause, ou lecture d'un autre widget | Reste figé, puis repart du même point |
| Double appui | Repart de zéro |
| Fin de la liste | Complet pendant une seconde, puis disparaît |
| Bouton *Arrêter*, ou liste de fichiers modifiée pendant une pause | Disparaît |

Un fichier illisible est sauté : le cercle avance d'autant.

Pendant la lecture, la notification affiche le nom du widget et le bouton **Arrêter**. En pause, elle propose **Reprendre** et **Arrêter**. *Arrêter* oublie la position : le prochain appui recommence au début.

La musique d'une autre application (Spotify, YouTube…) se met en pause pendant la lecture et pendant les pauses du widget. Elle reprend à la fin de la liste ou à l'appui sur *Arrêter*.

Si vous débranchez ou déconnectez le casque, le widget se met en pause. Si vous retirez de l'écran d'accueil un widget en lecture ou en pause, il s'arrête et sa notification disparaît.

Pendant un appel, un appui ne lance rien ; un widget en pause garde sa position.

La position de pause est oubliée si Android ferme l'application en arrière-plan. Le cercle figé peut alors rester affiché jusqu'au prochain appui, qui recommence au début.

## 6. Modifier un widget

- Appui long sur le widget → **Reconfigurer** (crayon), sur les lanceurs qui le proposent ;
- ou onglet **Widgets** de l'application → appui sur le widget.

Si vous quittez les réglages sans enregistrer, l'application demande confirmation dès que quelque chose a changé. Si Android ferme l'application pendant que vous êtes ailleurs, vos réglages en cours sont retrouvés au retour. C'est aussi le cas d'un découpage.

Si vous modifiez la liste de fichiers, la lecture recommence au début au prochain appui. Si le widget est en train de jouer, il continue avec l'ancienne liste : un premier appui le met en pause, le suivant lance la nouvelle liste depuis le début.

## 7. Questions fréquentes

**La notification n'apparaît pas.** Autorisez les notifications de Click2Play dans les paramètres d'Android. La lecture fonctionne même sans.

**Le nom ne s'affiche pas sur le widget.** Il apparaît quand le widget est assez grand : agrandissez-le d'une case en hauteur.

**Un widget affiche « Appuyer pour configurer ».** C'est un widget restauré sur un nouveau téléphone : touchez-le pour le configurer de nouveau.

**Que fait l'application de mes données ?** Tout reste sur votre téléphone : l'icône ⓘ en haut à droite des onglets donne la version, les licences et la politique de confidentialité.

**Comment signaler un problème ?** Icône ⓘ en haut à droite des onglets, puis *Signaler un problème* : par e-mail, ou sur GitHub si vous y avez un compte. Décrivez ce qui se passe, relisez, puis envoyez.

**Mes sons sont-ils sauvegardés ?** Seulement par la sauvegarde automatique d'Android, si elle est activée sur votre téléphone. En ligne, elle est limitée à 25 Mo par application : une grande bibliothèque n'y tient pas. Gardez vos fichiers d'origine.
