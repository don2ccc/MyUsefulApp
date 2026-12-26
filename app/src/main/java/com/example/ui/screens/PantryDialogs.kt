package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.CarePhotoStorage
import com.example.data.ClassicFoodEntry
import com.example.data.FamilyRecipeEntity
import com.example.data.FoodCatalog
import com.example.data.FoodCategory
import com.example.data.PantryItemEntity
import com.example.data.PantryMath
import com.example.data.PantryPhotoStorage
import com.example.data.RecipeCategory
import com.example.data.RecipeMatchResult
import com.example.data.StorageZone
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileChip
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantryItemEditorDialog(
  initialItem: PantryItemEntity?,
  initialCatalogEntry: ClassicFoodEntry? = null,
  onDismiss: () -> Unit,
  onSave: (PantryItemEntity) -> Unit,
  onDelete: ((Long) -> Unit)? = null,
) {
  val palette = LocalPodPalette.current

  var name by remember(initialItem, initialCatalogEntry) {
    mutableStateOf(initialItem?.name ?: initialCatalogEntry?.name ?: "")
  }
  var category by remember(initialItem, initialCatalogEntry) {
    mutableStateOf(initialItem?.category ?: initialCatalogEntry?.category ?: FoodCategory.VEGETABLE)
  }
  var zone by remember(initialItem, initialCatalogEntry) {
    mutableStateOf(initialItem?.storageZone ?: initialCatalogEntry?.defaultZone ?: StorageZone.FRIDGE)
  }
  var quantityText by remember(initialItem) {
    val raw = initialItem?.quantity ?: 1.0
    val formatted = if (raw % 1.0 == 0.0) raw.toLong().toString() else raw.toString()
    mutableStateOf(formatted)
  }
  var unit by remember(initialItem, initialCatalogEntry) {
    mutableStateOf(initialItem?.unit ?: initialCatalogEntry?.defaultUnit ?: "份")
  }
  var shelfLifeDays by remember(initialItem, initialCatalogEntry) {
    mutableIntStateOf(
      initialItem?.shelfLifeDays
        ?: initialCatalogEntry?.shelfLifeForZone(initialCatalogEntry.defaultZone)
        ?: 7,
    )
  }
  var notes by remember(initialItem, initialCatalogEntry) {
    mutableStateOf(initialItem?.notes ?: initialCatalogEntry?.storageTip ?: "")
  }
  var matchedCatalog by remember(initialItem, initialCatalogEntry) {
    mutableStateOf(
      initialCatalogEntry
        ?: initialItem?.catalogKey?.let { key -> FoodCatalog.entries.firstOrNull { it.key == key } }
        ?: initialItem?.name?.let { FoodCatalog.findMatch(it) },
    )
  }

  val catalogSuggestions =
    remember(name) {
      if (initialItem != null) emptyList()
      else FoodCatalog.search(name).take(10)
    }

  val applyCatalogEntry: (ClassicFoodEntry) -> Unit = { entry ->
    matchedCatalog = entry
    name = entry.name
    category = entry.category
    zone = entry.defaultZone
    unit = entry.defaultUnit
    shelfLifeDays = entry.shelfLifeForZone(entry.defaultZone)
    if (notes.isBlank()) notes = entry.storageTip
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(palette.lcdSurface)
          .border(1.dp, palette.lcdDivider, RoundedCornerShape(24.dp)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (initialItem == null) "放入食材" else "编辑食材",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
            color = palette.lcdTextPrimary,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = palette.lcdTextSecondary)
          }
        }

        OutlinedTextField(
          value = name,
          onValueChange = { next ->
            name = next
            val auto = FoodCatalog.findMatch(next)
            if (auto != null && initialItem == null && auto.key != matchedCatalog?.key) {
              matchedCatalog = auto
            }
          },
          label = { Text("食材名称") },
          placeholder = { Text("例如：鲜牛奶、鸡蛋、鸡胸肉") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("pantry_name_input"),
        )

        if (initialItem == null && catalogSuggestions.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "经典食材库一键填入",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.lcdTextSecondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(catalogSuggestions, key = { it.key }) { entry ->
                TactileChip(
                  label = entry.name,
                  selected = matchedCatalog?.key == entry.key,
                  onClick = { applyCatalogEntry(entry) },
                )
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("存放区域", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StorageZone.entries.forEach { z ->
              TactileChip(
                label = z.shortLabel,
                selected = zone == z,
                onClick = {
                  zone = z
                  matchedCatalog?.let { c -> shelfLifeDays = c.shelfLifeForZone(z) }
                },
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = quantityText,
            onValueChange = { quantityText = it },
            label = { Text("数量") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = unit,
            onValueChange = { unit = it },
            label = { Text("单位") },
            placeholder = { Text("个/盒/g") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        RecessedInstrumentWell(cornerRadius = 14.dp) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "预计保鲜期",
                fontSize = 11.5.sp,
                color = palette.lcdTextSecondary,
              )
              Text(
                text = "$shelfLifeDays 天",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = palette.lcdTextPrimary,
              )
            }
            IconButton(
              onClick = { shelfLifeDays = (shelfLifeDays - 1).coerceAtLeast(1) },
            ) {
              Icon(Icons.Rounded.Remove, contentDescription = "减少天数", tint = palette.lcdTextPrimary)
            }
            IconButton(
              onClick = { shelfLifeDays = (shelfLifeDays + 1).coerceAtMost(730) },
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "增加天数", tint = palette.lcdTextPrimary)
            }
          }
        }

        matchedCatalog?.let { entry ->
          RecessedInstrumentWell(
            cornerRadius = 14.dp,
            backgroundColor = palette.secondaryContainer.copy(alpha = 0.45f),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Rounded.TipsAndUpdates,
                  contentDescription = null,
                  tint = palette.accentSecondary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = "每 100g 参考营养 · ${entry.nutritionTag}",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.accentSecondary,
                )
              }
              Text(
                text = "${entry.caloriesPer100g} kcal · 蛋白 ${entry.proteinG}g · 碳水 ${entry.carbsG}g · 脂肪 ${entry.fatG}g",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.5.sp,
                color = palette.lcdTextPrimary,
              )
              Text(
                text = entry.storageTip,
                fontSize = 11.5.sp,
                color = palette.lcdTextSecondary,
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("食材分类", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            FoodCategory.entries.forEach { c ->
              TactileChip(
                label = c.label,
                selected = category == c,
                onClick = { category = c },
              )
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("保存备注（可选）") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (initialItem != null && onDelete != null) {
            TextButton(onClick = {
              onDelete(initialItem.id)
              onDismiss()
            }) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.accentDanger)
              Spacer(Modifier.width(4.dp))
              Text("删除", color = palette.accentDanger)
            }
          }
          Spacer(Modifier.weight(1f))
          TactileButton(
            label = if (initialItem == null) "确认放入" else "保存修改",
            enabled = name.isNotBlank(),
            onClick = {
              val qty = quantityText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.0
              val now = System.currentTimeMillis()
              val addedAt = initialItem?.addedAtMillis ?: now
              val expiryAt =
                if (initialItem == null || initialItem.shelfLifeDays != shelfLifeDays) {
                  PantryMath.computeExpiryMillis(addedAt, shelfLifeDays)
                } else {
                  initialItem.expiryAtMillis
                }
              val cat = matchedCatalog
              onSave(
                PantryItemEntity(
                  id = initialItem?.id ?: 0L,
                  name = name.trim(),
                  categoryName = category.name,
                  storageZoneName = zone.name,
                  quantity = qty,
                  unit = unit.trim().ifBlank { "份" },
                  addedAtMillis = addedAt,
                  expiryAtMillis = expiryAt,
                  shelfLifeDays = shelfLifeDays,
                  caloriesPer100g = cat?.caloriesPer100g ?: initialItem?.caloriesPer100g,
                  proteinG = cat?.proteinG ?: initialItem?.proteinG,
                  carbsG = cat?.carbsG ?: initialItem?.carbsG,
                  fatG = cat?.fatG ?: initialItem?.fatG,
                  nutritionTag = cat?.nutritionTag ?: initialItem?.nutritionTag.orEmpty(),
                  notes = notes.trim(),
                  catalogKey = cat?.key ?: initialItem?.catalogKey,
                ),
              )
              onDismiss()
            },
            modifier = Modifier.width(148.dp).testTag("pantry_save_button"),
          )
        }
      }
    }
  }
}

@Composable
fun FoodCatalogDialog(
  onDismiss: () -> Unit,
  onPickToAdd: (ClassicFoodEntry) -> Unit,
) {
  val palette = LocalPodPalette.current
  var query by remember { mutableStateOf("") }
  val filtered = remember(query) { FoodCatalog.search(query) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 28.dp)
          .heightIn(max = 620.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(palette.lcdSurface)
          .border(1.dp, palette.lcdDivider, RoundedCornerShape(24.dp))
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.Kitchen, contentDescription = null, tint = palette.accentPrimary)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "经典食材速查库",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
          Text(
            text = "内置 ${FoodCatalog.entries.size} 种常用食材保鲜期与营养参考",
            fontSize = 11.5.sp,
            color = palette.lcdTextSecondary,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = palette.lcdTextSecondary)
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        placeholder = { Text("搜食材名、分类或营养标签（如 高蛋白）") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filtered, key = { it.key }) { entry ->
          RecessedInstrumentWell(cornerRadius = 14.dp) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = entry.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = palette.lcdTextPrimary,
                  )
                  Text(
                    text = entry.nutritionTag,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accentSecondary,
                    modifier =
                      Modifier.clip(RoundedCornerShape(6.dp))
                        .background(palette.secondaryContainer.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
                val freezerPart = entry.shelfLifeFreezerDays?.let { " · 冷冻 ${it}天" }.orEmpty()
                val pantryPart = entry.shelfLifePantryDays?.let { " · 常温 ${it}天" }.orEmpty()
                Text(
                  text = "冷藏 ${entry.shelfLifeFridgeDays}天$freezerPart$pantryPart",
                  fontSize = 11.5.sp,
                  color = palette.lcdTextSecondary,
                )
                Text(
                  text = "${entry.caloriesPer100g}kcal | 蛋白${entry.proteinG}g 碳水${entry.carbsG}g 脂${entry.fatG}g",
                  fontFamily = JetBrainsMonoFamily,
                  fontSize = 10.5.sp,
                  color = palette.lcdTextSecondary,
                )
              }
              Spacer(Modifier.width(8.dp))
              IconButton(
                onClick = {
                  onPickToAdd(entry)
                  onDismiss()
                },
                modifier =
                  Modifier.clip(CircleShape)
                    .background(palette.accentPrimary),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "放入冰箱", tint = Color.White)
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeEditorDialog(
  initialRecipe: FamilyRecipeEntity?,
  onDismiss: () -> Unit,
  onSave: (FamilyRecipeEntity) -> Unit,
  onDelete: ((Long) -> Unit)? = null,
) {
  val context = LocalContext.current
  val palette = LocalPodPalette.current
  val scope = rememberCoroutineScope()

  var title by remember(initialRecipe) { mutableStateOf(initialRecipe?.title ?: "") }
  var category by remember(initialRecipe) {
    mutableStateOf(initialRecipe?.category ?: RecipeCategory.HOME_COOK)
  }
  var cookMinutes by remember(initialRecipe) { mutableIntStateOf(initialRecipe?.cookMinutes ?: 20) }
  var servings by remember(initialRecipe) { mutableIntStateOf(initialRecipe?.servings ?: 2) }
  var rating by remember(initialRecipe) { mutableIntStateOf(initialRecipe?.rating ?: 5) }
  var ingredientsText by remember(initialRecipe) { mutableStateOf(initialRecipe?.ingredientsText ?: "") }
  var stepsText by remember(initialRecipe) { mutableStateOf(initialRecipe?.stepsText ?: "") }
  var tipsNote by remember(initialRecipe) { mutableStateOf(initialRecipe?.tipsNote ?: "") }
  var photoPath by remember(initialRecipe) { mutableStateOf(initialRecipe?.photoPath) }
  var isFavorite by remember(initialRecipe) { mutableStateOf(initialRecipe?.isFavorite ?: false) }
  var pendingCameraFile by remember { mutableStateOf<File?>(null) }

  val photoBitmap by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
    value = PantryPhotoStorage.decodeRecipeBitmap(photoPath)
  }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        scope.launch {
          val saved = PantryPhotoStorage.saveRecipePhoto(context, uri)
          if (saved != null) {
            photoPath = saved
          }
        }
      }
    }

  val cameraLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
      val file = pendingCameraFile
      if (ok && file != null && file.exists()) {
        scope.launch {
          val saved = PantryPhotoStorage.saveRecipePhoto(context, Uri.fromFile(file))
          CarePhotoStorage.deleteTempFileIfCache(context, file)
          if (saved != null) photoPath = saved
        }
      } else {
        CarePhotoStorage.deleteTempFileIfCache(context, file)
      }
      pendingCameraFile = null
    }

  val launchCamera: () -> Unit = {
    val file = CarePhotoStorage.createTempCameraCaptureFile(context)
    pendingCameraFile = file
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    cameraLauncher.launch(uri)
  }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) launchCamera()
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(palette.lcdSurface)
          .border(1.dp, palette.lcdDivider, RoundedCornerShape(24.dp)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (initialRecipe == null) "记录新菜谱" else "编辑菜谱",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
            color = palette.lcdTextPrimary,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = { isFavorite = !isFavorite }) {
            Icon(
              imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
              contentDescription = "收藏菜谱",
              tint = if (isFavorite) palette.accentDanger else palette.lcdTextSecondary,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = palette.lcdTextSecondary)
          }
        }

        // Photo preview & pickers
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(72.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceRecessed)
                .border(1.dp, palette.lcdDivider, RoundedCornerShape(14.dp)),
          ) {
            val bmp = photoBitmap
            if (bmp != null) {
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "菜品照片",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Icon(
                Icons.Rounded.LocalDining,
                contentDescription = null,
                tint = palette.lcdTextSecondary,
                modifier = Modifier.size(28.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TactileButton(
                label = "拍照",
                icon = Icons.Rounded.PhotoCamera,
                height = 48.dp,
                faceColor = palette.lcdSurface,
                lipColor = palette.lipNeutral,
                contentColor = palette.lcdTextPrimary,
                borderColor = palette.lcdDivider,
                onClick = {
                  val granted =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                      PackageManager.PERMISSION_GRANTED
                  if (granted) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                },
                modifier = Modifier.weight(1f),
              )
              TactileButton(
                label = "相册",
                icon = Icons.Rounded.PhotoLibrary,
                height = 48.dp,
                faceColor = palette.lcdSurface,
                lipColor = palette.lipNeutral,
                contentColor = palette.lcdTextPrimary,
                borderColor = palette.lcdDivider,
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                  )
                },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("菜名") },
          placeholder = { Text("例如：番茄肥牛锅") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("recipe_title_input"),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          RecipeCategory.entries.forEach { cat ->
            TactileChip(
              label = cat.label,
              selected = category == cat,
              onClick = { category = cat },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          RecessedInstrumentWell(cornerRadius = 12.dp, modifier = Modifier.weight(1f)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("约${cookMinutes}分", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary, modifier = Modifier.weight(1f))
              IconButton(onClick = { cookMinutes = (cookMinutes - 5).coerceAtLeast(5) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "减时间", modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { cookMinutes = (cookMinutes + 5).coerceAtMost(240) }) {
                Icon(Icons.Rounded.Add, contentDescription = "加时间", modifier = Modifier.size(18.dp))
              }
            }
          }
          RecessedInstrumentWell(cornerRadius = 12.dp, modifier = Modifier.weight(0.8f)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("${servings}人份", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary, modifier = Modifier.weight(1f))
              IconButton(onClick = { servings = (servings - 1).coerceAtLeast(1) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "减人数", modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { servings = (servings + 1).coerceAtMost(12) }) {
                Icon(Icons.Rounded.Add, contentDescription = "加人数", modifier = Modifier.size(18.dp))
              }
            }
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("合胃口评分", fontSize = 12.sp, color = palette.lcdTextSecondary)
          Spacer(Modifier.width(8.dp))
          (1..5).forEach { star ->
            IconButton(onClick = { rating = star }) {
              Icon(
                imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = "${star}星",
                tint = if (star <= rating) palette.accentWarning else palette.lcdTextSecondary,
              )
            }
          }
        }

        OutlinedTextField(
          value = ingredientsText,
          onValueChange = { ingredientsText = it },
          label = { Text("所需食材（每行或逗号分隔）") },
          placeholder = { Text("番茄 2个\n肥牛 300g\n金针菇 1把") },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = stepsText,
          onValueChange = { stepsText = it },
          label = { Text("做法步骤（每行一步）") },
          placeholder = { Text("番茄切丁炒出沙\n加开水煮开下肥牛\n加生抽蚝油调味出锅") },
          minLines = 3,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = tipsNote,
          onValueChange = { tipsNote = it },
          label = { Text("口味心得 / 下次改进（可选）") },
          placeholder = { Text("少放半勺盐更鲜甜") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (initialRecipe != null && onDelete != null) {
            TextButton(onClick = {
              onDelete(initialRecipe.id)
              onDismiss()
            }) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.accentDanger)
              Spacer(Modifier.width(4.dp))
              Text("删除", color = palette.accentDanger)
            }
          }
          Spacer(Modifier.weight(1f))
          TactileButton(
            label = if (initialRecipe == null) "收入菜谱本" else "保存菜谱",
            enabled = title.isNotBlank(),
            onClick = {
              onSave(
                FamilyRecipeEntity(
                  id = initialRecipe?.id ?: 0L,
                  title = title.trim(),
                  categoryName = category.name,
                  ingredientsText = ingredientsText.trim(),
                  stepsText = stepsText.trim(),
                  cookMinutes = cookMinutes,
                  servings = servings,
                  rating = rating,
                  tipsNote = tipsNote.trim(),
                  isFavorite = isFavorite,
                  photoPath = photoPath,
                  cookCount = initialRecipe?.cookCount ?: 0,
                  lastCookedAtMillis = initialRecipe?.lastCookedAtMillis,
                  createdAtMillis = initialRecipe?.createdAtMillis ?: System.currentTimeMillis(),
                ),
              )
              onDismiss()
            },
            modifier = Modifier.width(148.dp).testTag("recipe_save_button"),
          )
        }
      }
    }
  }
}

@Composable
fun RecipeDetailDialog(
  recipe: FamilyRecipeEntity,
  match: RecipeMatchResult,
  onDismiss: () -> Unit,
  onEdit: () -> Unit,
  onMarkCooked: () -> Unit,
  onToggleFavorite: () -> Unit,
  onAskAi: (String) -> Unit,
) {
  val palette = LocalPodPalette.current
  val photoBitmap by produceState<Bitmap?>(initialValue = null, key1 = recipe.photoPath) {
    value = PantryPhotoStorage.decodeRecipeBitmap(recipe.photoPath)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 24.dp)
          .heightIn(max = 680.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(palette.lcdSurface)
          .border(1.dp, palette.lcdDivider, RoundedCornerShape(24.dp)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = recipe.title,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "${recipe.category.label} · 约 ${recipe.cookMinutes} 分钟 · ${recipe.servings} 人份 · 已做 ${recipe.cookCount} 次",
              fontSize = 11.5.sp,
              color = palette.lcdTextSecondary,
            )
          }
          IconButton(onClick = onToggleFavorite) {
            Icon(
              imageVector = if (recipe.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
              contentDescription = "收藏",
              tint = if (recipe.isFavorite) palette.accentDanger else palette.lcdTextSecondary,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = palette.lcdTextSecondary)
          }
        }

        photoBitmap?.let { bmp ->
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = recipe.title,
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, palette.lcdDivider, RoundedCornerShape(16.dp)),
          )
        }

        // Ingredients matching section
        val ingredients = recipe.ingredientLines()
        if (ingredients.isNotEmpty()) {
          RecessedInstrumentWell(cornerRadius = 14.dp) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "食材核对",
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                  color = palette.lcdTextPrimary,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = if (match.isAllReady) "冰箱齐全" else "冰箱已有 ${match.matchedCount}/${match.totalCount}",
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (match.isAllReady) palette.accentPositive else palette.accentWarning,
                )
              }
              ingredients.forEach { line ->
                val isInFridge = match.matchedIngredients.contains(line)
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector =
                      if (isInFridge) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isInFridge) palette.accentPositive else palette.lcdTextSecondary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = line,
                    fontSize = 13.sp,
                    color = if (isInFridge) palette.lcdTextPrimary else palette.lcdTextSecondary,
                  )
                  if (isInFridge) {
                    Text("有货", fontSize = 10.sp, color = palette.accentPositive, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        }

        // Steps section
        val steps = recipe.stepLines()
        if (steps.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("做法步骤", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.lcdTextPrimary)
            steps.forEachIndexed { idx, step ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.size(22.dp)
                      .clip(CircleShape)
                      .background(palette.accentPrimary),
                ) {
                  Text(
                    text = "${idx + 1}",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text = step,
                  fontSize = 13.5.sp,
                  lineHeight = 20.sp,
                  color = palette.lcdTextPrimary,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        if (recipe.tipsNote.isNotBlank()) {
          RecessedInstrumentWell(
            cornerRadius = 14.dp,
            backgroundColor = palette.tertiaryContainer.copy(alpha = 0.55f),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                Icons.Rounded.TipsAndUpdates,
                contentDescription = null,
                tint = palette.accentWarning,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = recipe.tipsNote,
                fontSize = 12.5.sp,
                color = palette.lcdTextPrimary,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      HorizontalDivider(color = palette.lcdDivider)
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TactileButton(
          label = "编辑",
          icon = Icons.Rounded.Edit,
          faceColor = palette.lcdSurface,
          lipColor = palette.lipNeutral,
          contentColor = palette.lcdTextPrimary,
          borderColor = palette.lcdDivider,
          onClick = {
            onDismiss()
            onEdit()
          },
          modifier = Modifier.weight(0.85f),
        )
        TactileButton(
          label = "问 AI",
          icon = Icons.Rounded.AutoAwesome,
          faceColor = palette.limeAccent,
          lipColor = palette.limeLip,
          contentColor = palette.limeOnColor,
          onClick = {
            onDismiss()
            onAskAi("结合我现在的冰箱库存，帮我看看「${recipe.title}」还缺什么，或有什么更好吃/替代的做法？")
          },
          modifier = Modifier.weight(0.9f),
        )
        TactileButton(
          label = "做一次+1",
          icon = Icons.Rounded.Schedule,
          onClick = {
            onMarkCooked()
            onDismiss()
          },
          modifier = Modifier.weight(1.15f),
        )
      }
    }
  }
}
