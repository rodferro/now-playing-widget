package io.github.rodferro.nowplaying.media

/** Part of an image that holds visible pixels: [left], [top] inclusive, [right], [bottom] exclusive. */
internal data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

/**
 * The smallest box holding every pixel that isn't fully transparent, or null if the whole image
 * is transparent. Some apps (YouTube) send a 16:9 frame inside 4:3 art with clear bars; trimming
 * those bars loses nothing visible. Opaque bars, black ones included, are kept.
 */
internal fun visibleBounds(argb: IntArray, width: Int, height: Int): Bounds? {
    fun visible(x: Int, y: Int) = argb[y * width + x] ushr 24 != 0
    fun rowVisible(y: Int) = (0 until width).any { visible(it, y) }
    val top = (0 until height).firstOrNull(::rowVisible) ?: return null
    val bottom = (height - 1 downTo top).first(::rowVisible) + 1
    fun colVisible(x: Int) = (top until bottom).any { visible(x, it) }
    val left = (0 until width).first(::colVisible)
    val right = (width - 1 downTo left).first(::colVisible) + 1
    return Bounds(left, top, right, bottom)
}
