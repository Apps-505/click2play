---
name: captures-reference
description: Met à jour les captures de référence des tests d'écran (Roborazzi) et les fichiers générés (schéma Room, verrou npm), vérifie chaque image et débloque la PR. À utiliser pour « mets à jour les captures », « les tests d'écran échouent », une PR bloquée après le commit du robot, et après toute modification volontaire de l'affichage.
---

# Mettre à jour les captures de référence

**Annoncer la procédure** : la première ligne de la réponse au propriétaire est « Procédure suivie : `captures-reference` », même si la réponse ne contient que des questions.

Règles : `regles/tests.md` du repo standards (§ 6). Les références ne s'enregistrent que par le workflow « Captures de référence », jamais depuis une autre machine : le rendu peut différer.

## 1. Vérifier que le changement est voulu

- L'affichage doit changer à cause de la demande. Écart inattendu dans un test d'écran : c'est peut-être un bug, le corriger au lieu d'enregistrer.
- Écran nouveau : son test de capture existe.
- La branche est poussée et sa PR ouverte (le workflow la commente).

## 2. Lancer le workflow

`screenshots.yml` (« Captures de référence »), `workflow_dispatch`, sur la **branche de la PR** ; il refuse `main`. Attendre la fin. Rouge : lire le journal et corriger.

## 3. Vérifier chaque image

- Récupérer le commit du robot (`git pull`).
- **Ouvrir une par une** toutes les images modifiées, avant et après : texte coupé, chevauchement, contraste, thème clair et sombre, français et anglais.
- Image modifiée sans rapport avec la demande : chercher la cause avant de continuer.
- Défaut trouvé : corriger, puis reprendre à l'étape 2.

## 4. Débloquer la PR

Pousser un commit d'agent, vide s'il n'y a rien à corriger : `git commit --allow-empty -m "test: valide les captures de référence"`. Sans lui, les checks du commit du robot restent en attente d'approbation et la PR ne fusionne pas, même après une relance verte.

Aucun commit du robot (« Fichiers déjà à jour ») : rien à débloquer.

## 5. Terminer

CI verte et PR fusionnée. Dans le compte rendu : nombre d'images modifiées, ce qui change à l'écran, lien vers le commentaire avant/après.
