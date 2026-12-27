# Règles fonctionnelles

Référence vivante de ce que Click2Play doit faire. Toute évolution de règle met à jour ce fichier dans le même commit que le code. En cas d'écart, ce fichier fait foi et le code est à corriger. Mode d'emploi : [GUIDE.md](GUIDE.md) ; raisons des choix : [ADR](adr/README.md).

Règles validées par le propriétaire le 2026-12-24.

## 1. Bibliothèque (onglet *Sons*)

### Action impossible

- Si une action échoue (renommer, supprimer, changer l'emoji, importer), un message le dit : « Action impossible. Réessayer. » Rien n'est modifié et l'application reste ouverte. De même pour un import depuis les réglages d'un widget.

### Import

- Un ou plusieurs fichiers audio à la fois, choisis dans l'explorateur du téléphone.
- Chaque fichier est **copié** dans l'application : l'original peut être déplacé ou supprimé.
- Un fichier est refusé s'il ne contient pas de son lisible par Android ou si sa durée est inconnue. Les autres sont importés quand même ; un message donne le nombre de fichiers importés et illisibles.
- Nom affiché : celui du fichier, sans son extension.
- Doublon : un fichier de contenu identique est déjà dans la bibliothèque, même sous un autre nom. Les nouveaux fichiers sont importés, puis une seule question porte sur tous les doublons : les importer quand même ou les ignorer. Deux sons différents de même nom ne sont pas des doublons.

### Emoji d'un son

- Chaque son a un emoji, tiré au hasard à l'import parmi les animaux, les plantes, les fêtes et les sports ; un emoji déjà utilisé n'est pas repris tant qu'il en reste.
- Il se change à tout moment, parmi tous les emojis de l'application ([ADR 0016](adr/0016-emojis-et-ambiance-chaleureuse.md)). Deux sons peuvent alors avoir le même.
- Un extrait découpé reprend l'emoji de l'original.
- Les sons importés avant la version 1.5.0 en reçoivent un au premier lancement.
- L'emoji d'un son ne change pas l'icône des widgets.

### Liste

- Le nom d'un son s'affiche en entier, sur plusieurs lignes s'il est long : ici, dans la liste d'un widget et dans la fenêtre *Ajouter des sons*. Seul le titre du découpage tient sur une ligne, terminée par « … ».
- Recherche dans le nom, sans tenir compte des majuscules, des accents ni des espaces au début et à la fin.
- Tri par date d'ajout (par défaut, du plus récent au plus ancien) ou par nom (de A à Z). Choisir de nouveau le même critère inverse l'ordre.
- Recherche et tri ne sont pas conservés à la fermeture de l'application.
- Écoute d'un fichier : une seule à la fois ; elle s'arrête quand on quitte l'écran, découpe ou supprime ce fichier.
- Pendant cette écoute, comme pendant celle d'un extrait à découper, les autres applications et le widget en cours de lecture sont en pause. Après l'écoute, les autres applications reprennent ; le widget reste en pause jusqu'au prochain appui.

### Renommer et supprimer

- Un nom ne peut pas être vide ; les espaces au début et à la fin sont retirés. Deux fichiers peuvent porter le même nom.
- La suppression demande une confirmation et est définitive.
- Elle est refusée si au moins un widget utilise le fichier ; le message cite ces widgets.

## 2. Découpage

- L'extrait est un **nouveau fichier** ; l'original est conservé.
- La sélection couvre tout le fichier au départ. Elle se règle avec deux poignées, ou par pas de 0,1 s.
- Un extrait dure au moins 0,1 s : une poignée ne peut pas dépasser l'autre.
- *Écouter la sélection* va du début à la fin choisis, puis s'arrête.
- Le nom de l'extrait est demandé à l'enregistrement. Proposé : « Nom (2) », ou le premier numéro libre. Découper « Nom (2) » donne « Nom (3) », pas « Nom (2) (2) ». Un nom ne peut pas être vide ; annuler revient au découpage, sélection gardée.
- Le format d'origine est conservé si Android sait l'écrire (AAC, Opus, Vorbis, WAV) ; sinon, dont MP3 et FLAC, l'extrait est en M4A. Sans réencodage, la coupe est précise à 20 ms environ ([ADR 0003](adr/0003-format-du-decoupage.md)).
- Si la forme d'onde ne peut pas s'afficher, un message le dit ; les boutons −/+ restent utilisables.
- Quitter sans enregistrer demande une confirmation si la sélection a changé.
- Si Android ferme l'application en arrière-plan avant l'enregistrement, la sélection est retrouvée au retour ([ADR 0021](adr/0021-saisie-gardee-par-android.md)). Fermer soi-même l'application (écran des applications récentes) l'abandonne.

## 3. Réglages d'un widget

- Au moins un fichier audio est obligatoire ; le reste a une valeur par défaut.

| Réglage | Par défaut | Règles |
|---|---|---|
| Nom | vide | Facultatif. Sans nom, le widget est désigné dans l'application et la notification par son premier fichier |
| Icône | symbole ▶ | Ou un emoji de l'application, ou une image du téléphone, copiée dans l'application |
| Couleur de fond | bleu-violet, comme le logo | 16 couleurs proposées, ou une couleur libre |
| Fichiers audio | aucun | Lus dans l'ordre choisi ; un même fichier peut y être plusieurs fois |

- Des fichiers peuvent être importés depuis cet écran : ils rejoignent la bibliothèque et restent à ajouter à la liste.
- Quitter sans enregistrer demande une confirmation si un réglage a changé.
- Si Android ferme l'application en arrière-plan avant l'enregistrement, les réglages en cours sont retrouvés au retour ([ADR 0021](adr/0021-saisie-gardee-par-android.md)). Fermer soi-même l'application (écran des applications récentes) les abandonne.
- À la pose, quitter sans enregistrer n'ajoute pas le widget.
- L'onglet *Widgets* ne montre que les widgets posés sur l'écran d'accueil, par ordre alphabétique.
- Retirer un widget de l'écran d'accueil efface ses réglages ; ses fichiers restent dans la bibliothèque.

## 4. Apparence d'un widget

- Toujours rond, à la plus grande taille possible dans sa place ([ADR 0012](adr/0012-widget-toujours-rond.md)).
- Une image remplit tout le rond, coins coupés ; la couleur de fond ne se voit que sous ses parties transparentes.
- Un emoji garde ses couleurs, posé au centre de la couleur de fond.
- Le symbole ▶ est **blanc** s'il se voit assez (contraste d'au moins 3) sur la couleur de fond, sinon noir : toujours de la même couleur que le cercle de progression ([ADR 0020](adr/0020-symbole-et-cercle-de-meme-couleur.md)).
- Le nom s'affiche sous le rond, sur une ligne, si le widget mesure au moins 100 dp de haut.
- Un widget sans réglages affiche « Appuyer pour configurer » ; un appui ouvre ses réglages.

## 5. Appuis et lecture

### Appuis ([ADR 0004](adr/0004-regles-d-appui-sur-le-widget.md))

| Situation | Effet |
|---|---|
| Widget à l'arrêt, sans position gardée | Lecture depuis le premier fichier |
| Widget en pause | Reprise à la position gardée |
| Widget en cours de lecture | Pause |
| Deux appuis sur le même widget en 0,4 s au plus | Lecture depuis le premier fichier |
| Un autre widget est en cours de lecture | Il passe en pause et garde sa position ; celui touché démarre ou reprend |

- Un seul widget joue à la fois.
- Le premier appui agit tout de suite : un double appui pendant la lecture coupe donc brièvement le son.
- Un troisième appui rapide compte comme un appui simple.

### Déroulement

- Les fichiers s'enchaînent dans l'ordre, sans attente entre deux, une seule fois : pas de lecture en boucle.
- Un fichier illisible est sauté, sans message. C'est aussi le cas des fichiers MIDI, que le lecteur des widgets ne lit pas ([ADR 0017](adr/0017-lecture-avec-exoplayer.md)).
- Débrancher ou déconnecter le casque met la lecture en pause.

### Position gardée

- Chaque widget garde la sienne : fichier en cours et endroit dans ce fichier.
- Elle est oubliée à la fin de la liste, avec *Arrêter*, par un double appui, si la liste de fichiers a changé, ou si Android ferme l'application.
- Changer seulement le nom, l'icône ou la couleur ne l'efface pas.

### Changements pendant la lecture

- Liste modifiée : la lecture en cours continue avec l'ancienne liste. Le prochain appui met en pause, le suivant commence la nouvelle liste.
- Widget retiré de l'écran d'accueil : sa lecture s'arrête. S'il était en pause, sa notification disparaît et la musique des autres applications peut reprendre.

## 6. Cercle de progression

- Cercle fin (4 % de la largeur du widget), un peu en retrait du bord. Il part du haut, dans le sens des aiguilles d'une montre ([ADR 0013](adr/0013-cercle-de-progression.md)). Ce qui reste à lire est en sombre sous un cercle blanc, en gris sous un cercle noir.
- Couleur choisie automatiquement ([ADR 0019](adr/0019-couleur-du-cercle.md)) : **blanc** s'il se voit assez (contraste d'au moins 3) sur ce qu'il recouvre, couleur de fond ou image ; sinon la plus visible des deux, en général le **noir**. Les 10 % les moins visibles du cercle ne comptent pas.
- Sur une image qui mêle noir et blanc sous le cercle, aucune des deux couleurs ne se voit partout.
- Il mesure l'avancée dans la **durée totale de la liste**, pas dans le fichier en cours. Un fichier sauté compte comme lu.

| Moment | Cercle |
|---|---|
| Lecture | Avance de façon continue (jusqu'à 20 fois par seconde), écran allumé seulement |
| Pause, ou lecture d'un autre widget | Figé |
| Double appui | Repart de zéro |
| Fin de la liste | Complet pendant une seconde, puis disparaît |
| *Arrêter*, ou liste modifiée pendant une pause | Disparaît |
| Application fermée par Android pendant une pause | Peut rester affiché jusqu'au prochain appui |

## 7. Notification

- En lecture : nom du widget et bouton *Arrêter*. En pause : *Reprendre* et *Arrêter*.
- Une seule notification, pour le dernier widget utilisé. La toucher ouvre l'application.
- *Arrêter* oublie la position de ce widget ; celles des autres sont gardées.
- À la fin de la liste, elle disparaît.
- L'autorisation est demandée à l'ouverture de l'application ou des réglages d'un widget (Android 13 et plus). Sans elle, la lecture fonctionne, sans notification.

## 8. Autres applications

- Lancer un widget met en pause la musique ou la vidéo des autres applications.
- Elle **reste** en pause pendant une pause du widget. Elle reprend à la fin de la liste ou avec *Arrêter* ([ADR 0005](adr/0005-focus-audio-garde-en-pause.md)).
- Si l'utilisateur relance une autre application, le widget passe en pause et garde sa position.
- Interruption passagère, comme un appel : le son se coupe, puis reprend seul.
- Si Android refuse de donner le son, par exemple pendant un appel, la lecture ne démarre pas, sans message. Un widget en pause le reste et garde sa position.

## 9. Données et langue

- Les sons, les images et les réglages restent sur le téléphone, sauf la sauvegarde automatique d'Android, si l'utilisateur l'a activée. L'application n'a pas d'export ni d'import.
- Sur un nouveau téléphone, la bibliothèque est restaurée ; les widgets sont à configurer de nouveau.
- Mettre l'application à jour conserve les sons et les widgets.
- Textes en français et en anglais, selon la langue du téléphone. Ton neutre : ni « tu » ni « vous ».
- **À propos**, par l'icône ⓘ en haut à droite des onglets *Sons* et *Widgets* : version, licences et politique de confidentialité ([`PRIVACY.md`](../PRIVACY.md)), ouverte dans le navigateur.
- **Signaler un problème**, dans *À propos* : par e-mail à l'éditeur, ou sur GitHub (compte nécessaire, message public). La version de l'application, le modèle du téléphone et la version d'Android sont déjà remplis ; l'utilisateur relit et envoie lui-même. Sans application pour ouvrir le lien, l'adresse e-mail s'affiche.
- Une fonction qui change les données utilisées, les autorisations ou l'accès à Internet met à jour `PRIVACY.md`, en français et en anglais, avec sa date.

## 10. Logo et couleurs de l'application

- Logo : un bouton de lecture qui émet du son, blanc sur un dégradé bleu-violet, repris dans la notification ([ADR 0014](adr/0014-logo-et-couleurs-accordees.md)). Son contour (rond, carré arrondi…) est choisi par le lanceur du téléphone.
- Interface chaleureuse ([ADR 0016](adr/0016-emojis-et-ambiance-chaleureuse.md), [ADR 0018](adr/0018-fond-teinte.md)) : fond bleu-violet très pâle (brun très foncé en affichage sombre), cartes arrondies, commandes en bleu-violet, action principale en orange. Elle ne suit pas les couleurs du fond d'écran.
- Dans une fenêtre, le bouton d'une action qui efface quelque chose pour de bon est rouge : *Supprimer* un son, *Abandonner* des changements.
- Affichage clair ou sombre, choisi par le bouton en haut à droite des onglets *Sons* et *Widgets* ([ADR 0015](adr/0015-choix-clair-ou-sombre.md)) : *Comme le téléphone* (par défaut), *Clair* ou *Sombre*.
- Le choix s'applique tout de suite à tous les écrans de l'application, réglages d'un widget compris, et il est conservé à la fermeture. Il ne change ni les widgets de l'écran d'accueil ni la notification.
