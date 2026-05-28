package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Dao
interface LinkDao {
    @Query("SELECT * FROM links ORDER BY timestamp DESC")
    fun getAllLinks(): Flow<List<Link>>

    @Query("SELECT * FROM links")
    suspend fun getAllLinksDirectly(): List<Link>

    @Query("SELECT * FROM links WHERE categoryId = :categoryId ORDER BY timestamp DESC")
    fun getLinksByCategory(categoryId: Int): Flow<List<Link>>
    
    @Query("SELECT * FROM links WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteLinks(): Flow<List<Link>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLink(link: Link)

    @Update
    suspend fun updateLink(link: Link)

    @Delete
    suspend fun deleteLink(link: Link)

    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories")
    suspend fun getAllCategoriesDirectly(): List<Category>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<Category>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinks(links: List<Link>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: LocalUser)

    @Query("SELECT * FROM local_users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): LocalUser?

    @Update
    suspend fun updateUser(user: LocalUser)

    @Delete
    suspend fun deleteUser(user: LocalUser)

    @Delete
    suspend fun deleteCategory(category: Category)

    @Query("DELETE FROM links")
    suspend fun deleteAllLinks()
}
