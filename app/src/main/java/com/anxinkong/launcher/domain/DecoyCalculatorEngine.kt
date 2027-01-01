package com.anxinkong.launcher.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Fully functional arithmetic calculator engine that also silently checks for
 * the user's stealth code whenever '=' is pressed.
 */
class DecoyCalculatorEngine(
    private val stealthCodeMatcher: (String) -> Boolean
) {
    data class State(
        val display: String = "0",
        val expression: String = "",
        val error: Boolean = false
    )

    private var currentInput: String = "0"
    private var pendingOperand: BigDecimal? = null
    private var pendingOperator: String? = null
    private var shouldResetInput: Boolean = false
    private var rawTypedSequence: String = ""
    private var expressionText: String = ""
    private var hasError: Boolean = false

    fun state(): State = State(
        display = currentInput,
        expression = expressionText,
        error = hasError
    )

    fun pressDigit(digit: String): State {
        if (hasError) pressClear()
        rawTypedSequence += digit
        if (shouldResetInput) {
            currentInput = digit
            shouldResetInput = false
        } else if (currentInput == "0") {
            currentInput = digit
        } else if (currentInput.length < 16) {
            currentInput += digit
        }
        return state()
    }

    fun pressDot(): State {
        if (hasError) pressClear()
        if (shouldResetInput) {
            currentInput = "0."
            shouldResetInput = false
        } else if (!currentInput.contains(".")) {
            currentInput += "."
        }
        return state()
    }

    fun pressOperator(op: String): State {
        if (hasError) pressClear()
        rawTypedSequence = ""
        val currentValue = currentInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
        if (pendingOperand != null && pendingOperator != null && !shouldResetInput) {
            val evaluated = applyOp(pendingOperand!!, currentValue, pendingOperator!!)
            if (evaluated == null) {
                return setError()
            }
            pendingOperand = evaluated
            currentInput = formatNumber(evaluated)
        } else {
            pendingOperand = currentValue
        }
        pendingOperator = op
        expressionText = "${formatNumber(pendingOperand!!)} $op"
        shouldResetInput = true
        return state()
    }

    /**
     * Evaluates expression and returns pair of (newState, stealthTriggered).
     */
    fun pressEquals(): Pair<State, Boolean> {
        val candidate = rawTypedSequence.ifEmpty { currentInput.filter { it.isDigit() } }
        if (candidate.length >= 4 && stealthCodeMatcher(candidate)) {
            pressClear()
            return state() to true
        }
        rawTypedSequence = ""
        if (hasError) return state() to false

        val op = pendingOperator ?: return state() to false
        val left = pendingOperand ?: return state() to false
        val right = currentInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val result = applyOp(left, right, op) ?: return setError() to false

        expressionText = "${formatNumber(left)} $op ${formatNumber(right)} ="
        currentInput = formatNumber(result)
        pendingOperand = null
        pendingOperator = null
        shouldResetInput = true
        return state() to false
    }

    fun pressToggleSign(): State {
        if (hasError || currentInput == "0") return state()
        currentInput = if (currentInput.startsWith("-")) {
            currentInput.removePrefix("-")
        } else {
            "-$currentInput"
        }
        return state()
    }

    fun pressPercent(): State {
        if (hasError) return state()
        val value = currentInput.toBigDecimalOrNull() ?: return state()
        val result = value.divide(BigDecimal(100), 10, RoundingMode.HALF_UP)
        currentInput = formatNumber(result)
        shouldResetInput = true
        return state()
    }

    fun pressBackspace(): State {
        if (hasError) return pressClear()
        if (rawTypedSequence.isNotEmpty()) rawTypedSequence = rawTypedSequence.dropLast(1)
        if (shouldResetInput) return state()
        currentInput = if (currentInput.length <= 1 || (currentInput.length == 2 && currentInput.startsWith("-"))) {
            "0"
        } else {
            currentInput.dropLast(1)
        }
        return state()
    }

    fun pressClear(): State {
        currentInput = "0"
        pendingOperand = null
        pendingOperator = null
        shouldResetInput = false
        rawTypedSequence = ""
        expressionText = ""
        hasError = false
        return state()
    }

    private fun applyOp(left: BigDecimal, right: BigDecimal, op: String): BigDecimal? = when (op) {
        "+" -> left.add(right)
        "-", "−" -> left.subtract(right)
        "*", "×" -> left.multiply(right)
        "/", "÷" -> if (right.compareTo(BigDecimal.ZERO) == 0) null else left.divide(right, 10, RoundingMode.HALF_UP)
        else -> right
    }

    private fun formatNumber(value: BigDecimal): String {
        val stripped = value.stripTrailingZeros()
        return if (stripped.compareTo(BigDecimal.ZERO) == 0) "0" else stripped.toPlainString()
    }

    private fun setError(): State {
        currentInput = "不能除以 0"
        expressionText = ""
        pendingOperand = null
        pendingOperator = null
        shouldResetInput = true
        hasError = true
        return state()
    }
}
