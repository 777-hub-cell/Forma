package com.pat.forma.questions

import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Evaluates a small, closed arithmetic language: numbers, named variables, + - * / ^,
 * parentheses, unary minus, and the functions sqrt/abs/sin/cos/tan/asin/acos/atan (radians). Nothing else.
 *
 * This never runs arbitrary code — not from authored content, and not from anything an
 * AI might propose. If an expression contains a token this grammar doesn't define,
 * evaluation fails with a clear error instead of silently doing something else.
 */
object ExpressionEvaluator {

    class EvaluationException(message: String) : Exception(message)

    fun evaluate(expression: String, variables: Map<String, Double>): Double {
        val tokens = tokenize(expression)
        val parser = Parser(tokens, variables)
        val result = parser.parseExpression()
        if (!parser.isAtEnd()) {
            throw EvaluationException("Unexpected trailing input in expression: '$expression'")
        }
        return result
    }

    // --- Tokenizer -------------------------------------------------------------

    private sealed class Token {
        data class Num(val value: Double) : Token()
        data class Ident(val name: String) : Token()
        data class Op(val symbol: Char) : Token()
        object LParen : Token()
        object RParen : Token()
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) i++
                    tokens += Token.Num(
                        input.substring(start, i).toDoubleOrNull()
                            ?: throw EvaluationException("Invalid number in '$input'")
                    )
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) i++
                    tokens += Token.Ident(input.substring(start, i))
                }
                c == '(' -> { tokens += Token.LParen; i++ }
                c == ')' -> { tokens += Token.RParen; i++ }
                c in "+-*/^" -> { tokens += Token.Op(c); i++ }
                else -> throw EvaluationException("Unsupported character '$c' in expression '$input'")
            }
        }
        return tokens
    }

    // --- Recursive-descent parser: expr -> term (('+'|'-') term)* ---------------
    //                               term -> power (('*'|'/') power)*
    //                               power -> unary ('^' unary)*
    //                               unary -> '-' unary | atom
    //                               atom -> number | ident | ident '(' expr ')' | '(' expr ')'

    private class Parser(private val tokens: List<Token>, private val variables: Map<String, Double>) {
        private var pos = 0

        fun isAtEnd() = pos >= tokens.size

        fun parseExpression(): Double {
            var value = parseTerm()
            while (!isAtEnd() && tokens[pos].let { it is Token.Op && (it.symbol == '+' || it.symbol == '-') }) {
                val op = (tokens[pos] as Token.Op).symbol
                pos++
                val rhs = parseTerm()
                value = if (op == '+') value + rhs else value - rhs
            }
            return value
        }

        private fun parseTerm(): Double {
            var value = parsePower()
            while (!isAtEnd() && tokens[pos].let { it is Token.Op && (it.symbol == '*' || it.symbol == '/') }) {
                val op = (tokens[pos] as Token.Op).symbol
                pos++
                val rhs = parsePower()
                value = if (op == '*') value * rhs else {
                    if (rhs == 0.0) throw EvaluationException("Division by zero")
                    value / rhs
                }
            }
            return value
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            return if (!isAtEnd() && tokens[pos].let { it is Token.Op && it.symbol == '^' }) {
                pos++
                val exponent = parsePower() // right-associative
                base.pow(exponent)
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            if (!isAtEnd() && tokens[pos].let { it is Token.Op && it.symbol == '-' }) {
                pos++
                return -parseUnary()
            }
            return parseAtom()
        }

        private fun parseAtom(): Double {
            if (isAtEnd()) throw EvaluationException("Unexpected end of expression")
            return when (val token = tokens[pos]) {
                is Token.Num -> { pos++; token.value }
                is Token.Ident -> {
                    pos++
                    if (!isAtEnd() && tokens[pos] is Token.LParen) {
                        pos++
                        val arg = parseExpression()
                        expect<Token.RParen>("expected ')'")
                        applyFunction(token.name, arg)
                    } else {
                        variables[token.name]
                            ?: throw EvaluationException("Unknown variable '${token.name}'")
                    }
                }
                is Token.LParen -> {
                    pos++
                    val value = parseExpression()
                    expect<Token.RParen>("expected ')'")
                    value
                }
                else -> throw EvaluationException("Unexpected token: $token")
            }
        }

        private inline fun <reified T : Token> expect(message: String) {
            if (isAtEnd() || tokens[pos] !is T) throw EvaluationException(message)
            pos++
        }

        private fun applyFunction(name: String, arg: Double): Double = when (name) {
            "sqrt" -> { if (arg < 0) throw EvaluationException("sqrt of negative number"); sqrt(arg) }
            "sin" -> sin(arg)
            "cos" -> cos(arg)
            "tan" -> tan(arg)
            "asin", "acos" -> {
                if (arg < -1 || arg > 1) throw EvaluationException("$name out of range")
                if (name == "asin") kotlin.math.asin(arg) else kotlin.math.acos(arg)
            }
            "atan" -> kotlin.math.atan(arg)
            "abs" -> kotlin.math.abs(arg)
            else -> throw EvaluationException("Unknown function '$name'")
        }
    }
}
