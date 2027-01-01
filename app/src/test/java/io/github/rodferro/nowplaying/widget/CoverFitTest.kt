package io.github.rodferro.nowplaying.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverFitTest {
    @Test fun `square art fills the slot`() =
        assertEquals(CoverSize(185f, 185f), fitCover(512, 512, 185f))

    @Test fun `slightly off-square art still fills the slot`() {
        assertEquals(CoverSize(185f, 185f), fitCover(600, 500, 185f)) // 1.2
        assertEquals(CoverSize(185f, 185f), fitCover(500, 600, 185f)) // 0.833
    }

    @Test fun `16 by 9 video fits the slot width`() {
        val s = fitCover(1280, 720, 160f)
        assertEquals(160f, s.width, 0.01f)
        assertEquals(90f, s.height, 0.01f)
    }

    @Test fun `tall art fits the slot height`() {
        val s = fitCover(720, 1280, 160f)
        assertEquals(90f, s.width, 0.01f)
        assertEquals(160f, s.height, 0.01f)
    }

    @Test fun `unknown size falls back to the slot`() =
        assertEquals(CoverSize(100f, 100f), fitCover(0, 0, 100f))
}
