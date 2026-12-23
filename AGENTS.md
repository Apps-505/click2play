# Règles de travail des agents (Claude et autres assistants de code)

## Règles communes : à lire en premier

Avant tout travail, lire en entier les règles communes des projets Apps-505 : [`RULES.md`](https://github.com/Apps-505/standards/blob/main/RULES.md) ([texte brut](https://raw.githubusercontent.com/Apps-505/standards/main/RULES.md)).

- Ce fichier ne contient que ce qui est propre au projet.
- Si une règle d'ici contredit une règle commune, le signaler et demander au propriétaire laquelle suivre.
- Dans Claude Code, le hook de démarrage `.claude/hooks/regles-communes.sh` charge `RULES.md` dans le contexte à chaque session, et avertit s'il est inaccessible.
- **Si `RULES.md` est inaccessible**, commencer la réponse par un avertissement au propriétaire (« ⚠️ Règles communes inaccessibles : … ») et ne pas deviner son contenu.

## Propre à click2play

- Nouvelles images de référence ou nouveau schéma Room : workflow « Captures de référence » (onglet Actions) sur la branche de la PR, puis **vérifier chaque image modifiée** (commentaire avant/après dans la PR) et pousser un commit (`git commit --allow-empty` au besoin) : il lance la CI et débloque la PR.
- Présentation, commandes et conventions de code : [README.md](README.md).
- Architecture : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
- Décisions, dont les règles d'appui sur le widget, le focus audio et le format de découpage : [docs/adr/](docs/adr/README.md).
- Comportement visible par l'utilisateur : [docs/GUIDE.md](docs/GUIDE.md).
