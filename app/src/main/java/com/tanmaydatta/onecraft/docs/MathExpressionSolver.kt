package com.tanmaydatta.onecraft.docs

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class MathSolutionResult(
    val input: String,
    val answer: String,
    val steps: List<String>,
    val isError: Boolean = false
)

/**
 * Pure Kotlin offline Math Expression & Algebra Evaluator for NoteCraft.
 * Supports:
 *  - Arithmetic with parentheses, powers (^), sqrt(), sin(), cos(), tan(), log(), ln(), abs(), pi, e
 *  - Linear equations in x (e.g. `2x + 6 = 14`, `3(x - 2) = x + 4`)
 *  - Quadratic equations in x (e.g. `x^2 - 5x + 6 = 0`, `2x^2 + 3x - 2 = 0`)
 */
object MathExpressionSolver {

    fun solve(rawInput: String): MathSolutionResult {
        val cleaned = rawInput
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("–", "-")
            .trim()

        if (cleaned.isBlank()) {
            return MathSolutionResult(rawInput, "", listOf("Enter an expression or equation (e.g. 2x + 6 = 14 or (15 + 5) * 3)"), isError = true)
        }

        if (cleaned.contains('=')) {
            return solveEquation(cleaned)
        }

        return runCatching {
            val steps = mutableListOf<String>()
            steps += "Expression: $cleaned"
            val expanded = normalizeImplicitMultiplication(cleaned)
            if (expanded != cleaned) {
                steps += "Normalized: $expanded"
            }
            val value = evalNumericExpression(expanded)
            val formatted = formatNumber(value)
            steps += "Result: $formatted"
            MathSolutionResult(rawInput, formatted, steps)
        }.getOrElse { err ->
            MathSolutionResult(
                input = rawInput,
                answer = "Error",
                steps = listOf("Could not evaluate expression: ${err.message ?: "invalid syntax"}"),
                isError = true
            )
        }
    }

    private fun solveEquation(equation: String): MathSolutionResult {
        val parts = equation.split('=')
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return MathSolutionResult(equation, "Invalid equation", listOf("Use exactly one '=' sign, e.g. 2x + 6 = 14"), isError = true)
        }
        val lhs = normalizeImplicitMultiplication(parts[0].trim())
        val rhs = normalizeImplicitMultiplication(parts[1].trim())
        val steps = mutableListOf<String>()
        steps += "Equation: ${parts[0].trim()} = ${parts[1].trim()}"

        // Evaluate f(x) = lhs(x) - rhs(x) at x = 0, 1, -1 to extract quadratic/linear coefficients a*x^2 + b*x + c = 0
        val f0 = runCatching { evalWithX(lhs, 0.0) - evalWithX(rhs, 0.0) }.getOrNull()
        val f1 = runCatching { evalWithX(lhs, 1.0) - evalWithX(rhs, 1.0) }.getOrNull()
        val fm1 = runCatching { evalWithX(lhs, -1.0) - evalWithX(rhs, -1.0) }.getOrNull()
        val f2 = runCatching { evalWithX(lhs, 2.0) - evalWithX(rhs, 2.0) }.getOrNull()

        if (f0 == null || f1 == null || fm1 == null || f2 == null ||
            f0.isNaN() || f1.isNaN() || fm1.isNaN() || f2.isNaN()
        ) {
            return MathSolutionResult(
                input = equation,
                answer = "Unsupported equation",
                steps = listOf("Supports polynomials in x up to degree 2 (e.g. 2x + 6 = 14 or x^2 - 5x + 6 = 0)."),
                isError = true
            )
        }

        val c = f0
        val a = (f1 + fm1 - 2.0 * f0) / 2.0
        val b = (f1 - fm1) / 2.0

        // Verify polynomial degree <= 2 using f(2)
        val expectedF2 = a * 4.0 + b * 2.0 + c
        if (abs(expectedF2 - f2) > 1e-4) {
            return MathSolutionResult(
                input = equation,
                answer = "Higher-degree equation",
                steps = listOf("Only linear and quadratic equations in x are solved analytically offline."),
                isError = true
            )
        }

        steps += "Move all terms to left side: ${formatPolynomial(a, b, c)} = 0"

        return when {
            abs(a) < 1e-9 && abs(b) < 1e-9 -> {
                val msg = if (abs(c) < 1e-9) "Infinite solutions (identity)" else "No solution"
                steps += msg
                MathSolutionResult(equation, msg, steps)
            }
            abs(a) < 1e-9 -> {
                // Linear: b*x + c = 0 -> x = -c / b
                steps += "${formatNumber(b)}x = ${formatNumber(-c)}"
                val x = -c / b
                val ans = "x = ${formatNumber(x)}"
                steps += "Divide both sides by ${formatNumber(b)} → $ans"
                MathSolutionResult(equation, ans, steps)
            }
            else -> {
                // Quadratic: a*x^2 + b*x + c = 0
                val disc = b * b - 4.0 * a * c
                steps += "Identify coefficients: a = ${formatNumber(a)}, b = ${formatNumber(b)}, c = ${formatNumber(c)}"
                steps += "Discriminant Δ = b² - 4ac = ${formatNumber(disc)}"
                when {
                    disc < -1e-9 -> {
                        val real = -b / (2.0 * a)
                        val imag = sqrt(-disc) / (2.0 * a)
                        val ans = "x = ${formatNumber(real)} ± ${formatNumber(abs(imag))}i"
                        steps += "Δ < 0 → Complex conjugate roots: $ans"
                        MathSolutionResult(equation, ans, steps)
                    }
                    abs(disc) <= 1e-9 -> {
                        val root = -b / (2.0 * a)
                        val ans = "x = ${formatNumber(root)}"
                        steps += "Δ = 0 → Repeated real root: $ans"
                        MathSolutionResult(equation, ans, steps)
                    }
                    else -> {
                        val sqrtD = sqrt(disc)
                        val r1 = (-b + sqrtD) / (2.0 * a)
                        val r2 = (-b - sqrtD) / (2.0 * a)
                        steps += "x = (-b ± √Δ) / (2a) = (${formatNumber(-b)} ± ${formatNumber(sqrtD)}) / ${formatNumber(2.0 * a)}"
                        val ans = "x₁ = ${formatNumber(r1)}, x₂ = ${formatNumber(r2)}"
                        steps += "Solutions: $ans"
                        MathSolutionResult(equation, ans, steps)
                    }
                }
            }
        }
    }

    private fun evalWithX(expr: String, xValue: Double): Double {
        val xStr = "(${xValue})"
        val substituted = Regex("""(?<![A-Za-z])x(?![A-Za-z])""", RegexOption.IGNORE_CASE)
            .replace(expr, xStr)
        return evalNumericExpression(substituted)
    }

    private fun normalizeImplicitMultiplication(input: String): String {
        var s = input.replace(Regex("""\s+"""), "")
        // 2x -> 2*x, 2( -> 2*(, )( -> )*(, )x -> )*x, x( -> x*(
        s = s.replace(Regex("""(\d)(x|X|\()"""), "$1*$2")
        s = s.replace(Regex("""(\))(x|X|\d|\()"""), "$1*$2")
        s = s.replace(Regex("""(x|X)(\()"""), "$1*$2")
        return s
    }

    private fun formatPolynomial(a: Double, b: Double, c: Double): String {
        val terms = mutableListOf<String>()
        if (abs(a) > 1e-9) terms += "${if (abs(a - 1.0) < 1e-9) "" else if (abs(a + 1.0) < 1e-9) "-" else formatNumber(a)}x²"
        if (abs(b) > 1e-9) {
            val sign = if (terms.isNotEmpty() && b > 0) "+ " else if (b < 0 && terms.isNotEmpty()) "- " else if (b < 0) "-" else ""
            val mag = abs(b)
            terms += "$sign${if (abs(mag - 1.0) < 1e-9) "" else formatNumber(mag)}x"
        }
        if (abs(c) > 1e-9 || terms.isEmpty()) {
            val sign = if (terms.isNotEmpty() && c > 0) "+ " else if (c < 0 && terms.isNotEmpty()) "- " else if (c < 0) "-" else ""
            terms += "$sign${formatNumber(abs(c))}"
        }
        return terms.joinToString(" ")
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return value.toString()
        val rounded = value.roundToLong()
        return if (abs(value - rounded.toDouble()) < 1e-8) {
            rounded.toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun evalNumericExpression(expression: String): Double {
        return Parser(expression).parse()
    }

    private class Parser(private val str: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) error("Unexpected '${ch.toChar()}'")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (abs(d) < 1e-12) error("Division by zero")
                        x / d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) error("Missing closing ')'")
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = str.substring(startPos, pos).lowercase()
                x = when (func) {
                    "pi" -> Math.PI
                    "e" -> Math.E
                    else -> {
                        val arg = parseFactor()
                        when (func) {
                            "sqrt" -> sqrt(arg)
                            "sin" -> sin(Math.toRadians(arg))
                            "cos" -> cos(Math.toRadians(arg))
                            "tan" -> tan(Math.toRadians(arg))
                            "log" -> log10(arg)
                            "ln" -> ln(arg)
                            "abs" -> abs(arg)
                            else -> error("Unknown function: $func")
                        }
                    }
                }
            } else {
                error("Unexpected character")
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }
    }
}
