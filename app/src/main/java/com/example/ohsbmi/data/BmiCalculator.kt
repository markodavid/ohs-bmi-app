package com.example.ohsbmi.data

import kotlin.math.roundToInt

enum class BmiCategory(val labelEs: String) {
    UNDERWEIGHT("Bajo peso (< 18.5)"),
    NORMAL("Peso normal (18.5 - 24.9)"),
    OVERWEIGHT("Sobrepeso (25.0 - 29.9)"),
    OBESITY("Obesidad (≥ 30.0)")
}

data class BmiResult(
    val bmi: Double,
    val category: BmiCategory
)

object BmiCalculator {
    fun calculate(weightKg: Double, heightCm: Double): BmiResult? {
        if (weightKg <= 0.0 || heightCm <= 0.0) return null
        val heightMeters = heightCm / 100.0
        val rawBmi = weightKg / (heightMeters * heightMeters)
        val roundedBmi = (rawBmi * 100.0).roundToInt() / 100.0
        val category = when {
            roundedBmi < 18.5 -> BmiCategory.UNDERWEIGHT
            roundedBmi < 25.0 -> BmiCategory.NORMAL
            roundedBmi < 30.0 -> BmiCategory.OVERWEIGHT
            else -> BmiCategory.OBESITY
        }
        return BmiResult(bmi = roundedBmi, category = category)
    }
}
