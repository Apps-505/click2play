package com.leclaude.click2play.core.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DurationFormatTest {
    @Test
    fun `short format`() {
        assertThat(DurationFormat.short(0)).isEqualTo("0:00")
        assertThat(DurationFormat.short(187_000)).isEqualTo("3:07")
        assertThat(DurationFormat.short(3_723_000)).isEqualTo("1:02:03")
    }

    @Test
    fun `precise format shows tenths`() {
        assertThat(DurationFormat.precise(3_560)).isEqualTo("0:03.5")
        assertThat(DurationFormat.precise(61_000)).isEqualTo("1:01.0")
    }
}

class ColorUtilsTest {
    @Test
    fun `the default widget color is one of the proposed colors`() {
        assertThat(ColorUtils.PALETTE).contains(ColorUtils.DEFAULT_BACKGROUND)
    }

    @Test
    fun `text is white on dark backgrounds and black on light ones`() {
        assertThat(ColorUtils.contentColorFor(0xFF212121.toInt())).isEqualTo(ColorUtils.WHITE)
        assertThat(ColorUtils.contentColorFor(0xFF3949AB.toInt())).isEqualTo(ColorUtils.WHITE)
        assertThat(ColorUtils.contentColorFor(0xFFFFFFFF.toInt())).isEqualTo(ColorUtils.BLACK)
        assertThat(ColorUtils.contentColorFor(0xFFFDD835.toInt())).isEqualTo(ColorUtils.BLACK)
    }

    @Test
    fun `the circle stays white while it is visible enough`() {
        assertThat(ColorUtils.circleColorFor(listOf(RED))).isEqualTo(ColorUtils.WHITE)
        assertThat(ColorUtils.circleColorFor(listOf(0xFFFDD835.toInt()))).isEqualTo(ColorUtils.BLACK)
        assertThat(ColorUtils.circleColorFor(listOf(ColorUtils.WHITE))).isEqualTo(ColorUtils.BLACK)
    }

    @Test
    fun `the circle color depends on where it is the least visible, small details aside`() {
        assertThat(ColorUtils.circleColorFor(List(80) { RED } + List(20) { ColorUtils.WHITE }))
            .isEqualTo(ColorUtils.BLACK)
        assertThat(ColorUtils.circleColorFor(List(95) { RED } + List(5) { ColorUtils.WHITE }))
            .isEqualTo(ColorUtils.WHITE)
    }

    private companion object {
        const val RED = 0xFFE53935.toInt()
    }
}
