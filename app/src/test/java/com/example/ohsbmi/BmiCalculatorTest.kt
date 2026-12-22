package com.example.ohsbmi

import com.example.ohsbmi.data.BmiCalculator
import com.example.ohsbmi.data.BmiCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BmiCalculatorTest {

    @Test
    fun `calculates normal BMI accurately`() {
        val result = BmiCalculator.calculate(weightKg = 70.0, heightCm = 175.0)
        assertNotNull(result)
        assertEquals(22.86, result!!.bmi, 0.01)
        assertEquals(BmiCategory.NORMAL, result.category)
    }

    @Test
    fun `classifies underweight overweight and obesity`() {
        assertEquals(BmiCategory.UNDERWEIGHT, BmiCalculator.calculate(48.0, 170.0)?.category)
        assertEquals(BmiCategory.OVERWEIGHT, BmiCalculator.calculate(80.0, 175.0)?.category)
        assertEquals(BmiCategory.OBESITY, BmiCalculator.calculate(100.0, 170.0)?.category)
    }

    @Test
    fun `returns null for invalid inputs`() {
        assertNull(BmiCalculator.calculate(0.0, 170.0))
        assertNull(BmiCalculator.calculate(70.0, 0.0))
        assertNull(BmiCalculator.calculate(-5.0, 170.0))
    }
}
