#!/bin/bash
# Fournit à l'agent le fichier de règles qui correspond à son action, la première fois qu'elle se présente dans la
# session : l'action est suspendue, le fichier est donné, puis l'agent relance son appel. Plusieurs fichiers trop longs
# pour un seul message sont donnés l'un après l'autre, à chaque relance.
# Utilise les copies locales de regles-communes.sh, qui remet aussi les rappels à zéro (démarrage, contexte résumé).
# En cas de doute ou de panne, laisse passer. Référence : dossier copies/ du repo standards ; ne pas modifier la copie d'une appli.
set -uo pipefail

# Claude Code tronque une sortie de hook au-delà de 10 000 caractères : un fichier plus long n'est cité que par son chemin.
TAILLE_MAX=9000
command -v jq >/dev/null || exit 0
entree=$(cat)
lire() { jq -r "$1 // empty" <<<"$entree" 2>/dev/null; }

session=$(lire .session_id | tr -cd 'A-Za-z0-9-')
DOSSIER="${TMPDIR:-/tmp}/apps-505-regles.$session"
[ -n "$session" ] && [ -d "$DOSSIER" ] || exit 0

regles=()
selon_chemin() { # fichiers de règles pour un chemin modifié
  case "/$1" in
    */.github/* | */.claude/* | */libs.versions.toml | */.editorconfig | */detekt.yml) regles+=(ci) ;;
    */gradle.properties) regles+=(code pieges-code publication) ;;
    *.kt | *.kts | */res/* | */schemas/*) regles+=(code pieges-code tests) ;;
    */web/smoke/* | */test/resources/* | */test/snapshots/* | */test/screenshots/*) regles+=(tests) ;;
  esac
  # Ce qui se voit : écrans, widgets, textes, images. Ni tests, ni ViewModels, ni modules Koin.
  case "/$1" in
    */test/* | */androidTest/* | *Test.kt | *ViewModel.kt | */di/*) ;;
    */feature/*.kt | */ui/*.kt | */widget/*.kt | */res/* | */composeResources/*) regles+=(design pages) ;;
  esac
  # Applis de jeux : variantes, règles, réglages d'une partie, liste des jeux, succès.
  case "/$1" in
    *Variant*.kt | */domain/*/rules/*.kt | *GameSettings.kt | */GameType.kt | */achievements/*.kt) regles+=(variantes) ;;
  esac
  case "/$1" in */release*.yml | *.jks | *.keystore) regles+=(publication) ;; esac
}

outil=$(lire .tool_name)
case "$outil" in
  Edit | Write | NotebookEdit) selon_chemin "$(lire '.tool_input.file_path // .tool_input.notebook_path')" ;;
  Bash)
    commande=$(lire .tool_input.command)
    contient() { grep -qE -- "$1" <<<"$commande"; }
    if contient 'git [^;&|]*(checkout +-[a-zA-Z]*[bB]|switch +-[a-zA-Z]*[cC]|push)' || contient 'gh pr (create|merge|edit|ready)' ||
      { contient 'gh api [^;&|]*/pulls' && contient '(-X|--method|-f|-F|--field|--raw-field|--input)[ =]'; }; then
      regles+=(git-pr)
    fi
    contient '(gh release (create|edit)|git tag +[^ ;&|]|keytool|apksigner)' && regles+=(publication)
    # Fichiers modifiés depuis le terminal : écriture probable, et chemin concerné cité dans la commande.
    sans_rejet=$(sed -E 's/[0-9&]*>+ *(&[0-9-]|\/dev\/null)//g' <<<"$commande")
    if grep -qE '(sed +(-[a-zA-Z]+ +)*-[a-zA-Z]*i|perl +-[a-z]*i|>|\btee\b|\bpython3?\b|git (mv|rm|apply)|\b(cp|mv|rm|patch) )' <<<"$sans_rejet"; then
      while IFS= read -r chemin; do selon_chemin "$chemin"; done \
        < <(grep -oE '[A-Za-z0-9_./*-]+' <<<"$sans_rejet" | sort -u)
    fi
    ;;
  mcp__*__create_or_update_file | mcp__*__push_files)
    regles+=(git-pr)
    while IFS= read -r chemin; do selon_chemin "$chemin"; done \
      < <(jq -r '.tool_input | (.path // empty), (.files[]?.path // empty)' <<<"$entree" 2>/dev/null)
    ;;
  mcp__*) regles+=(git-pr) ;; # branche ou PR : outils choisis dans settings.json
esac
[ ${#regles[@]} -gt 0 ] || exit 0

# Un sous-agent a son propre contexte : ses rappels sont comptés à part.
agent=$(lire .agent_id | tr -cd 'A-Za-z0-9-')
rappels="$DOSSIER/rappels/${agent:-principal}"
mkdir -p "$rappels" || exit 0
nouveaux=()
taille=0
suite=''
for regle in $(printf '%s\n' "${regles[@]}" | sort -u); do
  fichier="$DOSSIER/regles/$regle.md"
  [ -s "$fichier" ] && [ ! -d "$rappels/$regle" ] || continue
  octets=$(wc -c <"$fichier")
  # Ne tient pas dans ce message : non marqué comme rappelé, il sera donné à la relance.
  if [ ${#nouveaux[@]} -gt 0 ] && [ $((taille + octets)) -gt "$TAILLE_MAX" ]; then
    suite=1
    continue
  fi
  # mkdir échoue si le rappel a déjà été fait, même par un appel simultané.
  mkdir "$rappels/$regle" 2>/dev/null || continue
  nouveaux+=("$fichier")
  taille=$((taille + octets))
done
[ ${#nouveaux[@]} -gt 0 ] || exit 0

message="Rappel automatique, pas un refus du propriétaire : cette action est suspendue le temps de lire les règles communes qui la concernent. Vérifier que l'action les respecte, la corriger au besoin, puis la relancer sans rien demander au propriétaire."
[ -n "$suite" ] && message+=" D'autres règles suivront à la relance : c'est normal, les lire puis relancer encore."
# Liste des endroits à modifier, propre à l'appli.
if [ -f "${CLAUDE_PROJECT_DIR:-.}/docs/AJOUTER.md" ] && [[ " ${nouveaux[*]} " == *"/variantes.md "* ]]; then
  message+=" Jeu, variante, succès ou donnée enregistrée à ajouter ou à modifier : lire aussi docs/AJOUTER.md dans ce repo et dérouler sa liste, avant de coder puis avant d'envoyer."
fi
if [ "$taille" -le "$TAILLE_MAX" ]; then
  message+=$'\n\n'$(cat "${nouveaux[@]}")
else
  message+=$'\n\nLire en entier :\n'$(printf -- '- %s\n' "${nouveaux[@]}")
fi
jq -n --arg message "$message" \
  '{hookSpecificOutput: {hookEventName: "PreToolUse", permissionDecision: "deny", permissionDecisionReason: $message}}'
