#!/bin/bash
# Charge les règles communes d'Apps-505 (repo standards) dans le contexte de chaque session Claude Code :
# le sommaire RULES.md et regles/travail.md, à lire à chaque demande. Les autres fichiers de regles/ sont copiés
# en local : l'agent lit ceux dont il a besoin, et rappel-regles.sh les lui donne au moment utile. Si les règles sont inaccessibles, affiche un avertissement et
# demande à l'agent de prévenir le propriétaire. Référence : dossier copies/ du repo standards ; ne pas modifier la copie d'une appli.
set -uo pipefail

URL=https://raw.githubusercontent.com/Apps-505/standards/main
# Claude Code tronque une sortie de hook trop longue (environ 10 000 caractères) : au-delà de cette
# taille, seul le sommaire est injecté, et l'agent lit le reste dans la copie locale.
TAILLE_MAX=9000
# Un dossier par session : deux sessions simultanées ne se gênent pas. Son nom est connu de rappel-regles.sh.
session=$(grep -oE '"session_id" *: *"[A-Za-z0-9-]+"' | head -n 1 | grep -oE '[A-Za-z0-9-]+"$' | tr -d '"')
DOSSIER="${TMPDIR:-/tmp}/apps-505-regles.${session:-$$}"
# Repartir de zéro : pas d'anciennes copies, et les règles déjà rappelées sont à redonner (contexte créé ou résumé).
rm -rf "$DOSSIER"
mkdir -p "$DOSSIER/regles"

telecharger() { # chemins relatifs, téléchargés en parallèle
  local arguments=() chemin
  for chemin in "$@"; do arguments+=(-o "$DOSSIER/$chemin" "$URL/$chemin"); done
  curl -fsSL --parallel --max-time 8 "${arguments[@]}" 2>/dev/null
}

fichiers=()
if telecharger RULES.md; then
  # Le sommaire cite tous les fichiers de règles : un nouveau fichier n'oblige pas à modifier ce script.
  mapfile -t fichiers < <(grep -oE 'regles/[a-z0-9-]+\.md' "$DOSSIER/RULES.md" | sort -u)
  [ ${#fichiers[@]} -gt 0 ] && telecharger "${fichiers[@]}"
fi

if [ -s "$DOSSIER/RULES.md" ] && [ -s "$DOSSIER/regles/travail.md" ]; then
  # Sortie texte d'un hook SessionStart : ajoutée telle quelle au contexte de l'agent.
  echo "Règles communes des projets Apps-505, chargées au démarrage de la session depuis $URL."
  echo "Copies locales, à lire selon le travail (tableau « Quoi lire ») :"
  for fichier in "${fichiers[@]}"; do
    if [ -s "$DOSSIER/$fichier" ]; then
      echo "- $DOSSIER/$fichier"
    else
      echo "- $fichier : non téléchargé, le lire à $URL/$fichier"
    fi
  done
  command -v jq >/dev/null || echo "Rappel automatique des règles inactif (jq absent) : lire soi-même ces fichiers au moment utile."
  echo
  cat "$DOSSIER/RULES.md"
  echo
  if [ "$(cat "$DOSSIER/RULES.md" "$DOSSIER/regles/travail.md" | wc -c)" -le "$TAILLE_MAX" ]; then
    cat "$DOSSIER/regles/travail.md"
  else
    echo "Lire $DOSSIER/regles/travail.md en entier avant tout travail."
  fi
else
  cat <<'JSON'
{"systemMessage": "⚠️ Règles communes inaccessibles : RULES.md ou regles/travail.md (repo Apps-505/standards) n'a pas pu être chargé.", "hookSpecificOutput": {"hookEventName": "SessionStart", "additionalContext": "⚠️ Les règles communes (RULES.md et regles/ du repo Apps-505/standards) n'ont pas pu être chargées au démarrage de la session. Commencer la prochaine réponse au propriétaire par « ⚠️ Règles communes inaccessibles : » suivi de la raison connue, et ne pas deviner leur contenu."}}
JSON
fi
exit 0
