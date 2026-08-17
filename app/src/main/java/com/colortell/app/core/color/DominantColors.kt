package com.colortell.app.core.color

import kotlin.random.Random

/**
 * K-Means 主色提取。pixels 为 ARGB int 数组（来自 Bitmap.getPixels），
 * 返回按像素数量降序的主色列表，数量 <= maxColors。
 */
fun dominantColors(pixels: IntArray, maxColors: Int, seed: Long = 0L, maxIterations: Int = 12): List<Rgb> {
    if (pixels.isEmpty() || maxColors <= 0) return emptyList()
    val pts = pixels.map {
        Triple(((it shr 16) and 0xFF).toDouble(), ((it shr 8) and 0xFF).toDouble(), (it and 0xFF).toDouble())
    }
    val rng = Random(seed)
    val k = minOf(maxColors, pts.distinct().count())

    val centroids = (0 until k).map { pts[rng.nextInt(pts.size)] }.toMutableList()
    val assignments = IntArray(pts.size)

    repeat(maxIterations) {
        var changed = false
        for (i in pts.indices) {
            var best = 0; var bestDist = Double.MAX_VALUE
            for (c in 0 until k) {
                val d = dist2(pts[i], centroids[c])
                if (d < bestDist) { bestDist = d; best = c }
            }
            if (assignments[i] != best) { assignments[i] = best; changed = true }
        }
        val sums = Array(k) { DoubleArray(4) }
        for (i in pts.indices) {
            val s = sums[assignments[i]]
            s[0] += pts[i].first; s[1] += pts[i].second; s[2] += pts[i].third; s[3] += 1
        }
        for (c in 0 until k) {
            if (sums[c][3] > 0) {
                centroids[c] = Triple(sums[c][0] / sums[c][3], sums[c][1] / sums[c][3], sums[c][2] / sums[c][3])
            }
        }
        if (!changed) return@repeat
    }

    val counts = IntArray(k)
    assignments.forEach { counts[it]++ }
    return centroids.indices
        .filter { counts[it] > 0 }
        .sortedByDescending { counts[it] }
        .map {
            val c = centroids[it]
            Rgb(c.first.toInt().coerceIn(0, 255), c.second.toInt().coerceIn(0, 255), c.third.toInt().coerceIn(0, 255))
        }
}

private fun dist2(a: Triple<Double, Double, Double>, b: Triple<Double, Double, Double>): Double {
    val dr = a.first - b.first; val dg = a.second - b.second; val db = a.third - b.third
    return dr * dr + dg * dg + db * db
}
