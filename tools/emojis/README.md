# Emojis

Génère, à partir de [Fluent Emoji](https://github.com/microsoft/fluentui-emoji) (Microsoft, licence MIT), style **Flat** :

- `app/src/main/res-emoji/drawable/emoji_*.xml` : une image vectorielle par emoji des groupes Unicode « Smileys & Emotion », « Activities », « Animals & Nature », « Food & Drink », « Travel & Places » et « Objects » ;
- `app/src/main/java/com/leclaude/click2play/core/emoji/EmojiCatalog.kt` : catalogue (identifiant, catégorie, nom français et anglais, mots-clés de recherche), d'après [emojibase-data](https://github.com/milesj/emojibase) (licence MIT).

L'identifiant d'un emoji (`dog_face`) est enregistré avec les sons et les widgets : **ne jamais renommer ni retirer un emoji**.

```bash
git clone --depth 1 --filter=blob:none --sparse https://github.com/microsoft/fluentui-emoji.git /tmp/fluentui-emoji
git -C /tmp/fluentui-emoji sparse-checkout set --no-cone '/assets/*/metadata.json' '/assets/*/Flat/*' '/assets/*/Default/Flat/*'
cd tools/emojis && npm ci && node generate.mjs /tmp/fluentui-emoji
```

Adapté de l'outil `player-icons` de Papayoo Reloaded.
