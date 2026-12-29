package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClassicFoodEntry
import com.example.data.FamilyRecipeEntity
import com.example.data.FoodCatalog
import com.example.data.FreshnessStatus
import com.example.data.PantryItemEntity
import com.example.data.PantryMath
import com.example.data.PantryPhotoStorage
import com.example.data.RecipeCategory
import com.example.data.RecipeMatchResult
import com.example.data.StorageZone
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileCard
import com.example.ui.components.TactileChip
import com.example.ui.components.TactileIconBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.viewmodel.PantryBranch
import com.example.viewmodel.PantryUiState

@Composable
fun PantryScreen(
  state: PantryUiState,
  onSelectBranch: (PantryBranch) -> Unit,
  onSaveItem: (PantryItemEntity) -> Unit,
  onAdjustQuantity: (Long, Double) -> Unit,
  onDeleteItem: (Long) -> Unit,
  onSaveRecipe: (FamilyRecipeEntity) -> Unit,
  onToggleRecipeFavorite: (Long, Boolean) -> Unit,
  onMarkRecipeCooked: (Long) -> Unit,
  onDeleteRecipe: (Long) -> Unit,
  onOpenAiVoice: (String?) -> Unit,
) {
  val palette = LocalPodPalette.current

  var showItemEditor by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<PantryItemEntity?>(null) }
  var presetCatalogEntry by remember { mutableStateOf<ClassicFoodEntry?>(null) }
  var showCatalogDialog by remember { mutableStateOf(false) }

  var showRecipeEditor by remember { mutableStateOf(false) }
  var editingRecipe by remember { mutableStateOf<FamilyRecipeEntity?>(null) }
  var viewingRecipeId by remember { mutableStateOf<Long?>(null) }

  if (showItemEditor || editingItem != null || presetCatalogEntry != null) {
    PantryItemEditorDialog(
      initialItem = editingItem,
      initialCatalogEntry = presetCatalogEntry,
      onDismiss = {
        showItemEditor = false
        editingItem = null
        presetCatalogEntry = null
      },
      onSave = onSaveItem,
      onDelete = if (editingItem != null) onDeleteItem else null,
    )
  }

  if (showCatalogDialog) {
    FoodCatalogDialog(
      onDismiss = { showCatalogDialog = false },
      onPickToAdd = { entry ->
        editingItem = null
        presetCatalogEntry = entry
      },
    )
  }

  if (showRecipeEditor || editingRecipe != null) {
    RecipeEditorDialog(
      initialRecipe = editingRecipe,
      onDismiss = {
        showRecipeEditor = false
        editingRecipe = null
      },
      onSave = onSaveRecipe,
      onDelete = if (editingRecipe != null) onDeleteRecipe else null,
    )
  }

  viewingRecipeId?.let { id ->
    val recipe = state.recipes.firstOrNull { it.id == id }
    if (recipe != null) {
      val match = remember(recipe, state.items) { PantryMath.matchRecipeWithPantry(recipe, state.items) }
      RecipeDetailDialog(
        recipe = recipe,
        match = match,
        onDismiss = { viewingRecipeId = null },
        onEdit = { editingRecipe = recipe },
        onMarkCooked = { onMarkRecipeCooked(recipe.id) },
        onToggleFavorite = { onToggleRecipeFavorite(recipe.id, !recipe.isFavorite) },
        onAskAi = { prompt -> onOpenAiVoice(prompt) },
      )
    } else {
      viewingRecipeId = null
    }
  }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .padding(horizontal = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Spacer(Modifier.height(2.dp))
    PantryBranchSwitcher(
      activeBranch = state.activeBranch,
      onSelectBranch = onSelectBranch,
    )

    AnimatedContent(
      targetState = state.activeBranch,
      transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
      label = "pantryBranchSwitch",
      modifier = Modifier.weight(1f),
    ) { branch ->
      when (branch) {
        PantryBranch.INVENTORY ->
          PantryInventoryTab(
            items = state.items,
            onOpenAiVoice = { onOpenAiVoice(null) },
            onAskAiMenu = {
              onOpenAiVoice("看看我冰箱里现在有什么食材，尤其是快过期的，结合我的家庭菜谱或营养搭配给我推荐今天吃什么。")
            },
            onOpenAddManual = {
              editingItem = null
              presetCatalogEntry = null
              showItemEditor = true
            },
            onOpenCatalog = { showCatalogDialog = true },
            onEditItem = { editingItem = it },
            onAdjustQuantity = onAdjustQuantity,
            onDeleteItem = onDeleteItem,
          )
        PantryBranch.RECIPES ->
          FamilyRecipesTab(
            recipes = state.recipes,
            pantryItems = state.items,
            onOpenAiVoice = { onOpenAiVoice(null) },
            onOpenAddRecipe = {
              editingRecipe = null
              showRecipeEditor = true
            },
            onOpenRecipe = { viewingRecipeId = it.id },
            onToggleFavorite = { onToggleRecipeFavorite(it.id, !it.isFavorite) },
          )
      }
    }
  }
}

@Composable
private fun PantryBranchSwitcher(
  activeBranch: PantryBranch,
  onSelectBranch: (PantryBranch) -> Unit,
) {
  val palette = LocalPodPalette.current
  RecessedInstrumentWell(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      PantryBranch.entries.forEach { branch ->
        val selected = branch == activeBranch
        val icon = if (branch == PantryBranch.INVENTORY) Icons.Rounded.Kitchen else Icons.Rounded.MenuBook
        val face = if (selected) palette.accentPrimary else Color.Transparent
        val contentColor = if (selected) Color.White else palette.lcdTextSecondary
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(face)
              .clickable { onSelectBranch(branch) }
              .testTag("pantry_branch_${branch.name.lowercase()}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(17.dp))
            Text(
              text = branch.label,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
              color = contentColor,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PantryInventoryTab(
  items: List<PantryItemEntity>,
  onOpenAiVoice: () -> Unit,
  onAskAiMenu: () -> Unit,
  onOpenAddManual: () -> Unit,
  onOpenCatalog: () -> Unit,
  onEditItem: (PantryItemEntity) -> Unit,
  onAdjustQuantity: (Long, Double) -> Unit,
  onDeleteItem: (Long) -> Unit,
) {
  val palette = LocalPodPalette.current
  var selectedZone by remember { mutableStateOf<StorageZone?>(null) }
  var onlyExpiring by remember { mutableStateOf(false) }
  var query by remember { mutableStateOf("") }

  val overview = remember(items) { PantryMath.computeOverview(items) }

  val filteredItems =
    remember(items, selectedZone, onlyExpiring, query) {
      val q = query.trim().lowercase()
      items.filter { item ->
        val zoneOk = selectedZone == null || item.storageZone == selectedZone
        val status = PantryMath.freshnessStatus(item.expiryAtMillis)
        val expiringOk = !onlyExpiring || status != FreshnessStatus.FRESH
        val qOk =
          q.isEmpty() ||
            item.name.lowercase().contains(q) ||
            item.category.label.contains(q) ||
            item.nutritionTag.lowercase().contains(q)
        zoneOk && expiringOk && qOk
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(bottom = 112.dp),
  ) {
    // Voice AI quick bar
    item {
      TactileCard(
        faceColor = palette.limeAccent,
        lipColor = palette.limeLip,
        borderColor = palette.limeLip,
        onClick = onOpenAiVoice,
        modifier = Modifier.fillMaxWidth().testTag("pantry_ai_voice_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          TactileIconBadge(
            icon = Icons.Rounded.Mic,
            faceColor = palette.limeOnColor,
            lipColor = Color.Black,
            iconTint = palette.limeAccent,
            size = 42.dp,
            cornerRadius = 12.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "语音快录 · AI 自动整理",
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
              color = palette.limeOnColor,
            )
            Text(
              text = "直接说“买了两盒牛奶和一把菠菜放冷藏”，一键核对入库",
              fontSize = 11.5.sp,
              color = palette.limeOnColor.copy(alpha = 0.8f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Icon(
            Icons.Rounded.AutoAwesome,
            contentDescription = "唤醒 AI",
            tint = palette.limeOnColor,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    // Overview instrument well
    item {
      TactileCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          RecessedInstrumentWell(cornerRadius = 14.dp) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              PantryStatCell("在库物资", "${overview.totalItems}", palette.accentPrimary)
              PantryStatCell(
                "临期预警",
                "${overview.expiringSoonCount}",
                if (overview.expiringSoonCount > 0) palette.accentWarning else palette.lcdTextSecondary,
              )
              PantryStatCell(
                "已过期",
                "${overview.expiredCount}",
                if (overview.expiredCount > 0) palette.accentDanger else palette.lcdTextSecondary,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            NutritionMiniPill("高蛋白 ${overview.highProteinCount}", palette.accentPrimary, Modifier.weight(1f))
            NutritionMiniPill("果蔬 ${overview.produceCount}", palette.accentPositive, Modifier.weight(1f))
            NutritionMiniPill("主食 ${overview.stapleCount}", palette.accentWarning, Modifier.weight(1f))
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TactileButton(
              label = "手工放入",
              icon = Icons.Rounded.Add,
              onClick = onOpenAddManual,
              modifier = Modifier.weight(1.1f).testTag("pantry_add_manual_btn"),
            )
            TactileButton(
              label = "食材速查",
              icon = Icons.Rounded.Search,
              faceColor = palette.lcdSurface,
              lipColor = palette.lipNeutral,
              contentColor = palette.lcdTextPrimary,
              borderColor = palette.lcdDivider,
              onClick = onOpenCatalog,
              modifier = Modifier.weight(0.95f).testTag("pantry_catalog_btn"),
            )
            TactileButton(
              label = "吃什么",
              icon = Icons.Rounded.AutoAwesome,
              faceColor = palette.secondaryContainer,
              lipColor = palette.secondaryLip,
              contentColor = palette.accentSecondary,
              onClick = onAskAiMenu,
              modifier = Modifier.weight(0.95f).testTag("pantry_ask_menu_btn"),
            )
          }
        }
      }
    }

    // Search & zone filters
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RecessedInstrumentWell(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Rounded.Search,
              contentDescription = null,
              tint = palette.lcdTextSecondary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
              if (query.isEmpty()) {
                Text("搜冰箱里的食材、营养标签…", fontSize = 13.sp, color = palette.lcdTextSecondary)
              }
              BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.lcdTextPrimary, fontSize = 13.5.sp),
                cursorBrush = SolidColor(palette.accentPrimary),
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            TactileChip(
              label = "全部",
              selected = selectedZone == null && !onlyExpiring,
              onClick = {
                selectedZone = null
                onlyExpiring = false
              },
            )
          }
          item {
            TactileChip(
              label = "临期/过期",
              selected = onlyExpiring,
              onClick = { onlyExpiring = !onlyExpiring },
            )
          }
          items(StorageZone.entries) { z ->
            TactileChip(
              label = z.shortLabel,
              selected = selectedZone == z,
              onClick = { selectedZone = if (selectedZone == z) null else z },
            )
          }
        }
      }
    }

    if (filteredItems.isEmpty()) {
      item {
        TactileCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Rounded.Kitchen,
              contentDescription = null,
              tint = palette.lcdTextSecondary,
              modifier = Modifier.size(38.dp),
            )
            Text(
              text = if (items.isEmpty()) "冰箱还是空的" else "没有匹配的食材",
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
              color = palette.lcdTextPrimary,
            )
            Text(
              text =
                if (items.isEmpty()) {
                  "点上方「语音快录」说出刚买的食材，或用「食材速查」内置库一键填入"
                } else {
                  "换个分区或清空搜索试试"
                },
              fontSize = 12.sp,
              color = palette.lcdTextSecondary,
            )
          }
        }
      }
    } else {
      items(filteredItems, key = { it.id }) { item ->
        PantryItemCard(
          item = item,
          onClick = { onEditItem(item) },
          onDecrement = {
            val step = if (item.unit == "g" || item.unit == "ml") 50.0 else 1.0
            onAdjustQuantity(item.id, -step)
          },
          onIncrement = {
            val step = if (item.unit == "g" || item.unit == "ml") 50.0 else 1.0
            onAdjustQuantity(item.id, step)
          },
          onFinish = { onDeleteItem(item.id) },
        )
      }
    }
  }
}

@Composable
private fun PantryItemCard(
  item: PantryItemEntity,
  onClick: () -> Unit,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  onFinish: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val status = PantryMath.freshnessStatus(item.expiryAtMillis)
  val freshText = PantryMath.freshnessLabel(item.expiryAtMillis)
  val statusColor =
    when (status) {
      FreshnessStatus.EXPIRED -> palette.accentDanger
      FreshnessStatus.EXPIRING_SOON -> palette.accentWarning
      FreshnessStatus.FRESH -> palette.accentPositive
    }

  TactileCard(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("pantry_item_card_${item.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(13.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.width(4.dp)
              .height(34.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(statusColor),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = item.name,
              fontWeight = FontWeight.Bold,
              fontSize = 15.5.sp,
              color = palette.lcdTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = item.storageZone.shortLabel,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.lcdTextSecondary,
              modifier =
                Modifier.clip(RoundedCornerShape(6.dp))
                  .background(palette.surfaceRecessed)
                  .padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
          val nutritionPart =
            buildString {
              item.caloriesPer100g?.let { append("${it}kcal/100g") }
              if (item.nutritionTag.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(item.nutritionTag)
              }
            }
          Text(
            text = nutritionPart.ifBlank { item.category.label },
            fontSize = 11.5.sp,
            color = palette.lcdTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        // Freshness badge
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
          modifier =
            Modifier.clip(RoundedCornerShape(999.dp))
              .background(statusColor.copy(alpha = 0.14f))
              .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
          if (status != FreshnessStatus.FRESH) {
            Icon(
              Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = statusColor,
              modifier = Modifier.size(13.dp),
            )
          }
          Text(
            text = freshText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = statusColor,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "到期 ${PantryMath.formatShortDate(item.expiryAtMillis)}",
          fontFamily = JetBrainsMonoFamily,
          fontSize = 11.sp,
          color = palette.lcdTextSecondary,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDecrement) {
          Icon(Icons.Rounded.Remove, contentDescription = "减少数量", tint = palette.lcdTextPrimary, modifier = Modifier.size(18.dp))
        }
        Text(
          text = item.formattedQuantity(),
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 13.5.sp,
          color = palette.lcdTextPrimary,
        )
        IconButton(onClick = onIncrement) {
          Icon(Icons.Rounded.Add, contentDescription = "增加数量", tint = palette.lcdTextPrimary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onFinish) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = "吃完移除", tint = palette.lcdTextSecondary, modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@Composable
private fun FamilyRecipesTab(
  recipes: List<FamilyRecipeEntity>,
  pantryItems: List<PantryItemEntity>,
  onOpenAiVoice: () -> Unit,
  onOpenAddRecipe: () -> Unit,
  onOpenRecipe: (FamilyRecipeEntity) -> Unit,
  onToggleFavorite: (FamilyRecipeEntity) -> Unit,
) {
  val palette = LocalPodPalette.current
  var selectedCategory by remember { mutableStateOf<RecipeCategory?>(null) }
  var onlyFavorite by remember { mutableStateOf(false) }
  var onlyReady by remember { mutableStateOf(false) }
  var query by remember { mutableStateOf("") }

  val matchesById =
    remember(recipes, pantryItems) {
      recipes.associate { it.id to PantryMath.matchRecipeWithPantry(it, pantryItems) }
    }

  val readyCount = remember(matchesById) { matchesById.values.count { it.isAllReady } }
  val favCount = remember(recipes) { recipes.count { it.isFavorite } }
  val totalCooked = remember(recipes) { recipes.sumOf { it.cookCount } }

  val filtered =
    remember(recipes, selectedCategory, onlyFavorite, onlyReady, query, matchesById) {
      val q = query.trim().lowercase()
      recipes.filter { r ->
        val catOk = selectedCategory == null || r.category == selectedCategory
        val favOk = !onlyFavorite || r.isFavorite
        val readyOk = !onlyReady || (matchesById[r.id]?.isAllReady == true)
        val qOk =
          q.isEmpty() ||
            r.title.lowercase().contains(q) ||
            r.ingredientsText.lowercase().contains(q) ||
            r.category.label.contains(q)
        catOk && favOk && readyOk && qOk
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(bottom = 112.dp),
  ) {
    // AI quick recipe capture bar
    item {
      TactileCard(
        faceColor = palette.limeAccent,
        lipColor = palette.limeLip,
        borderColor = palette.limeLip,
        onClick = onOpenAiVoice,
        modifier = Modifier.fillMaxWidth().testTag("recipe_ai_voice_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          TactileIconBadge(
            icon = Icons.Rounded.Mic,
            faceColor = palette.limeOnColor,
            lipColor = Color.Black,
            iconTint = palette.limeAccent,
            size = 42.dp,
            cornerRadius = 12.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "口述做法 · AI 自动生成菜谱",
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
              color = palette.limeOnColor,
            )
            Text(
              text = "刚做出拿手好菜？随口说一遍步骤，自动整理食材与心得",
              fontSize = 11.5.sp,
              color = palette.limeOnColor.copy(alpha = 0.8f),
            )
          }
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.limeOnColor)
        }
      }
    }

    // Overview meter
    item {
      TactileCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          RecessedInstrumentWell(cornerRadius = 14.dp) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              PantryStatCell("拿手菜谱", "${recipes.size}", palette.accentPrimary)
              PantryStatCell("食材齐全", "$readyCount", if (readyCount > 0) palette.accentPositive else palette.lcdTextSecondary)
              PantryStatCell("累计下厨", "$totalCooked", palette.accentWarning)
            }
          }
          TactileButton(
            label = "手工记一道好菜",
            icon = Icons.Rounded.Add,
            onClick = onOpenAddRecipe,
            modifier = Modifier.fillMaxWidth().testTag("recipe_add_manual_btn"),
          )
        }
      }
    }

    // Search & filter chips
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RecessedInstrumentWell(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.lcdTextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
              if (query.isEmpty()) {
                Text("搜菜名或食材（如 番茄）…", fontSize = 13.sp, color = palette.lcdTextSecondary)
              }
              BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.lcdTextPrimary, fontSize = 13.5.sp),
                cursorBrush = SolidColor(palette.accentPrimary),
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            TactileChip(
              label = "全部",
              selected = selectedCategory == null && !onlyFavorite && !onlyReady,
              onClick = {
                selectedCategory = null
                onlyFavorite = false
                onlyReady = false
              },
            )
          }
          item {
            TactileChip(
              label = "冰箱可做",
              selected = onlyReady,
              onClick = { onlyReady = !onlyReady },
            )
          }
          item {
            TactileChip(
              label = "收藏 $favCount",
              selected = onlyFavorite,
              onClick = { onlyFavorite = !onlyFavorite },
            )
          }
          items(RecipeCategory.entries) { c ->
            TactileChip(
              label = c.label,
              selected = selectedCategory == c,
              onClick = { selectedCategory = if (selectedCategory == c) null else c },
            )
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        TactileCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = palette.lcdTextSecondary, modifier = Modifier.size(38.dp))
            Text(
              text = if (recipes.isEmpty()) "家庭菜谱本还是空的" else "没有匹配的菜谱",
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "哪天做出合胃口的好菜，随口告诉 AI 或点上方按钮留下来",
              fontSize = 12.sp,
              color = palette.lcdTextSecondary,
            )
          }
        }
      }
    } else {
      items(filtered, key = { it.id }) { recipe ->
        val match = matchesById[recipe.id] ?: RecipeMatchResult(emptyList(), emptyList(), 0)
        RecipeCard(
          recipe = recipe,
          match = match,
          onClick = { onOpenRecipe(recipe) },
          onToggleFavorite = { onToggleFavorite(recipe) },
        )
      }
    }
  }
}

@Composable
private fun RecipeCard(
  recipe: FamilyRecipeEntity,
  match: RecipeMatchResult,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val photoBitmap by produceState<Bitmap?>(initialValue = null, key1 = recipe.photoPath) {
    value = PantryPhotoStorage.decodeRecipeBitmap(recipe.photoPath)
  }

  TactileCard(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("recipe_card_${recipe.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceRecessed)
            .border(1.dp, palette.lcdDivider, RoundedCornerShape(14.dp)),
      ) {
        val bmp = photoBitmap
        if (bmp != null) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = recipe.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            Icons.Rounded.LocalDining,
            contentDescription = null,
            tint = palette.accentPrimary,
            modifier = Modifier.size(26.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = recipe.title,
          fontWeight = FontWeight.Bold,
          fontSize = 15.5.sp,
          color = palette.lcdTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "${recipe.category.label} · ${recipe.cookMinutes}分",
            fontSize = 11.5.sp,
            color = palette.lcdTextSecondary,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = palette.accentWarning, modifier = Modifier.size(13.dp))
            Text(
              text = "${recipe.rating}",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = palette.lcdTextPrimary,
            )
          }
        }
        if (match.totalCount > 0) {
          val readyColor = if (match.isAllReady) palette.accentPositive else palette.accentPrimary
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (match.isAllReady) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = readyColor, modifier = Modifier.size(13.dp))
            }
            Text(
              text = if (match.isAllReady) "冰箱食材齐全 · 可做" else "冰箱已有 ${match.matchedCount}/${match.totalCount}",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = readyColor,
            )
          }
        }
      }

      IconButton(onClick = onToggleFavorite) {
        Icon(
          imageVector = if (recipe.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          contentDescription = "收藏",
          tint = if (recipe.isFavorite) palette.accentDanger else palette.lcdTextSecondary,
        )
      }
    }
  }
}

@Composable
private fun PantryStatCell(label: String, value: String, color: Color) {
  val palette = LocalPodPalette.current
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = TabularDisplayStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),
      color = color,
    )
    Text(
      text = label,
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
      color = palette.lcdTextSecondary,
    )
  }
}

@Composable
private fun NutritionMiniPill(text: String, color: Color, modifier: Modifier = Modifier) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .background(color.copy(alpha = 0.11f))
        .padding(horizontal = 8.dp, vertical = 5.dp),
  ) {
    Text(
      text = text,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = color,
      maxLines = 1,
    )
  }
}
