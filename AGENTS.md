# Règles de travail des agents (Claude et autres assistants de code)

## Règles communes : à lire en premier

Avant tout travail, lire les règles communes des projets Apps-505 : le sommaire [`RULES.md`](https://github.com/Apps-505/standards/blob/main/RULES.md) ([texte brut](https://raw.githubusercontent.com/Apps-505/standards/main/RULES.md)), puis les fichiers de `regles/` qu'il indique selon le travail.

- Ce fichier ne contient que ce qui est propre au projet.
- Si une règle d'ici contredit une règle commune, le signaler et demander au propriétaire laquelle suivre.
- Dans Claude Code, le hook de démarrage `.claude/hooks/regles-communes.sh` charge `RULES.md` et `regles/travail.md` dans le contexte à chaque session, copie les autres fichiers en local, et avertit s'ils sont inaccessibles. `.claude/hooks/rappel-regles.sh` suspend une fois l'action qui relève de l'un d'eux et en donne le texte : l'appliquer, puis relancer l'action.
- Dans une session cloud, le hook `.claude/hooks/maven-central.sh` fait passer Gradle par un miroir de Maven Central (`regles/ci.md` § 9). S'il n'a pas tourné, le lancer avant de compiler.
- **Si `RULES.md` est inaccessible**, commencer la réponse par un avertissement au propriétaire (« ⚠️ Règles communes inaccessibles : … ») et ne pas deviner son contenu.

## Propre à click2play

- Procédures à suivre quand une demande s'en approche (`regles/travail.md`, § 1) : `.claude/skills/`, copiées du repo standards : ne pas les modifier ici.
- Nouvelles images de référence ou nouveau schéma Room : procédure `captures-reference`.
- Présentation, commandes et conventions de code : [README.md](README.md).
- Architecture : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
- Décisions, dont les règles d'appui sur le widget, le focus audio et le format de découpage : [docs/adr/](docs/adr/README.md).
- Comportement visible par l'utilisateur : [docs/GUIDE.md](docs/GUIDE.md).
- Règles fonctionnelles, qui font foi (règles communes, § 11) : [docs/REGLES.md](docs/REGLES.md).
