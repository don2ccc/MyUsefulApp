package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

enum class StorageZone(val label: String, val shortLabel: String) {
  FRIDGE("冷藏室", "冷藏"),
  FREEZER("冷冻室", "冷冻"),
  PANTRY("常温柜", "常温"),
  CONDIMENT("调味区", "调味");

  companion object {
    fun fromName(name: String?): StorageZone =
      entries.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) }
        ?: entries.firstOrNull { it.label == name?.trim() || it.shortLabel == name?.trim() }
        ?: FRIDGE
  }
}

enum class FoodCategory(val label: String) {
  VEGETABLE("蔬菜"),
  MEAT("肉禽"),
  SEAFOOD("水产"),
  EGG_DAIRY("蛋奶"),
  FRUIT("水果"),
  TOFU("豆制品"),
  STAPLE("主食粮油"),
  CONDIMENT("调味干货"),
  SNACK("饮品零食"),
  OTHER("其他");

  companion object {
    fun fromName(name: String?): FoodCategory =
      entries.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) }
        ?: entries.firstOrNull { it.label == name?.trim() }
        ?: OTHER
  }
}

enum class RecipeCategory(val label: String) {
  HOME_COOK("家常小炒"),
  SOUP_STEW("汤煲炖菜"),
  QUICK_FIT("快手减脂"),
  RICE_KILLER("下饭神菜"),
  NOODLE_BAKE("面点烘焙"),
  KIDS("宝宝辅食"),
  COLD_DISH("凉拌小菜");

  companion object {
    fun fromName(name: String?): RecipeCategory =
      entries.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) }
        ?: entries.firstOrNull { it.label == name?.trim() }
        ?: HOME_COOK
  }
}

enum class FreshnessStatus(val label: String) {
  EXPIRED("已过期"),
  EXPIRING_SOON("临期预警"),
  FRESH("新鲜"),
}

@Entity(
  tableName = "pantry_items",
  indices = [
    Index(value = ["expiryAtMillis"]),
    Index(value = ["storageZoneName"]),
  ],
)
data class PantryItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val categoryName: String = FoodCategory.OTHER.name,
  val storageZoneName: String = StorageZone.FRIDGE.name,
  val quantity: Double = 1.0,
  val unit: String = "份",
  val addedAtMillis: Long = System.currentTimeMillis(),
  val expiryAtMillis: Long = System.currentTimeMillis() + 7L * 86_400_000L,
  val shelfLifeDays: Int = 7,
  val caloriesPer100g: Int? = null,
  val proteinG: Double? = null,
  val carbsG: Double? = null,
  val fatG: Double? = null,
  val nutritionTag: String = "",
  val notes: String = "",
  val catalogKey: String? = null,
) {
  val category: FoodCategory
    get() = FoodCategory.fromName(categoryName)

  val storageZone: StorageZone
    get() = StorageZone.fromName(storageZoneName)

  fun formattedQuantity(): String {
    val clean = quantity.coerceAtLeast(0.0)
    val numText =
      if (clean % 1.0 == 0.0) {
        clean.toLong().toString()
      } else {
        String.format(Locale.US, "%.1f", clean).trimEnd('0').trimEnd('.')
      }
    return if (unit.isBlank()) numText else "$numText $unit"
  }
}

@Entity(
  tableName = "family_recipes",
  indices = [
    Index(value = ["createdAtMillis"]),
    Index(value = ["isFavorite"]),
  ],
)
data class FamilyRecipeEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val categoryName: String = RecipeCategory.HOME_COOK.name,
  val ingredientsText: String = "",
  val stepsText: String = "",
  val cookMinutes: Int = 20,
  val servings: Int = 2,
  val rating: Int = 5,
  val tipsNote: String = "",
  val isFavorite: Boolean = false,
  val photoPath: String? = null,
  val cookCount: Int = 0,
  val lastCookedAtMillis: Long? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val category: RecipeCategory
    get() = RecipeCategory.fromName(categoryName)

  fun ingredientLines(): List<String> =
    ingredientsText
      .split(Regex("[\n,，、;；]+"))
      .map { it.trim() }
      .filter { it.isNotEmpty() }

  fun stepLines(): List<String> =
    stepsText
      .split('\n')
      .map { it.trim().replaceFirst(Regex("""^\d+[.、)）]\s*"""), "") }
      .filter { it.isNotEmpty() }
}

data class RecipeMatchResult(
  val matchedIngredients: List<String>,
  val missingIngredients: List<String>,
  val totalCount: Int,
) {
  val matchedCount: Int get() = matchedIngredients.size
  val isAllReady: Boolean get() = totalCount > 0 && missingIngredients.isEmpty()
  val ratio: Float get() = if (totalCount == 0) 0f else matchedCount.toFloat() / totalCount.toFloat()
}

data class PantryOverviewStats(
  val totalItems: Int,
  val expiringSoonCount: Int,
  val expiredCount: Int,
  val freshCount: Int,
  val highProteinCount: Int,
  val produceCount: Int,
  val stapleCount: Int,
)

object PantryMath {
  const val MILLIS_PER_DAY = 86_400_000L
  const val EXPIRING_SOON_DAYS = 3

  fun computeExpiryMillis(addedAtMillis: Long, shelfLifeDays: Int): Long {
    val safeDays = shelfLifeDays.coerceIn(1, 1825)
    return addedAtMillis + safeDays * MILLIS_PER_DAY
  }

  fun daysUntilExpiry(
    expiryAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): Int {
    val diff = expiryAtMillis - nowMillis
    return if (diff >= 0L) {
      ceil(diff.toDouble() / MILLIS_PER_DAY.toDouble()).toInt()
    } else {
      -ceil((-diff).toDouble() / MILLIS_PER_DAY.toDouble()).toInt()
    }
  }

  fun freshnessStatus(
    expiryAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): FreshnessStatus {
    val diff = expiryAtMillis - nowMillis
    if (diff < 0L) return FreshnessStatus.EXPIRED
    val days = daysUntilExpiry(expiryAtMillis, nowMillis)
    return if (days <= EXPIRING_SOON_DAYS) FreshnessStatus.EXPIRING_SOON else FreshnessStatus.FRESH
  }

  fun freshnessLabel(
    expiryAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val diff = expiryAtMillis - nowMillis
    if (diff < 0L) {
      val overDays = daysUntilExpiry(expiryAtMillis, nowMillis)
      return if (overDays == 0) "已过期" else "已过期 ${-overDays} 天"
    }
    val days = daysUntilExpiry(expiryAtMillis, nowMillis)
    return when {
      days <= 0 -> "今天到期"
      days == 1 -> "明天到期"
      days <= EXPIRING_SOON_DAYS -> "剩 $days 天"
      days >= 60 -> "约 ${days / 30} 个月"
      else -> "剩 $days 天"
    }
  }

  fun formatShortDate(millis: Long): String =
    SimpleDateFormat("MM-dd", Locale.US).format(Date(millis))

  fun formatFullDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

  fun computeOverview(
    items: List<PantryItemEntity>,
    nowMillis: Long = System.currentTimeMillis(),
  ): PantryOverviewStats {
    var expired = 0
    var expiring = 0
    var fresh = 0
    var highProtein = 0
    var produce = 0
    var staple = 0
    items.forEach { item ->
      when (freshnessStatus(item.expiryAtMillis, nowMillis)) {
        FreshnessStatus.EXPIRED -> expired++
        FreshnessStatus.EXPIRING_SOON -> expiring++
        FreshnessStatus.FRESH -> fresh++
      }
      if ((item.proteinG ?: 0.0) >= 10.0 || item.nutritionTag.contains("蛋白")) {
        highProtein++
      }
      if (item.category == FoodCategory.VEGETABLE || item.category == FoodCategory.FRUIT) {
        produce++
      }
      if (item.category == FoodCategory.STAPLE) {
        staple++
      }
    }
    return PantryOverviewStats(
      totalItems = items.size,
      expiringSoonCount = expiring,
      expiredCount = expired,
      freshCount = fresh,
      highProteinCount = highProtein,
      produceCount = produce,
      stapleCount = staple,
    )
  }

  /**
   * Matches recipe ingredient text (e.g. "番茄 2个") against live pantry item names.
   */
  fun matchRecipeWithPantry(
    recipe: FamilyRecipeEntity,
    pantryItems: List<PantryItemEntity>,
    nowMillis: Long = System.currentTimeMillis(),
  ): RecipeMatchResult {
    val lines = recipe.ingredientLines()
    if (lines.isEmpty()) return RecipeMatchResult(emptyList(), emptyList(), 0)

    val usableNames =
      pantryItems
        .filter { it.quantity > 0.0 && freshnessStatus(it.expiryAtMillis, nowMillis) != FreshnessStatus.EXPIRED }
        .map { normalizeIngredientName(it.name) }
        .filter { it.isNotEmpty() }

    val matched = mutableListOf<String>()
    val missing = mutableListOf<String>()

    lines.forEach { rawLine ->
      val core = extractIngredientCore(rawLine)
      val isHit =
        core.isNotEmpty() &&
          usableNames.any { pantryName ->
            pantryName == core || pantryName.contains(core) || core.contains(pantryName)
          }
      if (isHit) matched.add(rawLine) else missing.add(rawLine)
    }

    return RecipeMatchResult(
      matchedIngredients = matched,
      missingIngredients = missing,
      totalCount = lines.size,
    )
  }

  private fun normalizeIngredientName(raw: String): String =
    raw.trim()
      .lowercase(Locale.ROOT)
      .replace(Regex("""[（）()\s]+"""), "")

  private fun extractIngredientCore(rawLine: String): String =
    rawLine.trim()
      .lowercase(Locale.ROOT)
      .replace(Regex("""\d+(\.\d+)?\s*(克|g|千克|kg|个|颗|盒|袋|把|根|片|勺|汤匙|茶匙|瓶|包|份|块|头|瓣|杯|ml|毫升|斤|两|只|条|朵)?"""), "")
      .replace(Regex("""(适量|少许|若干|半个|一颗|两颗|一点|几片|几瓣|一些)"""), "")
      .replace(Regex("""[（）()\s:：]+"""), "")
      .trim()
}
