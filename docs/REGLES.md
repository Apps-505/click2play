# Règles fonctionnelles

Référence vivante de ce que Click2Play doit faire. Toute évolution de règle met à jour ce fichier dans le même commit que le code. En cas d'écart, ce fichier fait foi et le code est à corriger. Mode d'emploi : [GUIDE.md](GUIDE.md) ; raisons des choix : [ADR](adr/README.md).

> **Brouillon, à valider par le propriétaire.** Il décrit ce que fait le code au 2026-12-24. Les renvois (Q1) à (Q9) mènent aux [points à trancher](#points-à-trancher). Ce cadre et cette section seront retirés avant la fusion.

## 1. Bibliothèque

### Import

- Un ou plusieurs fichiers audio à la fois, choisis dans l'explorateur du téléphone.
- Chaque fichier est **copié** dans l'application : l'original peut être déplacé ou supprimé.
- Un fichier est refusé s'il ne contient pas de son lisible par Android ou si sa durée est inconnue. Les autres sont importés quand même ; un message donne le nombre de fichiers importés et illisibles.
- Nom affiché : celui du fichier, sans son extension.
- Importer deux fois le même fichier crée deux entrées de même nom (Q7).

### Liste

- Recherche dans le nom, sans tenir compte des majuscules, des accents ni des espaces au début et à la fin.
- Tri par date d'import (par défaut, du plus récent au plus ancien) ou par nom (de A à Z). Choisir de nouveau le même critère inverse l'ordre.
- Recherche et tri ne sont pas conservés à la fermeture de l'application.
- Écoute d'un fichier : une seule à la fois ; elle s'arrête quand on quitte l'écran, découpe ou supprime ce fichier. Elle ne met en pause ni les autres applications, ni un widget en cours de lecture (Q1).

### Renommer et supprimer

- Un nom ne peut pas être vide ; les espaces au début et à la fin sont retirés. Deux fichiers peuvent porter le même nom (Q7).
- La suppression demande une confirmation et est définitive.
- Elle est refusée si au moins un widget utilise le fichier ; le message cite ces widgets.

## 2. Découpage

- L'extrait est un **nouveau fichier** ; l'original est conservé.
- La sélection couvre tout le fichier au départ. Elle se règle avec deux poignées, ou par pas de 0,1 s.
- Un extrait dure au moins 0,1 s : une poignée ne peut pas dépasser l'autre.
- *Écouter la sélection* va du début à la fin choisis, puis s'arrête.
- Nom de l'extrait : « Nom (2) », ou le premier numéro libre. Découper « Nom (2) » donne « Nom (3) », pas « Nom (2) (2) ».
- Le format d'origine est conservé si Android sait l'écrire (AAC, Opus, Vorbis, WAV) ; sinon, dont MP3 et FLAC, l'extrait est en M4A. Sans réencodage, la coupe est précise à 20 ms environ ([ADR 0003](adr/0003-format-du-decoupage.md)).
- Si la forme d'onde ne peut pas s'afficher, un message le dit ; les boutons −/+ restent utilisables.
- Quitter sans enregistrer abandonne la sélection, sans confirmation (Q8).

## 3. Réglages d'un widget

- Au moins un fichier audio est obligatoire ; le reste a une valeur par défaut.

| Réglage | Par défaut | Règles |
|---|---|---|
| Nom | vide | Facultatif. Sans nom, le widget est désigné dans l'application et la notification par son premier fichier |
| Icône | symbole ▶ | Ou une image du téléphone, copiée dans l'application |
| Couleur de fond | bleu | 16 couleurs proposées, ou une couleur libre |
| Fichiers audio | aucun | Lus dans l'ordre choisi ; un même fichier peut y être plusieurs fois |

- Des fichiers peuvent être importés depuis cet écran : ils rejoignent la bibliothèque et restent à ajouter à la liste.
- Quitter sans enregistrer abandonne les changements, sans confirmation (Q8). À la pose, le widget n'est alors pas ajouté.
- L'onglet *Widgets* ne montre que les widgets posés sur l'écran d'accueil, par ordre alphabétique.
- Retirer un widget de l'écran d'accueil efface ses réglages ; ses fichiers restent dans la bibliothèque.

## 4. Apparence d'un widget

- Toujours rond, à la plus grande taille possible dans sa place ([ADR 0012](adr/0012-widget-toujours-rond.md)).
- Une image remplit tout le rond, coins coupés ; la couleur de fond ne se voit que sous ses parties transparentes.
- Le symbole ▶ est noir ou blanc, selon ce qui se lit le mieux sur la couleur de fond.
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

- Les fichiers s'enchaînent dans l'ordre, une seule fois : pas de lecture en boucle.
- Un fichier illisible est sauté, sans message (Q6).
- Débrancher ou déconnecter le casque n'arrête pas la lecture (Q2).

### Position gardée

- Chaque widget garde la sienne : fichier en cours et endroit dans ce fichier.
- Elle est oubliée à la fin de la liste, avec *Arrêter*, par un double appui, si la liste de fichiers a changé, ou si Android ferme l'application.
- Changer seulement le nom, l'icône ou la couleur ne l'efface pas.

### Changements pendant la lecture

- Liste modifiée : la lecture en cours continue avec l'ancienne liste. Le prochain appui met en pause, le suivant commence la nouvelle liste (Q4).
- Widget retiré de l'écran d'accueil : la lecture continue jusqu'à la fin de la liste ou à *Arrêter* (Q5).

## 6. Cercle de progression

- Cercle blanc autour du widget, qui part du haut, dans le sens des aiguilles d'une montre ([ADR 0013](adr/0013-cercle-de-progression.md)).
- Il mesure l'avancée dans la **durée totale de la liste**, pas dans le fichier en cours. Un fichier sauté compte comme lu.

| Moment | Cercle |
|---|---|
| Lecture | Avance, écran allumé seulement |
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
- Si Android refuse de donner le son, par exemple pendant un appel, la lecture ne démarre pas, sans message, et la position gardée est perdue (Q3).

## 9. Données et langue

- Les sons, les images et les réglages restent sur le téléphone, sauf la sauvegarde automatique d'Android, si l'utilisateur l'a activée (Q9).
- Sur un nouveau téléphone, la bibliothèque est restaurée ; les widgets sont à configurer de nouveau.
- Mettre l'application à jour conserve les sons et les widgets.
- Textes en français et en anglais, selon la langue du téléphone.

## Points à trancher

« Aujourd'hui » décrit le code. Si une réponse change le comportement, le code sera modifié dans une PR à part.

1. **Q1 – Écouter un son dans l'application** alors qu'une musique ou un widget joue. Aujourd'hui : les deux sons se mélangent. A (recommandé) : mettre l'autre en pause pendant l'écoute. B : ne rien changer.
2. **Q2 – Casque débranché pendant la lecture.** Aujourd'hui : rien n'est prévu, le son peut continuer sur le haut-parleur. A (recommandé) : mettre en pause. B : ne rien changer.
3. **Q3 – Appui sur un widget en pause pendant un appel.** Aujourd'hui : rien ne se lance et la position est perdue. A (recommandé) : garder la position. B : ne rien changer.
4. **Q4 – Liste modifiée pendant la lecture.** A (recommandé) : garder le fonctionnement actuel et corriger le guide, qui annonce que le prochain appui recommence au début. B : arrêter la lecture dès l'enregistrement ; le prochain appui recommence au début.
5. **Q5 – Widget retiré pendant sa lecture.** Aujourd'hui : le son continue. A (recommandé) : arrêter la lecture. B : ne rien changer.
6. **Q6 – Fichier illisible pendant la lecture.** A (recommandé) : le sauter sans message, comme aujourd'hui ; le cas est rare, l'import vérifie déjà les fichiers. B : le signaler.
7. **Q7 – Doublons dans la bibliothèque** (même fichier ou même nom). A (recommandé) : les permettre, comme aujourd'hui. B : prévenir à l'import. C : numéroter le nom, « Nom (2) ».
8. **Q8 – Quitter les réglages ou le découpage sans enregistrer.** Aujourd'hui : tout est abandonné sans prévenir. A (recommandé) : demander confirmation si quelque chose a changé. B : ne rien changer.
9. **Q9 – Sauvegarde.** Aujourd'hui : seulement celle d'Android, dont la version en ligne est limitée à 25 Mo par application ; une grande bibliothèque n'y tient pas. A (recommandé) : garder ce fonctionnement et l'écrire dans le guide. B : prévoir un export et un import, comme dans papayo-reloaded.
