package com.fivestar.app

import com.fivestar.app.data.model.Gender
import com.fivestar.app.data.model.Goal
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.util.NutritionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionCalculatorTest {

    @Test
    fun bmr_male_matches_mifflin_st_jeor() {
        // 10*80 + 6.25*180 - 5*25 + 5 = 1805
        assertEquals(1805.0, NutritionCalculator.bmr(80.0, 180.0, 25, Gender.MALE), 0.01)
    }

    @Test
    fun bmr_female_matches_mifflin_st_jeor() {
        // 10*60 + 6.25*165 - 5*30 - 161 = 1320.25
        assertEquals(1320.25, NutritionCalculator.bmr(60.0, 165.0, 30, Gender.FEMALE), 0.01)
    }

    @Test
    fun weight_loss_gives_500_kcal_deficit() {
        val maintain = NutritionCalculator.calculate(80.0, 180.0, 25, Gender.MALE, Goal.HEALTHY_LIFE)
        val lose = NutritionCalculator.calculate(80.0, 180.0, 25, Gender.MALE, Goal.LOSE_WEIGHT)
        assertEquals(maintain.targetCalories - 500, lose.targetCalories)
    }

    @Test
    fun macros_add_up_to_target_calories() {
        val r = NutritionCalculator.calculate(70.0, 175.0, 28, Gender.MALE, Goal.BUILD_MUSCLE)
        val fromMacros = r.proteinG * 4 + r.carbsG * 4 + r.fatG * 9
        assertTrue(kotlin.math.abs(fromMacros - r.targetCalories) < 15)
    }

    @Test
    fun premium_includes_pro_features() {
        assertTrue(SubscriptionPlan.PREMIUM.includes(SubscriptionPlan.PRO))
        assertTrue(!SubscriptionPlan.FREE.includes(SubscriptionPlan.PRO))
    }
}
