package com.example.data

import kotlinx.coroutines.flow.Flow

class LinkRepository(private val linkDao: LinkDao) {
    val allLinks: Flow<List<Link>> = linkDao.getAllLinks()
    val allCategories: Flow<List<Category>> = linkDao.getAllCategories()
    val favoriteLinks: Flow<List<Link>> = linkDao.getFavoriteLinks()

    fun getLinksByCategory(categoryId: Int): Flow<List<Link>> = linkDao.getLinksByCategory(categoryId)

    suspend fun insertLink(link: Link) = linkDao.insertLink(link)
    
    suspend fun updateLink(link: Link) = linkDao.updateLink(link)
    
    suspend fun deleteLink(link: Link) = linkDao.deleteLink(link)

    suspend fun insertCategory(category: Category) = linkDao.insertCategory(category)
    
    suspend fun deleteCategory(category: Category) = linkDao.deleteCategory(category)

    suspend fun deleteAllLinks() = linkDao.deleteAllLinks()

    suspend fun insertUser(user: LocalUser) = linkDao.insertUser(user)

    suspend fun getUserByEmail(email: String): LocalUser? = linkDao.getUserByEmail(email)

    suspend fun updateUser(user: LocalUser) = linkDao.updateUser(user)
}
