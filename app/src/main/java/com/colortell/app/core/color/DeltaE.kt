package com.colortell.app.core.color

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

fun deltaE76(lab1: Lab, lab2: Lab): Double {
    val dl = lab1.l - lab2.l; val da = lab1.a - lab2.a; val db = lab1.b - lab2.b
    return sqrt(dl * dl + da * da + db * db)
}

/** CIEDE2000，canonical 实现 (Sharma et al. 2005)，参数 kL=kC=kH=1。 */
fun deltaE2000(lab1: Lab, lab2: Lab): Double {
    val l1 = lab1.l; val a1 = lab1.a; val b1 = lab1.b
    val l2 = lab2.l; val a2 = lab2.a; val b2 = lab2.b

    // Compute mean chroma and apply correction factor G
    val cMean = (sqrt(a1*a1+b1*b1) + sqrt(a2*a2+b2*b2)) / 2.0
    val g = 0.5 * (1 - sqrt(cMean.pow(7) / (cMean.pow(7) + 25.0.pow(7))))
    
    val a1p = (1 + g) * a1
    val a2p = (1 + g) * a2
    val c1p = sqrt(a1p*a1p + b1*b1)
    val c2p = sqrt(a2p*a2p + b2*b2)

    fun huePrime(ap: Double, bp: Double): Double {
        if (ap == 0.0 && bp == 0.0) return 0.0
        val deg = Math.toDegrees(atan2(bp, ap))
        return if (deg < 0) deg + 360 else deg
    }

    val h1p = huePrime(a1p, b1)
    val h2p = huePrime(a2p, b2)

    val dHp = kotlin.math.abs(h2p - h1p)
    val dhP = when {
        c1p * c2p == 0.0 -> 0.0
        dHp <= 180 -> h2p - h1p
        h2p - h1p > 180 -> h2p - h1p - 360
        else -> h2p - h1p + 360
    }
    val dhPnorm = 2 * sqrt(c1p * c2p) * sin(Math.toRadians(dhP) / 2)

    val lBarP = (l1 + l2) / 2
    val cBarP = (c1p + c2p) / 2
    val hBarP = when {
        c1p * c2p == 0.0 -> h1p + h2p
        kotlin.math.abs(h1p - h2p) <= 180 -> (h1p + h2p) / 2
        h1p + h2p < 360 -> (h1p + h2p + 360) / 2
        else -> (h1p + h2p - 360) / 2
    }

    val t = 1 - 0.17 * cos(Math.toRadians(hBarP - 30)) +
        0.24 * cos(Math.toRadians(2 * hBarP)) +
        0.32 * cos(Math.toRadians(3 * hBarP + 6)) -
        0.20 * cos(Math.toRadians(4 * hBarP - 63))

    val sl = 1 + (0.015 * (lBarP - 50).pow(2)) / sqrt(20 + (lBarP - 50).pow(2))
    val sc = 1 + 0.0225 * (c1p + c2p)
    val sh = 1 + 0.0075 * (c1p + c2p) * t
    val dTheta = 30 * exp(-((hBarP - 275) / 25).pow(2))
    val rc = 2 * sqrt(cBarP.pow(7) / (cBarP.pow(7) + 25.0.pow(7)))
    val rt = -sin(Math.toRadians(2 * dTheta)) * rc

    val dl = (l2 - l1) / sl
    val dc = (c2p - c1p) / sc
    val dh = dhPnorm / sh
    return sqrt(dl * dl + dc * dc + dh * dh + rt * dc * dh)
}

/** 中文可感知性解读 */
fun deltaEInterpretation(dE: Double): String {
    require(dE >= 0.0) { "deltaE must be non-negative" }
    return when {
        dE < 0.5 -> "相同"
        dE < 1.0 -> "几乎不可分辨"
        dE < 2.0 -> "仔细观察可分辨"
        dE < 5.0 -> "肉眼可分辨"
        else -> "明显不同"
    }
}
