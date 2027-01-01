package com.anxinkong.launcher

import com.anxinkong.launcher.domain.DecoyCalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DecoyCalculatorEngineTest {

    @Test
    fun performsBasicArithmeticAndChaining() {
        val engine = DecoyCalculatorEngine { false }
        engine.pressDigit("1")
        engine.pressDigit("2")
        engine.pressOperator("+")
        engine.pressDigit("8")
        val (s1, triggered1) = engine.pressEquals()
        assertFalse(triggered1)
        assertEquals("20", s1.display)

        engine.pressOperator("×")
        engine.pressDigit("2")
        engine.pressDot()
        engine.pressDigit("5")
        val (s2, triggered2) = engine.pressEquals()
        assertFalse(triggered2)
        assertEquals("50", s2.display)
    }

    @Test
    fun handlesDivisionByZeroSafely() {
        val engine = DecoyCalculatorEngine { false }
        engine.pressDigit("9")
        engine.pressOperator("÷")
        engine.pressDigit("0")
        val (res, _) = engine.pressEquals()
        assertTrue(res.error)
        assertEquals("不能除以 0", res.display)
    }

    @Test
    fun triggersStealthSpaceWhenStealthCodeEntered() {
        val engine = DecoyCalculatorEngine { it == "1357" }
        engine.pressDigit("1")
        engine.pressDigit("3")
        engine.pressDigit("5")
        engine.pressDigit("7")
        val (state, triggered) = engine.pressEquals()
        assertTrue(triggered)
        assertEquals("0", state.display)
    }
}
