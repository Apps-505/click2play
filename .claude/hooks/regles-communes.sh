#!/bin/bash
# Charge les règles communes d'Apps-505 (RULES.md du repo standards) dans le contexte de chaque session
# Claude Code. Si elles sont inaccessibles, affiche un avertissement et demande à l'agent de prévenir
# le propriétaire. Copie identique dans chaque repo : voir le README du repo standards.
set -uo pipefail

URL=https://raw.githubusercontent.com/Apps-505/standards/main/RULES.md
COPIE="${TMPDIR:-/tmp}/apps-505-RULES.md"
# Claude Code tronque une sortie de hook trop longue (environ 10 000 caractères) : au-delà de cette
# taille, seul le début est injecté, et l'agent lit le reste dans la copie locale.
TAILLE_MAX=9000

if curl -fsSL --max-time 10 "$URL" -o "$COPIE" 2>/dev/null && [ -s "$COPIE" ]; then
  # Sortie texte d'un hook SessionStart : ajoutée telle quelle au contexte de l'agent.
  echo "Règles communes des projets Apps-505, chargées au démarrage de la session depuis $URL."
  if [ "$(wc -c < "$COPIE")" -le "$TAILLE_MAX" ]; then
    echo
    cat "$COPIE"
  else
    echo "Texte complet : $COPIE. Le lire en entier avant tout travail. Début :"
    echo
    # Introduction et liste « À chaque demande », jusqu'à la section 1.
    sed '/^## 1\./q' "$COPIE" | sed '$d'
  fi
else
  rm -f "$COPIE"
  cat <<'JSON'
{"systemMessage": "⚠️ Règles communes inaccessibles : RULES.md (repo Apps-505/standards) n'a pas pu être chargé.", "hookSpecificOutput": {"hookEventName": "SessionStart", "additionalContext": "⚠️ Les règles communes (RULES.md du repo Apps-505/standards) n'ont pas pu être chargées au démarrage de la session. Commencer la prochaine réponse au propriétaire par « ⚠️ Règles communes inaccessibles : » suivi de la raison connue, et ne pas deviner leur contenu."}}
JSON
fi
exit 0
