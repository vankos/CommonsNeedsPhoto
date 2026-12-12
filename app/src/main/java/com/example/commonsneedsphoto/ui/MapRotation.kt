package com.example.commonsneedsphoto.ui

/**
 * osmdroid stores the map orientation as degrees and happily accepts negative
 * values. Keeping a single [0, 360) range makes "north" always exactly 0, so the
 * compass button can use a plain zero check.
 */
internal fun normalizeOrientation(degrees: Float): Float =
    ((degrees % 360f) + 360f) % 360f

/**
 * Smallest signed turn from [from] to [to], in (-180, 180]. The rotation
 * gesture needs this so a twist across the 0/360 edge does not spin the map a
 * full turn, and the north-up animation uses it to take the short way back.
 */
internal fun shortestAngleDelta(from: Float, to: Float): Float {
    var delta = (to - from) % 360f
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return delta
}
