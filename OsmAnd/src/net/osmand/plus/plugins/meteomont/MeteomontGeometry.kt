package net.osmand.plus.plugins.meteomont

import android.graphics.Path

/** Closed paths, shell first. An outside or overlapping hole only removes its own intersection. */
internal fun componentPath(rings: List<Path>): Path {
    require(rings.isNotEmpty()) { "A component needs at least a shell ring" }
    val result = Path(rings.first())
    if (rings.size == 2) {
        check(result.op(rings[1], Path.Op.DIFFERENCE)) { "Hole path subtraction failed" }
    } else if (rings.size > 2) {
        check(result.op(unionHoles(rings, 1, rings.size), Path.Op.DIFFERENCE)) { "Hole path subtraction failed" }
    }
    return result
}

// Balanced union tree: subtracting holes one by one re-nodes an ever-growing path (7.98 s prep);
// unioning halves first keeps each op against a small path, then one final difference.
private fun unionHoles(rings: List<Path>, from: Int, to: Int): Path {
    if (to - from == 1) return Path(rings[from])
    val mid = (from + to) / 2
    val left = unionHoles(rings, from, mid)
    return left.apply { check(op(unionHoles(rings, mid, to), Path.Op.UNION)) { "Hole union failed" } }
}
