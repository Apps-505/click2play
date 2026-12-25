# 0016. Emojis fournis et ambiance chaleureuse

- Statut : Acceptée
- Date : 2026-12-25

## Contexte

Le propriétaire trouvait l'application froide et peu accueillante : listes grises, textes techniques, aucun repère visuel par son. Il souhaitait des emojis du même style que Papayoo Reloaded pour les widgets.

## Décision

- Emojis **Fluent Emoji** (Microsoft, licence MIT), style Flat, comme Papayoo Reloaded, avec en plus les visages, les fêtes et sports, la nourriture et les voyages. Ils sont convertis en images vectorielles Android par `tools/emojis` et fournis dans l'application : même dessin sur tous les téléphones, sans Internet.
- Chaque son porte un emoji, tiré au hasard à l'import puis modifiable. Le tirage se limite à la nature, aux fêtes et aux sports, pour ne pas proposer un cercueil ou une seringue.
- Un extrait découpé garde l'emoji de son original.
- Ambiance choisie par le propriétaire parmi des maquettes : fond crème, cartes arrondies, bleu-violet du logo pour les commandes (ADR 0014), orange pour l'action principale, titres en Space Grotesk.
- Triangle de lecture légèrement arrondi, le même partout.
- Textes neutres, sans « tu » ni « vous ».

## Conséquences

- Les images et la police alourdissent un peu l'application.
- Les identifiants d'emojis sont enregistrés en base : ils ne doivent jamais être renommés ni retirés.
- La base passe en version 3.
- L'orange de la maquette (`#F4511E`) est foncé en `#C4420E` pour qu'un texte blanc y reste lisible.
- Écarté : les emojis du clavier d'Android, dont le dessin change d'un téléphone à l'autre.
