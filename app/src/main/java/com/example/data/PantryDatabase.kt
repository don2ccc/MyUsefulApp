package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {
  @Query("SELECT * FROM pantry_items ORDER BY expiryAtMillis ASC, id DESC")
  fun observePantryItems(): Flow<List<PantryItemEntity>>

  @Query("SELECT * FROM pantry_items WHERE id = :itemId LIMIT 1")
  suspend fun getPantryItemById(itemId: Long): PantryItemEntity?

  @Query("SELECT * FROM pantry_items ORDER BY expiryAtMillis ASC, id DESC")
  suspend fun getAllPantryItems(): List<PantryItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPantryItem(item: PantryItemEntity): Long

  @Update
  suspend fun updatePantryItem(item: PantryItemEntity)

  @Query("UPDATE pantry_items SET quantity = :quantity WHERE id = :itemId")
  suspend fun updatePantryQuantity(itemId: Long, quantity: Double)

  @Query("DELETE FROM pantry_items WHERE id = :itemId")
  suspend fun deletePantryItemById(itemId: Long)

  // --- Family Recipes ---

  @Query("SELECT * FROM family_recipes ORDER BY isFavorite DESC, createdAtMillis DESC, id DESC")
  fun observeRecipes(): Flow<List<FamilyRecipeEntity>>

  @Query("SELECT * FROM family_recipes WHERE id = :recipeId LIMIT 1")
  suspend fun getRecipeById(recipeId: Long): FamilyRecipeEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecipe(recipe: FamilyRecipeEntity): Long

  @Update
  suspend fun updateRecipe(recipe: FamilyRecipeEntity)

  @Query("UPDATE family_recipes SET isFavorite = :favorite WHERE id = :recipeId")
  suspend fun setRecipeFavorite(recipeId: Long, favorite: Boolean)

  @Query("UPDATE family_recipes SET cookCount = cookCount + 1, lastCookedAtMillis = :cookedAtMillis WHERE id = :recipeId")
  suspend fun incrementRecipeCookCount(recipeId: Long, cookedAtMillis: Long)

  @Query("DELETE FROM family_recipes WHERE id = :recipeId")
  suspend fun deleteRecipeById(recipeId: Long)
}

@Database(
  entities = [
    PantryItemEntity::class,
    FamilyRecipeEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class PantryDatabase : RoomDatabase() {
  abstract fun pantryDao(): PantryDao

  companion object {
    @Volatile
    private var INSTANCE: PantryDatabase? = null

    fun getInstance(context: Context): PantryDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          PantryDatabase::class.java,
          "marmot_pantry.db",
        ).build().also { INSTANCE = it }
      }
  }
}

class PantryRepository(private val dao: PantryDao) {
  val pantryItemsFlow: Flow<List<PantryItemEntity>> = dao.observePantryItems()
  val recipesFlow: Flow<List<FamilyRecipeEntity>> = dao.observeRecipes()

  suspend fun getAllItems(): List<PantryItemEntity> = dao.getAllPantryItems()

  suspend fun getItemById(itemId: Long): PantryItemEntity? = dao.getPantryItemById(itemId)

  suspend fun savePantryItem(item: PantryItemEntity): Long =
    if (item.id == 0L) {
      dao.insertPantryItem(item)
    } else {
      dao.updatePantryItem(item)
      item.id
    }

  suspend fun adjustQuantity(itemId: Long, delta: Double) {
    val existing = dao.getPantryItemById(itemId) ?: return
    val next = (existing.quantity + delta).coerceAtLeast(0.0)
    if (next <= 0.001) {
      dao.deletePantryItemById(itemId)
    } else {
      dao.updatePantryQuantity(itemId, next)
    }
  }

  suspend fun setQuantity(itemId: Long, quantity: Double) {
    if (quantity <= 0.001) {
      dao.deletePantryItemById(itemId)
    } else {
      dao.updatePantryQuantity(itemId, quantity)
    }
  }

  suspend fun deletePantryItem(itemId: Long) = dao.deletePantryItemById(itemId)

  suspend fun getRecipeById(recipeId: Long): FamilyRecipeEntity? = dao.getRecipeById(recipeId)

  suspend fun saveRecipe(recipe: FamilyRecipeEntity): Long =
    if (recipe.id == 0L) {
      dao.insertRecipe(recipe)
    } else {
      dao.updateRecipe(recipe)
      recipe.id
    }

  suspend fun setRecipeFavorite(recipeId: Long, favorite: Boolean) =
    dao.setRecipeFavorite(recipeId, favorite)

  suspend fun markRecipeCooked(recipeId: Long, cookedAtMillis: Long = System.currentTimeMillis()) =
    dao.incrementRecipeCookCount(recipeId, cookedAtMillis)

  suspend fun deleteRecipe(recipeId: Long) = dao.deleteRecipeById(recipeId)
}
