package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Category
import com.example.data.Link
import com.example.data.LinkRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.jsoup.Jsoup

data class LinkMetadata(
    val title: String,
    val description: String,
    val imageUrl: String?
)

class LinkViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: LinkRepository
    
    val allLinks: StateFlow<List<Link>>
    val allCategories: StateFlow<List<Category>>
    val favoriteLinks: StateFlow<List<Link>>

    init {
        val linkDao = AppDatabase.getDatabase(application).linkDao()
        repository = LinkRepository(linkDao)
        
        allLinks = repository.allLinks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        
        allCategories = repository.allCategories.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        
        favoriteLinks = repository.favoriteLinks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        
        viewModelScope.launch {
            val categories = repository.allCategories.first()
            if (categories.isEmpty()) {
                populateDatabaseSafely(linkDao)
            }
        }
    }

    private suspend fun populateDatabaseSafely(dao: com.example.data.LinkDao) {
        val categories = listOf(
            Category(name = "Technologie", colorHex = "#6366F1"),
            Category(name = "Science", colorHex = "#8B5CF6"),
            Category(name = "Design", colorHex = "#EC4899"),
            Category(name = "Divertissement", colorHex = "#F59E0B"),
            Category(name = "Développement", colorHex = "#3B82F6"),
            Category(name = "Finance", colorHex = "#10B981"),
            Category(name = "Voyage", colorHex = "#EF4444"),
            Category(name = "Santé", colorHex = "#14B8A6"),
            Category(name = "Cuisine", colorHex = "#F97316"),
            Category(name = "Sport", colorHex = "#06B6D4")
        )
        
        val domains = listOf(
            "github.com", "medium.com", "stackoverflow.com", "wikipedia.org", "youtube.com",
            "reddit.com", "ycombinator.com", "theverge.com", "wired.com", "techcrunch.com"
        )

        val now = System.currentTimeMillis()
        val allLinks = mutableListOf<Link>()
        
        val categoryIds = dao.insertCategories(categories)
        
        categories.forEachIndexed { index, cat ->
            val catId = categoryIds[index].toInt()
            
            for (i in 1..10) {
                allLinks.add(
                    Link(
                        url = "https://${domains[i % domains.size]}/${cat.name.lowercase()}/article-${i}",
                        title = "Lien intéressant $i sur ${cat.name}",
                        description = "Ceci est un excellent article avec des informations détaillées concernant ${cat.name}.",
                        categoryId = catId,
                        timestamp = now - ((index * 10 + i) * 86400000L),
                        lastEditedTimestamp = now - ((index * 10 + i) * 86440000L),
                        clickCount = (0..50).random(),
                        lastOpenedTimestamp = if ((1..10).random() > 3) now - ((1..7).random() * 3600000L) else null,
                        isFavorite = (1..10).random() > 8
                    )
                )
            }
        }
        
        dao.insertLinks(allLinks)
    }

    fun insertLink(link: Link) = viewModelScope.launch {
        repository.insertLink(link)
        scheduleReminder(link)
    }

    fun updateLink(link: Link) = viewModelScope.launch {
        repository.updateLink(link)
        scheduleReminder(link)
    }

    fun deleteLink(link: Link) = viewModelScope.launch {
        repository.deleteLink(link)
        cancelReminder(link)
    }

    private fun scheduleReminder(link: Link) {
        if (link.hasReminder && link.dueDate != null) {
            val delay = link.dueDate - System.currentTimeMillis()
            if (delay > 0) {
                val data = androidx.work.Data.Builder()
                    .putString("linkTitle", link.title)
                    .putString("linkUrl", link.url)
                    .putInt("linkId", link.id)
                    .build()
                val workRequest = androidx.work.OneTimeWorkRequestBuilder<com.example.worker.ReminderWorker>()
                    .setInitialDelay(delay, java.util.concurrent.TimeUnit.MILLISECONDS)
                    .setInputData(data)
                    .addTag("reminder_${link.id}")
                    .build()
                androidx.work.WorkManager.getInstance(getApplication())
                    .enqueueUniqueWork(
                        "reminder_${link.id}",
                        androidx.work.ExistingWorkPolicy.REPLACE,
                        workRequest
                    )
            }
        } else {
            cancelReminder(link)
        }
    }

    private fun cancelReminder(link: Link) {
        androidx.work.WorkManager.getInstance(getApplication()).cancelUniqueWork("reminder_${link.id}")
    }

    fun insertCategory(category: Category) = viewModelScope.launch {
        repository.insertCategory(category)
    }

    fun deleteCategory(category: Category) = viewModelScope.launch {
        repository.deleteCategory(category)
    }

    suspend fun fetchMetadata(url: String): LinkMetadata? = withContext(Dispatchers.IO) {
        try {
            var validUrl = url.trim()
            if (!validUrl.startsWith("http://") && !validUrl.startsWith("https://")) {
                validUrl = "https://$validUrl"
            }
            val document = Jsoup.connect(validUrl)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                .timeout(5000)
                .get()
            
            var title = document.title()
            if (title.isBlank()) {
                title = document.select("meta[property=og:title]").attr("content")
            }
            
            var description = document.select("meta[property=og:description]").attr("content")
            if (description.isBlank()) {
                description = document.select("meta[name=description]").attr("content")
            }
            
            var imageUrl: String? = document.select("meta[property=og:image]").attr("content")
            if (imageUrl.isNullOrBlank()) {
                imageUrl = document.select("link[rel=icon]").attr("href")
                if (imageUrl.isNullOrBlank()) {
                    imageUrl = document.select("link[rel=shortcut icon]").attr("href")
                }
                // Resolve relative URLs
                if (!imageUrl.isNullOrBlank() && !imageUrl.startsWith("http")) {
                    imageUrl = java.net.URI(validUrl).resolve(imageUrl).toString()
                } else if (imageUrl.isNullOrBlank()) {
                    imageUrl = null
                }
            }
            
            LinkMetadata(
                title = title.takeIf { it.isNotBlank() } ?: validUrl,
                description = description,
                imageUrl = imageUrl
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun syncWithCloud(context: android.content.Context, onResult: (Boolean, String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        try {
            val isAuthenticated = com.example.ui.CloudSync.authenticate(context)
            if (isAuthenticated) {
                val linkDao = AppDatabase.getDatabase(getApplication()).linkDao()
                com.example.ui.CloudSync.performSync(linkDao)
                withContext(Dispatchers.Main) { onResult(true, "Synchronisation cloud (Firebase) réussie !") }
            } else {
                withContext(Dispatchers.Main) { onResult(false, "Échec de l'authentification") }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            withContext(Dispatchers.Main) { onResult(false, e.message ?: "Erreur de synchronisation") }
        }
    }
}
