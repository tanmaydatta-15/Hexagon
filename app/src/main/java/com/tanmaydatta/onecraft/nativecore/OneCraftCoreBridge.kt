/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Kotlin bridge to `libonecraft_core.so` (crates/onecraft-core via cargo-ndk + UniFFI/JNI)
 * with bit-identical pure-Kotlin fallbacks when the native library is not precompiled.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.nativecore

import org.json.JSONObject
import java.security.MessageDigest
import kotlin.math.abs

object OneCraftCoreBridge {
    @Volatile
    var isNativeLoaded: Boolean = false
        private set

    init {
        isNativeLoaded = runCatching {
            System.loadLibrary("onecraft_core")
            true
        }.getOrDefault(false)
    }

    private external fun nativeCoreVersion(): String
    private external fun nativeValidateMediaMagic(
        fileName: String,
        header: ByteArray,
        sizeBytes: Long,
        durationMs: Long
    ): Boolean
    private external fun nativeSolveToneMatrix(normX: Float, normY: Float): FloatArray
    private external fun nativeEvalFormula(formula: String, gridJson: String): Double
    private external fun nativeSanitizeFilename(raw: String): String

    fun coreVersion(): String =
        if (isNativeLoaded) runCatching { nativeCoreVersion() }.getOrDefault("onecraft-core v3.0.0 (Kotlin)")
        else "onecraft-core v3.0.0 (Rust/Kotlin Hybrid)"

    private val rejectedExts = setOf(
        "js", "mjs", "cjs", "ts", "tsx", "json", "html", "htm", "css", "xml",
        "map", "log", "tmp", "part", "bak", "ini", "cfg", "sh", "bat", "py", "kt", "java", "rs"
    )

    fun validateMediaCandidate(
        fileName: String,
        headerBytes: ByteArray,
        sizeBytes: Long,
        durationMs: Long
    ): Boolean {
        if (isNativeLoaded) {
            runCatching { return nativeValidateMediaMagic(fileName, headerBytes, sizeBytes, durationMs) }
        }
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext in rejectedExts) return false
        if (sizeBytes < 100L * 1024L) return false
        if (durationMs in 1L until 2_000L) return false
        if (headerBytes.size < 4) return false
        val headText = String(headerBytes.take(16).toByteArray()).trimStart()
        if (headText.startsWith("<!DOCTYPE", true) || headText.startsWith("<html", true) || headText.startsWith("{\"")) {
            return false
        }
        return true
    }

    fun solveToneMatrix10Band(normX: Float, normY: Float): FloatArray {
        if (isNativeLoaded) {
            runCatching { return nativeSolveToneMatrix(normX, normY) }
        }
        val x = normX.coerceIn(-1f, 1f)
        val y = normY.coerceIn(-1f, 1f)
        val positions = floatArrayOf(-1f, -0.78f, -0.56f, -0.33f, -0.11f, 0.11f, 0.33f, 0.56f, 0.78f, 1f)
        return FloatArray(10) { idx ->
            val p = positions[idx]
            ((x * p * 6f) + (y * (p * p * 7.5f - 3f))).coerceIn(-12f, 12f)
        }
    }

    fun sanitizeFilename(raw: String): String {
        if (isNativeLoaded) {
            runCatching { return nativeSanitizeFilename(raw) }
        }
        val cleaned = raw.replace(Regex("[/\\\\:*?\"<>|\\n\\r\\t]"), "_").trim().trim('.')
        return if (cleaned.isEmpty()) "OneCraft_Export" else cleaned.take(120)
    }

    fun verifySha256(bytes: ByteArray, expectedHex: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = digest.joinToString("") { "%02x".format(it) }
        return hex.equals(expectedHex.trim(), ignoreCase = true)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Evaluates spreadsheet formulas (`=SUM(A1:A5)`, `=AVERAGE(...)`, `=MIN(...)`, `=MAX(...)`,
     * `=COUNT(...)`, `=IF(A1>10, 1, 0)`) delegating to `libonecraft_core.so` when loaded.
     */
    fun evaluateSpreadsheetFormula(formula: String, numericCells: Map<String, Double>): Double? {
        val expr = formula.trim()
        if (!expr.startsWith("=")) return expr.toDoubleOrNull()
        if (isNativeLoaded) {
            val json = JSONObject().apply { numericCells.forEach { (k, v) -> put(k.uppercase(), v) } }.toString()
            runCatching {
                val res = nativeEvalFormula(expr, json)
                if (!res.isNaN()) return res
            }
        }
        return evalFormulaKotlin(expr, numericCells)
    }

    private fun evalFormulaKotlin(formula: String, cells: Map<String, Double>): Double? {
        val body = formula.removePrefix("=").trim()
        val upper = body.uppercase()

        fun stripFunc(name: String): String? {
            val prefix = "$name("
            return if (upper.startsWith(prefix) && body.endsWith(")")) {
                body.substring(prefix.length, body.length - 1)
            } else null
        }

        fun scalar(tok: String): Double? {
            val t = tok.trim()
            return t.toDoubleOrNull() ?: cells[t.uppercase()]
        }

        fun parseRef(ref: String): Pair<Int, Int>? {
            val s = ref.trim().uppercase()
            val idx = s.indexOfFirst { it.isDigit() }
            if (idx <= 0) return null
            var col = 0
            for (ch in s.substring(0, idx)) {
                if (ch !in 'A'..'Z') return null
                col = col * 26 + (ch - 'A' + 1)
            }
            val row = s.substring(idx).toIntOrNull() ?: return null
            return col to row
        }

        fun colName(colNum: Int): String {
            var c = colNum
            val sb = StringBuilder()
            while (c > 0) {
                val rem = (c - 1) % 26
                sb.append(('A'.code + rem).toChar())
                c = (c - 1) / 26
            }
            return sb.reverse().toString()
        }

        fun collectValues(argStr: String): List<Double> {
            val out = mutableListOf<Double>()
            argStr.split(',').forEach { rawTok ->
                val tok = rawTok.trim()
                if (':' in tok) {
                    val (a, b) = tok.split(':', limit = 2)
                    val p1 = parseRef(a)
                    val p2 = parseRef(b)
                    if (p1 != null && p2 != null) {
                        for (c in minOf(p1.first, p2.first)..maxOf(p1.first, p2.first)) {
                            for (r in minOf(p1.second, p2.second)..maxOf(p1.second, p2.second)) {
                                cells["${colName(c)}$r"]?.let { out += it }
                            }
                        }
                    }
                } else {
                    scalar(tok)?.let { out += it }
                }
            }
            return out
        }

        stripFunc("IF")?.let { inner ->
            val parts = inner.split(',').map { it.trim() }
            if (parts.size == 3) {
                val cond = parts[0]
                val ops = listOf(">=", "<=", "!=", "=", ">", "<")
                val matched = ops.firstOrNull { it in cond }
                val truth = if (matched != null) {
                    val (l, r) = cond.split(matched, limit = 2)
                    val lv = scalar(l) ?: 0.0
                    val rv = scalar(r) ?: 0.0
                    when (matched) {
                        ">=" -> lv >= rv
                        "<=" -> lv <= rv
                        "!=" -> abs(lv - rv) > 1e-9
                        "=" -> abs(lv - rv) <= 1e-9
                        ">" -> lv > rv
                        "<" -> lv < rv
                        else -> false
                    }
                } else {
                    (scalar(cond) ?: 0.0) != 0.0
                }
                return scalar(if (truth) parts[1] else parts[2])
            }
        }

        for (fn in listOf("SUM", "AVERAGE", "AVG", "MIN", "MAX", "COUNT")) {
            stripFunc(fn)?.let { inner ->
                val vals = collectValues(inner)
                return when (fn) {
                    "SUM" -> vals.sum()
                    "AVERAGE", "AVG" -> if (vals.isEmpty()) 0.0 else vals.average()
                    "MIN" -> vals.minOrNull()
                    "MAX" -> vals.maxOrNull()
                    "COUNT" -> vals.size.toDouble()
                    else -> null
                }
            }
        }
        return scalar(body)
    }
}
