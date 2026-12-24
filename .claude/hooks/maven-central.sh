#!/bin/bash
# Session cloud de Claude Code : installe le script Gradle qui contourne les refus de Maven Central (404, 429).
# Sans effet ailleurs, pour ne pas modifier le Gradle d'un ordinateur personnel. Aucune sortie : rien à lire pour l'agent.
# Référence : dossier copies/ du repo standards ; ne pas modifier la copie d'une appli.
set -uo pipefail

[ "${CLAUDE_CODE_REMOTE:-}" = true ] || exit 0
source="$(dirname "${BASH_SOURCE[0]}")/../gradle/maven-central.gradle"
[ -f "$source" ] || exit 0
dossier="${GRADLE_USER_HOME:-$HOME/.gradle}/init.d"
mkdir -p "$dossier" && cp "$source" "$dossier/apps-505-maven-central.gradle"
exit 0
