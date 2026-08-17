package com.colortell.app.core.color

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * K-Means 主色提取。pixels 为 ARGB int 数组（来自 Bitmap.getPixels），
 * 返回按像素数量降序的主色列表，数量 <= maxColors。
 *
 * 设计要点：
 * - 先构建"去重颜色 → 频次"映射，仅对去重颜色集合运行 K-Means，降低复杂度（避免大量装箱）
 * - 全透明像素（alpha == 0）不参与聚类，RGB 通常无意义
 * - 初始质心从去重颜色中无放回采样，避免重复质心吞掉少数色
 * - 确定性：同 seed + 同输入必然得到相同结果
 */
fun dominantColors(pixels: IntArray, maxColors: Int, seed: Long = 0L, maxIterations: Int = 12): List<Rgb> {
    if (pixels.isEmpty() || maxColors <= 0) return emptyList()

    // 去重颜色（RGB 24-bit）→ 频次，排除全透明像素
    val freq = HashMap<Int, Int>()
    for (px in pixels) {
        if ((px ushr 24) == 0) continue
        val rgb = px and 0x00FFFFFF
        freq[rgb] = (freq[rgb] ?: 0) + 1
    }
    if (freq.isEmpty()) return emptyList()

    val colors = freq.keys.toList()
    val n = colors.size
    val weights = IntArray(n) { freq[colors[it]]!! }
    val k = minOf(maxColors, n)

    // 无放回初始化：shuffle 后取前 k 个作为质心
    val initIdx = colors.indices.shuffled(Random(seed))
    val centroids = DoubleArray(k * 3)
    for (c in 0 until k) {
        val rgb = colors[initIdx[c]]
        centroids[c * 3] = ((rgb shr 16) and 0xFF).toDouble()
        centroids[c * 3 + 1] = ((rgb shr 8) and 0xFF).toDouble()
        centroids[c * 3 + 2] = (rgb and 0xFF).toDouble()
    }

    val assignments = IntArray(n)
    for (iter in 0 until maxIterations) {
        var changed = false
        // 分配阶段
        for (i in 0 until n) {
            val rgb = colors[i]
            val r = (rgb shr 16) and 0xFF
            val g = (rgb shr 8) and 0xFF
            val b = rgb and 0xFF
            var best = 0
            var bestDist = Double.MAX_VALUE
            for (cidx in 0 until k) {
                val dr = r - centroids[cidx * 3]
                val dg = g - centroids[cidx * 3 + 1]
                val db = b - centroids[cidx * 3 + 2]
                val d = dr * dr + dg * dg + db * db
                if (d < bestDist) { bestDist = d; best = cidx }
            }
            if (assignments[i] != best) { assignments[i] = best; changed = true }
        }
        // 加权均值更新
        val sums = Array(k) { DoubleArray(4) }
        for (i in 0 until n) {
            val rgb = colors[i]
            val w = weights[i].toDouble()
            val s = sums[assignments[i]]
            s[0] += ((rgb shr 16) and 0xFF) * w
            s[1] += ((rgb shr 8) and 0xFF) * w
            s[2] += (rgb and 0xFF) * w
            s[3] += w
        }
        for (cidx in 0 until k) {
            if (sums[cidx][3] > 0.0) {
                centroids[cidx * 3] = (sums[cidx][0] / sums[cidx][3]).roundToInt().toDouble()
                centroids[cidx * 3 + 1] = (sums[cidx][1] / sums[cidx][3]).roundToInt().toDouble()
                centroids[cidx * 3 + 2] = (sums[cidx][2] / sums[cidx][3]).roundToInt().toDouble()
            }
        }
        if (!changed) break
    }

    // 按簇权重总和降序输出
    val clusterWeights = DoubleArray(k)
    for (i in 0 until n) clusterWeights[assignments[i]] += weights[i].toDouble()
    return (0 until k)
        .filter { clusterWeights[it] > 0.0 }
        .sortedByDescending { clusterWeights[it] }
        .map { c ->
            Rgb(
                centroids[c * 3].toInt().coerceIn(0, 255),
                centroids[c * 3 + 1].toInt().coerceIn(0, 255),
                centroids[c * 3 + 2].toInt().coerceIn(0, 255)
            )
        }
}
