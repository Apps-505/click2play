package com.leclaude.click2play.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.core.emoji.Emojis

private const val EMOJI_RATIO = 0.65f
private const val CORNER_PERCENT = 33

/** Fonds clairs, les mêmes en affichage sombre : les emojis y restent lisibles. */
private val TILE_COLORS = listOf(
    Color(0xFFFFE08A),
    Color(0xFFFFC9BD),
    Color(0xFFE4D0F7),
    Color(0xFFCDE4FB),
    Color(0xFFCFEBCB),
    Color(0xFFF9D0E2),
)

/**
 * Emoji d'un son sur un carré arrondi, dont la couleur dépend de l'emoji.
 *
 * @param emojiId emoji du son, ou `null` s'il n'en a pas encore.
 * @param modifier appliqué après l'arrondi : un appui reste dans la forme.
 */
@Composable
fun EmojiTile(emojiId: String?, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val emoji = Emojis.ofSound(emojiId)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(CORNER_PERCENT))
            .background(TILE_COLORS[Math.floorMod(emoji.id.hashCode(), TILE_COLORS.size)])
            .then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(emoji.drawable), contentDescription = null, modifier = Modifier.size(size * EMOJI_RATIO))
    }
}
