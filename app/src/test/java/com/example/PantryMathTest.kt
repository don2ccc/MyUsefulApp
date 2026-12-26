package com.example

import com.example.data.FamilyRecipeEntity
import com.example.data.FoodCatalog
import com.example.data.FoodCategory
import com.example.data.FreshnessStatus
import com.example.data.PantryItemEntity
import com.example.data.PantryMath
import com.example.data.StorageZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PantryMathTest {

  @Test
  fun catalogMatchesAliasesAndUsesZoneAwareShelfLife() {
    val beef = FoodCatalog.findMatch("肥牛卷")
    assertNotNull(beef)
    assertEquals("beef", beef!!.key)
    assertEquals(3, beef.shelfLifeForZone(StorageZone.FRIDGE))
    assertEquals(120, beef.shelfLifeForZone(StorageZone.FREEZER))

    val milk = FoodCatalog.findMatch("牛奶")
    assertNotNull(milk)
    assertEquals(StorageZone.FRIDGE, milk!!.defaultZone)
    assertEquals(7, milk.shelfLifeForZone(StorageZone.FRIDGE))
  }

  @Test
  fun freshnessStatusClassifiesExpiredExpiringAndFresh() {
    val now = 1_700_000_000_000L
    val expired = now - 2 * PantryMath.MILLIS_PER_DAY
    val soon = now + 2 * PantryMath.MILLIS_PER_DAY
    val fresh = now + 10 * PantryMath.MILLIS_PER_DAY

    assertEquals(FreshnessStatus.EXPIRED, PantryMath.freshnessStatus(expired, now))
    assertEquals(FreshnessStatus.EXPIRING_SOON, PantryMath.freshnessStatus(soon, now))
    assertEquals(FreshnessStatus.FRESH, PantryMath.freshnessStatus(fresh, now))
  }

  @Test
  fun recipeMatcherMatchesQuantifiedIngredientsAndIgnoresExpired() {
    val now = 1_700_000_000_000L
    val pantry =
      listOf(
        PantryItemEntity(
          name = "番茄",
          categoryName = FoodCategory.VEGETABLE.name,
          expiryAtMillis = now + 5 * PantryMath.MILLIS_PER_DAY,
        ),
        PantryItemEntity(
          name = "肥牛",
          categoryName = FoodCategory.MEAT.name,
          expiryAtMillis = now + 20 * PantryMath.MILLIS_PER_DAY,
        ),
        PantryItemEntity(
          name = "金针菇",
          categoryName = FoodCategory.VEGETABLE.name,
          expiryAtMillis = now - PantryMath.MILLIS_PER_DAY, // expired -> excluded
        ),
      )
    val recipe =
      FamilyRecipeEntity(
        title = "番茄肥牛锅",
        ingredientsText = "番茄 2个\n肥牛 300g\n金针菇 1把",
      )

    val match = PantryMath.matchRecipeWithPantry(recipe, pantry, now)
    assertEquals(3, match.totalCount)
    assertEquals(2, match.matchedCount)
    assertFalse(match.isAllReady)
    assertEquals(listOf("金针菇 1把"), match.missingIngredients)

    val simpleRecipe =
      FamilyRecipeEntity(
        title = "番茄牛肉汤",
        ingredientsText = "番茄, 肥牛",
      )
    val readyMatch = PantryMath.matchRecipeWithPantry(simpleRecipe, pantry, now)
    assertTrue(readyMatch.isAllReady)
  }

  @Test
  fun overviewComputesNutritionAndExpiryCounts() {
    val now = 1_700_000_000_000L
    val items =
      listOf(
        PantryItemEntity(
          name = "鸡胸肉",
          categoryName = FoodCategory.MEAT.name,
          proteinG = 19.4,
          nutritionTag = "高蛋白低脂",
          expiryAtMillis = now + 2 * PantryMath.MILLIS_PER_DAY,
        ),
        PantryItemEntity(
          name = "菠菜",
          categoryName = FoodCategory.VEGETABLE.name,
          expiryAtMillis = now - PantryMath.MILLIS_PER_DAY,
        ),
        PantryItemEntity(
          name = "大米",
          categoryName = FoodCategory.STAPLE.name,
          expiryAtMillis = now + 100 * PantryMath.MILLIS_PER_DAY,
        ),
      )
    val stats = PantryMath.computeOverview(items, now)
    assertEquals(3, stats.totalItems)
    assertEquals(1, stats.expiringSoonCount)
    assertEquals(1, stats.expiredCount)
    assertEquals(1, stats.freshCount)
    assertEquals(1, stats.highProteinCount)
    assertEquals(1, stats.produceCount)
    assertEquals(1, stats.stapleCount)
  }
}
