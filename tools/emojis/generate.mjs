// Génère les emojis et leur catalogue (voir README.md).
import { existsSync, mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import svg2vectordrawable from 'svg2vectordrawable'

const fluent = process.argv[2]
if (!fluent) throw new Error('Usage : node generate.mjs <clone de fluentui-emoji>')
const root = new URL('../../', import.meta.url).pathname
const drawables = join(root, 'app/src/main/res-emoji/drawable')
const catalogFile = join(root, 'app/src/main/java/com/leclaude/click2play/core/emoji/EmojiCatalog.kt')

/** Groupe Unicode → catégorie de l'application. Les autres groupes (corps, symboles, drapeaux) sont écartés. */
const CATEGORIES = {
    'Smileys & Emotion': 'FACES',
    Activities: 'ACTIVITIES',
    'Animals & Nature': 'NATURE',
    'Food & Drink': 'FOOD',
    'Travel & Places': 'TRAVEL',
    Objects: 'OBJECTS',
}

const emojibase = (lang) => JSON.parse(readFileSync(new URL(`node_modules/emojibase-data/${lang}/data.json`, import.meta.url)))
const key = (code) => code.toUpperCase().split(/[\s-]+/).filter((part) => part !== 'FE0F').join('-')
const index = (data) => new Map(data.map((entry) => [key(entry.hexcode), entry]))
const fr = index(emojibase('fr'))
const en = index(emojibase('en'))
const slug = (name) => name.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '')
const quote = (text) => JSON.stringify(text).replace(/\$/g, '\\$')

const assets = join(fluent, 'assets')
const emojis = []
for (const folder of readdirSync(assets)) {
    const metadata = JSON.parse(readFileSync(join(assets, folder, 'metadata.json')))
    const category = CATEGORIES[metadata.group]
    if (!category) continue
    // Emojis à couleurs de peau : la version neutre est dans « Default ».
    const flat = [join(assets, folder, 'Flat'), join(assets, folder, 'Default', 'Flat')].find(existsSync)
    const entryFr = fr.get(key(metadata.unicode))
    const entryEn = en.get(key(metadata.unicode))
    if (!flat || !entryFr || !entryEn) throw new Error(`Emoji incomplet : ${folder} (${metadata.unicode})`)
    emojis.push({
        id: slug(folder),
        svg: join(flat, readdirSync(flat).find((file) => file.endsWith('.svg'))),
        category,
        order: entryEn.order,
        nameFr: entryFr.label,
        nameEn: entryEn.label,
        keywords: [...new Set([...(entryFr.tags ?? []), ...(entryEn.tags ?? [])])].join(' '),
    })
}
emojis.sort((a, b) => a.order - b.order)
if (new Set(emojis.map((emoji) => emoji.id)).size !== emojis.length) throw new Error('Identifiants en double')

rmSync(drawables, { recursive: true, force: true })
mkdirSync(drawables, { recursive: true })
for (const emoji of emojis) {
    const xml = await svg2vectordrawable(readFileSync(emoji.svg, 'utf8'), { floatPrecision: 2, xmlTag: true })
    writeFileSync(join(drawables, `emoji_${emoji.id}.xml`), xml.trimEnd() + '\n')
}

// Une liste par catégorie : une seule méthode dépasserait la taille permise par Android.
const lists = Object.values(CATEGORIES).map((category) => {
    const lines = emojis
        .filter((emoji) => emoji.category === category)
        .map((emoji) => `    Emoji(${quote(emoji.id)}, EmojiCategory.${category}, ${quote(emoji.nameFr)}, ${quote(emoji.nameEn)}, ` +
            `${quote(emoji.keywords)}, R.drawable.emoji_${emoji.id}),`)
    return `private fun ${category.toLowerCase()}() = listOf(\n${lines.join('\n')}\n)\n`
})
mkdirSync(join(catalogFile, '..'), { recursive: true })
writeFileSync(catalogFile, `// Fichier généré par tools/emojis/generate.mjs : ne pas modifier à la main.
// Images : Fluent Emoji (Microsoft, MIT), style Flat. Noms et mots-clés : emojibase-data (MIT).
@file:Suppress("MaxLineLength", "LongMethod", "StringLiteralDuplication", "ktlint")

package com.leclaude.click2play.core.emoji

import com.leclaude.click2play.R

/** Tous les emojis (${emojis.length}), par catégorie puis dans l'ordre Unicode. */
internal val emojiCatalog: List<Emoji> by lazy {
    ${Object.values(CATEGORIES).map((category) => `${category.toLowerCase()}()`).join(' + ')}
}

${lists.join('\n')}`)
for (const category of Object.values(CATEGORIES)) {
    console.log(category, emojis.filter((emoji) => emoji.category === category).length)
}
