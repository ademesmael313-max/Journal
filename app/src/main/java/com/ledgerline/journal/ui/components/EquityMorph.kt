package com.ledgerline.journal.ui.components

/** Unit-space cubic segments matching the chart's horizontal-tangent smoothing. */
internal data class CurvePoint(val x: Double, val y: Double)
internal data class CurveSegment(val p0: CurvePoint, val p1: CurvePoint, val p2: CurvePoint, val p3: CurvePoint)
internal data class MorphPair(val from: List<CurveSegment>, val to: List<CurveSegment>)

internal fun equityCurveSegments(values: List<Double>): List<CurveSegment> {
    if (values.size < 2) return emptyList()
    val min = values.min()
    val max = values.max()
    val span = (max - min).takeIf { it > 0.0001 } ?: 1.0
    val points = values.mapIndexed { i, value -> CurvePoint(i.toDouble() / (values.size - 1), 1.0 - (value - min) / span) }
    return points.zipWithNext { a, b ->
        val mid = (a.x + b.x) / 2.0
        CurveSegment(a, CurvePoint(mid, a.y), CurvePoint(mid, b.y), b)
    }
}

private fun mix(a: CurvePoint, b: CurvePoint, t: Double) = CurvePoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
private fun mix(a: CurveSegment, b: CurveSegment, t: Double) = CurveSegment(mix(a.p0, b.p0, t), mix(a.p1, b.p1, t), mix(a.p2, b.p2, t), mix(a.p3, b.p3, t))

private fun split(c: CurveSegment, t: Double): Pair<CurveSegment, CurveSegment> {
    val a = mix(c.p0, c.p1, t); val b = mix(c.p1, c.p2, t); val d = mix(c.p2, c.p3, t)
    val e = mix(a, b, t); val f = mix(b, d, t); val p = mix(e, f, t)
    return CurveSegment(c.p0, a, e, p) to CurveSegment(p, f, d, c.p3)
}

private fun parameterAtX(c: CurveSegment, x: Double): Double {
    if (x <= c.p0.x) return 0.0
    if (x >= c.p3.x) return 1.0
    var low = 0.0; var high = 1.0
    repeat(50) {
        val mid = (low + high) / 2.0
        if (split(c, mid).first.p3.x < x) low = mid else high = mid
    }
    return (low + high) / 2.0
}

private fun section(c: CurveSegment, start: Double, end: Double): CurveSegment {
    val t0 = parameterAtX(c, start)
    val t1 = parameterAtX(c, end)
    val left = split(c, t1).first
    return if (t1 <= 0.0) left else split(left, (t0 / t1).coerceIn(0.0, 1.0)).second
}

/** Subdivide, rather than refit, so both endpoint shapes remain exact Bézier paths. */
internal fun resampleEquityCurves(from: List<CurveSegment>, to: List<CurveSegment>): MorphPair {
    if (from.isEmpty() || to.isEmpty()) return MorphPair(emptyList(), emptyList())
    val stops = (from.map { it.p0.x } + to.map { it.p0.x } + listOf(1.0)).sorted().fold(mutableListOf<Double>()) { out, x ->
        if (out.isEmpty() || x - out.last() > 1e-9) out.add(x)
        out
    }
    fun subdivide(curve: List<CurveSegment>): List<CurveSegment> {
        var index = 0
        return stops.zipWithNext { start, end ->
            val midpoint = (start + end) / 2.0
            while (index < curve.lastIndex && midpoint > curve[index].p3.x) index++
            section(curve[index], start, end)
        }
    }
    return MorphPair(subdivide(from), subdivide(to))
}

internal fun interpolateEquityCurves(pair: MorphPair, fraction: Float): List<CurveSegment> =
    pair.from.zip(pair.to) { a, b -> mix(a, b, fraction.coerceIn(0f, 1f).toDouble()) }
