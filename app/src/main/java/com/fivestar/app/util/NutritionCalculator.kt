package com.fivestar.app.util

import com.fivestar.app.data.model.Gender
import com.fivestar.app.data.model.Goal
import com.fivestar.app.data.model.MealType
import kotlin.math.roundToInt

/**
 * Kalkulator koji trener koristi za PREMIUM klijente.
 *
 * 1. BMR (bazalni metabolizam) – Mifflin-St Jeor formula:
 *    muškarci: 10·kg + 6.25·cm − 5·godine + 5
 *    žene:     10·kg + 6.25·cm − 5·godine − 161
 * 2. TDEE = BMR × faktor aktivnosti
 * 3. Korekcija prema cilju (deficit za mršavljenje, suficit za masu)
 * 4. Makronutrijenti: proteini g/kg, masti 25% kalorija, ostatak ugljeni hidrati
 */
object NutritionCalculator {

    enum class ActivityLevel(val label: String, val factor: Double) {
        SEDENTARY("Sedentarno", 1.2),
        LIGHT("Lako aktivan (1-3x nedeljno)", 1.375),
        MODERATE("Umereno (3-5x nedeljno)", 1.55),
        HIGH("Veoma aktivan (6-7x)", 1.725),
    }

    data class Result(
        val bmr: Int,
        val tdee: Int,
        val targetCalories: Int,
        val proteinG: Int,
        val carbsG: Int,
        val fatG: Int,
    ) {
        fun caloriesFor(type: MealType) = (targetCalories * type.share).roundToInt()
    }

    fun bmr(weightKg: Double, heightCm: Double, age: Int, gender: Gender): Double {
        val base = 10 * weightKg + 6.25 * heightCm - 5 * age
        return if (gender == Gender.MALE) base + 5 else base - 161
    }

    fun calculate(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        gender: Gender,
        goal: Goal,
        activity: ActivityLevel = ActivityLevel.MODERATE,
    ): Result {
        val bmr = bmr(weightKg, heightCm, age, gender)
        val tdee = bmr * activity.factor
        val target = when (goal) {
            Goal.LOSE_WEIGHT -> tdee - 500
            Goal.BUILD_MUSCLE -> tdee + 250
            Goal.GAIN_WEIGHT -> tdee + 500
            Goal.HEALTHY_LIFE, Goal.OTHER -> tdee
        }.coerceAtLeast(1200.0)

        val proteinPerKg = when (goal) {
            Goal.BUILD_MUSCLE, Goal.LOSE_WEIGHT -> 2.0
            Goal.GAIN_WEIGHT -> 1.8
            else -> 1.6
        }
        val protein = weightKg * proteinPerKg
        val fat = target * 0.25 / 9
        val carbs = ((target - protein * 4 - fat * 9) / 4).coerceAtLeast(0.0)

        return Result(
            bmr = bmr.roundToInt(),
            tdee = tdee.roundToInt(),
            targetCalories = target.roundToInt(),
            proteinG = protein.roundToInt(),
            carbsG = carbs.roundToInt(),
            fatG = fat.roundToInt(),
        )
    }
}
