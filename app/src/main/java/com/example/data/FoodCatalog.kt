package com.example.data

import java.util.Locale

data class ClassicFoodEntry(
  val key: String,
  val name: String,
  val aliases: List<String> = emptyList(),
  val category: FoodCategory,
  val defaultZone: StorageZone,
  val defaultUnit: String,
  val shelfLifeFridgeDays: Int,
  val shelfLifeFreezerDays: Int? = null,
  val shelfLifePantryDays: Int? = null,
  val caloriesPer100g: Int,
  val proteinG: Double,
  val carbsG: Double,
  val fatG: Double,
  val nutritionTag: String,
  val storageTip: String,
) {
  fun shelfLifeForZone(zone: StorageZone): Int =
    when (zone) {
      StorageZone.FRIDGE -> shelfLifeFridgeDays
      StorageZone.FREEZER -> shelfLifeFreezerDays ?: (shelfLifeFridgeDays * 6).coerceAtMost(365)
      StorageZone.PANTRY -> shelfLifePantryDays ?: shelfLifeFridgeDays
      StorageZone.CONDIMENT -> shelfLifePantryDays ?: shelfLifeFridgeDays
    }
}

/**
 * Built-in catalog of classic Chinese household ingredients with zone-aware shelf life
 * and reference nutrition per 100g.
 */
object FoodCatalog {
  val entries: List<ClassicFoodEntry> =
    listOf(
      // --- 蛋奶 ---
      ClassicFoodEntry("egg", "鸡蛋", listOf("蛋", "土鸡蛋", "鲜鸡蛋"), FoodCategory.EGG_DAIRY, StorageZone.FRIDGE, "个", 30, null, 14, 144, 13.3, 2.8, 8.8, "高蛋白", "大头朝上放蛋托冷藏更耐放"),
      ClassicFoodEntry("milk", "鲜牛奶", listOf("牛奶", "纯牛奶", "巴氏奶"), FoodCategory.EGG_DAIRY, StorageZone.FRIDGE, "盒", 7, null, 180, 54, 3.0, 3.4, 3.2, "高钙", "巴氏鲜奶冷藏 2-4°C，开封 2 天内喝完"),
      ClassicFoodEntry("yogurt", "酸奶", listOf("原味酸奶", "希腊酸奶"), FoodCategory.EGG_DAIRY, StorageZone.FRIDGE, "杯", 14, null, null, 72, 2.5, 9.3, 2.7, "益生菌", "全程冷藏避免温度骤变"),
      ClassicFoodEntry("cheese", "芝士片", listOf("奶酪", "马苏里拉"), FoodCategory.EGG_DAIRY, StorageZone.FRIDGE, "包", 30, 120, null, 328, 22.0, 3.5, 25.0, "高钙高蛋白", "开封后密封防串味风干"),
      ClassicFoodEntry("butter", "黄油", listOf("牛油"), FoodCategory.EGG_DAIRY, StorageZone.FRIDGE, "块", 60, 180, null, 717, 0.9, 0.1, 81.1, "烘焙油脂", "切小块冷冻随取随用"),

      // --- 肉禽 ---
      ClassicFoodEntry("chicken_breast", "鸡胸肉", listOf("鸡胸", "鸡肉"), FoodCategory.MEAT, StorageZone.FREEZER, "块", 2, 90, null, 133, 19.4, 2.5, 5.0, "高蛋白低脂", "分装保鲜袋压平冷冻，解冻更快"),
      ClassicFoodEntry("chicken_wing", "鸡翅", listOf("鸡中翅", "鸡翅根"), FoodCategory.MEAT, StorageZone.FREEZER, "个", 2, 120, null, 194, 17.4, 0.0, 11.8, "高蛋白", "冷冻前可先划刀更易入味"),
      ClassicFoodEntry("beef", "牛肉", listOf("肥牛", "牛腩", "牛腱", "牛排"), FoodCategory.MEAT, StorageZone.FREEZER, "g", 3, 120, null, 125, 20.2, 1.2, 4.2, "高蛋白补铁", "冷鲜冷藏最多 3 天，长期分份冷冻"),
      ClassicFoodEntry("pork", "猪肉", listOf("五花肉", "里脊", "排骨", "肉馅"), FoodCategory.MEAT, StorageZone.FREEZER, "g", 2, 90, null, 143, 20.3, 1.5, 6.2, "高蛋白", "肉馅建议压扁划线冷冻，方便掰取"),
      ClassicFoodEntry("bacon", "培根", listOf("火腿", "午餐肉"), FoodCategory.MEAT, StorageZone.FRIDGE, "包", 14, 90, null, 390, 15.0, 2.0, 36.0, "风味肉品", "开封后尽快食用或冷冻保存"),

      // --- 水产 ---
      ClassicFoodEntry("shrimp", "鲜虾", listOf("虾仁", "基围虾", "大虾"), FoodCategory.SEAFOOD, StorageZone.FREEZER, "g", 1, 90, null, 93, 18.6, 2.8, 0.8, "高蛋白低脂", "去头挑线加水冷冻可防干裂"),
      ClassicFoodEntry("salmon", "三文鱼", listOf("鲑鱼"), FoodCategory.SEAFOOD, StorageZone.FREEZER, "块", 2, 60, null, 208, 20.4, 0.0, 13.4, "Omega-3", "厨房纸吸干表面水分后密封冷藏"),
      ClassicFoodEntry("fish", "鲈鱼", listOf("鳕鱼", "鱼片", "黄花鱼"), FoodCategory.SEAFOOD, StorageZone.FREEZER, "条", 1, 90, null, 105, 18.6, 0.0, 3.4, "优质蛋白", "鲜鱼当天烹饪最鲜嫩"),

      // --- 豆制品 ---
      ClassicFoodEntry("tofu", "嫩豆腐", listOf("豆腐", "老豆腐", "北豆腐"), FoodCategory.TOFU, StorageZone.FRIDGE, "盒", 3, 60, null, 81, 8.1, 4.2, 3.7, "植物蛋白", "未吃完可浸入凉白开冷藏，每日换水"),
      ClassicFoodEntry("tofu_skin", "豆皮", listOf("千张", "腐竹"), FoodCategory.TOFU, StorageZone.FRIDGE, "张", 5, 90, 180, 244, 24.5, 9.8, 12.6, "高植物蛋白", "干腐竹常温密封避潮保存"),

      // --- 蔬菜 ---
      ClassicFoodEntry("spinach", "菠菜", listOf("青菜", "油麦菜", "生菜"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "把", 3, null, null, 28, 2.6, 4.5, 0.3, "富含铁/叶酸", "厨房纸包裹后装袋，竖立冷藏保鲜"),
      ClassicFoodEntry("broccoli", "西兰花", listOf("菜花", "花菜"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "颗", 5, 90, null, 34, 4.1, 4.3, 0.6, "高维C高纤", "焯水 1 分钟晾凉可冷冻长期存"),
      ClassicFoodEntry("tomato", "番茄", listOf("西红柿", "圣女果"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "个", 7, 60, 5, 19, 0.9, 4.0, 0.2, "番茄红素", "未熟常温催熟，熟透放冷藏"),
      ClassicFoodEntry("cucumber", "黄瓜", listOf("小黄瓜"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "根", 5, null, null, 16, 0.8, 2.9, 0.2, "补水低卡", "擦干表面水分防冻伤发软"),
      ClassicFoodEntry("potato", "土豆", listOf("马铃薯"), FoodCategory.VEGETABLE, StorageZone.PANTRY, "个", 30, null, 45, 81, 2.0, 17.8, 0.2, "高钾饱腹", "避光常温通风保存，发芽需切除"),
      ClassicFoodEntry("carrot", "胡萝卜", listOf("红萝卜"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "根", 21, 90, 10, 39, 1.0, 8.8, 0.2, "β-胡萝卜素", "去缨装保鲜袋冷藏不易糠心"),
      ClassicFoodEntry("onion", "洋葱", listOf("紫洋葱"), FoodCategory.VEGETABLE, StorageZone.PANTRY, "个", 45, 90, 45, 40, 1.1, 9.0, 0.2, "低卡调味", "整颗通风避光存，切开需保鲜膜包紧"),
      ClassicFoodEntry("cabbage", "卷心菜", listOf("包菜", "大白菜"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "颗", 10, null, 5, 24, 1.5, 4.6, 0.2, "高纤低卡", "外层叶片保护内芯，保鲜膜包好冷藏"),
      ClassicFoodEntry("mushroom", "香菇", listOf("金针菇", "口蘑", "菌菇"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "盒", 5, 60, 180, 26, 2.2, 5.2, 0.3, "膳食纤维", "忌水洗后冷藏，用纸袋吸收湿气"),
      ClassicFoodEntry("bell_pepper", "彩椒", listOf("青椒", "甜椒"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "个", 7, 90, null, 25, 1.0, 5.4, 0.2, "超高维C", "干爽装袋冷藏可保持脆甜"),
      ClassicFoodEntry("corn", "玉米", listOf("甜玉米", "糯玉米"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "根", 5, 180, 3, 112, 4.0, 22.8, 1.2, "粗粮高纤", "留两层外衣冷藏或煮熟冷冻"),
      ClassicFoodEntry("garlic", "大蒜", listOf("蒜头", "蒜"), FoodCategory.VEGETABLE, StorageZone.PANTRY, "头", 60, 120, 90, 128, 4.5, 27.6, 0.2, "天然抗菌", "常温干燥挂放避免受潮发芽"),
      ClassicFoodEntry("ginger", "生姜", listOf("姜"), FoodCategory.VEGETABLE, StorageZone.PANTRY, "块", 21, 180, 30, 41, 1.3, 10.3, 0.2, "暖胃调味", "用厨房纸包裹放阴凉处或冷冻"),
      ClassicFoodEntry("scallion", "小葱", listOf("香葱", "大葱"), FoodCategory.VEGETABLE, StorageZone.FRIDGE, "把", 5, 90, null, 30, 1.7, 6.5, 0.3, "提香菜品", "洗净晾干切葱花冷冻随取随用"),

      // --- 水果 ---
      ClassicFoodEntry("apple", "苹果", listOf("红富士"), FoodCategory.FRUIT, StorageZone.FRIDGE, "个", 30, null, 14, 53, 0.3, 13.7, 0.2, "果胶纤维", "冷藏口感更脆，避免和香蕉同放"),
      ClassicFoodEntry("banana", "香蕉", listOf("芭蕉"), FoodCategory.FRUIT, StorageZone.PANTRY, "根", 5, 60, 5, 93, 1.4, 22.0, 0.2, "高钾能量", "常温吊挂防压黑，熟透可剥皮冷冻"),
      ClassicFoodEntry("orange", "橙子", listOf("脐橙", "橘子", "砂糖橘"), FoodCategory.FRUIT, StorageZone.FRIDGE, "个", 21, null, 10, 48, 0.8, 11.1, 0.2, "高维C", "表面干燥单颗存放防止串腐"),
      ClassicFoodEntry("blueberry", "蓝莓", listOf("草莓", "浆果"), FoodCategory.FRUIT, StorageZone.FRIDGE, "盒", 4, 120, null, 57, 0.7, 14.5, 0.3, "花青素", "吃多少洗多少，冷藏垫干纸巾"),
      ClassicFoodEntry("lemon", "柠檬", listOf("青柠"), FoodCategory.FRUIT, StorageZone.FRIDGE, "个", 21, 120, 7, 37, 1.1, 6.2, 1.2, "高维C提味", "切开后保鲜膜裹紧，也可切片冷冻"),

      // --- 主食粮油 ---
      ClassicFoodEntry("rice", "大米", listOf("五常大米", "香米"), FoodCategory.STAPLE, StorageZone.PANTRY, "kg", 365, null, 180, 346, 7.9, 77.2, 0.9, "主食碳水", "密封避潮，夏季放一瓣大蒜防虫"),
      ClassicFoodEntry("noodle", "挂面", listOf("面条", "意面", "拉面"), FoodCategory.STAPLE, StorageZone.PANTRY, "袋", 365, 90, 270, 348, 10.5, 74.0, 1.2, "碳水能量", "开封后扎紧袋口防受潮"),
      ClassicFoodEntry("oat", "燕麦片", listOf("即食燕麦"), FoodCategory.STAPLE, StorageZone.PANTRY, "袋", 365, null, 240, 377, 13.0, 66.0, 6.7, "低GI高纤", "密封罐避光保存"),
      ClassicFoodEntry("bread", "全麦吐司", listOf("面包", "吐司"), FoodCategory.STAPLE, StorageZone.PANTRY, "袋", 7, 60, 4, 246, 8.5, 48.0, 2.5, "快手早餐", "短期常温，3 天吃不完建议切片冷冻"),
      ClassicFoodEntry("dumpling", "速冻水饺", listOf("饺子", "馄饨", "汤圆"), FoodCategory.STAPLE, StorageZone.FREEZER, "袋", 2, 180, null, 230, 7.5, 32.0, 8.0, "快手主食", "全程 -18°C 冷冻，防解冻黏连"),

      // --- 调味干货 ---
      ClassicFoodEntry("soy_sauce", "生抽", listOf("酱油", "老抽"), FoodCategory.CONDIMENT, StorageZone.CONDIMENT, "瓶", 180, null, 365, 58, 5.6, 8.6, 0.1, "基础调味", "避光拧紧瓶盖，减盐款开封后冷藏"),
      ClassicFoodEntry("oyster_sauce", "蚝油", listOf("蚝油酱"), FoodCategory.CONDIMENT, StorageZone.FRIDGE, "瓶", 180, null, 365, 114, 4.9, 23.0, 0.3, "提鲜调味", "开封后务必放冷藏保存"),
      ClassicFoodEntry("cooking_oil", "食用油", listOf("花生油", "橄榄油", "菜籽油"), FoodCategory.CONDIMENT, StorageZone.CONDIMENT, "瓶", 365, null, 365, 899, 0.0, 0.0, 99.9, "烹饪油脂", "远离灶台热源，避光密封"),
      ClassicFoodEntry("black_pepper", "黑胡椒", listOf("白胡椒", "孜然粉"), FoodCategory.CONDIMENT, StorageZone.CONDIMENT, "瓶", 365, null, 365, 251, 10.4, 64.0, 3.3, "香料提味", "干燥密封避免受潮结块"),
    )

  fun findMatch(rawName: String): ClassicFoodEntry? {
    val clean = rawName.trim().lowercase(Locale.ROOT)
    if (clean.isEmpty()) return null
    entries.firstOrNull { entry ->
      entry.name.lowercase(Locale.ROOT) == clean ||
        entry.aliases.any { it.lowercase(Locale.ROOT) == clean }
    }?.let { return it }
    return entries.firstOrNull { entry ->
      clean.contains(entry.name.lowercase(Locale.ROOT)) ||
        entry.name.lowercase(Locale.ROOT).contains(clean) ||
        entry.aliases.any { alias ->
          val a = alias.lowercase(Locale.ROOT)
          clean.contains(a) || a.contains(clean)
        }
    }
  }

  fun search(query: String): List<ClassicFoodEntry> {
    val clean = query.trim().lowercase(Locale.ROOT)
    if (clean.isEmpty()) return entries
    return entries.filter { entry ->
      entry.name.lowercase(Locale.ROOT).contains(clean) ||
        entry.category.label.contains(clean) ||
        entry.nutritionTag.lowercase(Locale.ROOT).contains(clean) ||
        entry.aliases.any { it.lowercase(Locale.ROOT).contains(clean) }
    }
  }
}
