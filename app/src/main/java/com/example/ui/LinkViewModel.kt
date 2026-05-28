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
    val imageUrl: String?,
    val fullTextContent: String? = null
)

class LinkViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: LinkRepository
    private val sharedPrefs = application.getSharedPreferences("linksaver_prefs", android.content.Context.MODE_PRIVATE)
    
    val allLinks: StateFlow<List<Link>>
    val allCategories: StateFlow<List<Category>>
    val favoriteLinks: StateFlow<List<Link>>
    
    val currentUser = kotlinx.coroutines.flow.MutableStateFlow<com.example.data.LocalUser?>(null)
    val isNetworkAvailable = kotlinx.coroutines.flow.MutableStateFlow(true)
    val syncStatus = kotlinx.coroutines.flow.MutableStateFlow("idle") // "idle", "syncing", "success", "failed", "pending_reconnect"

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
        
        val savedEmail = sharedPrefs.getString("logged_in_user_email", null)
        if (savedEmail != null) {
            viewModelScope.launch {
                val user = repository.getUserByEmail(savedEmail)
                currentUser.value = user
                if (user != null && user.isBackupOnlineEnabled) {
                    triggerAutoSync()
                }
            }
        }

        val connectivityManager = application.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        try {
            val request = android.net.NetworkRequest.Builder()
                .addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(request, object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    isNetworkAvailable.value = true
                    if (syncStatus.value == "failed" || syncStatus.value == "pending_reconnect") {
                        triggerAutoSync()
                    }
                }
                override fun onLost(network: android.net.Network) {
                    isNetworkAvailable.value = false
                }
            })
            
            val activeNetwork = connectivityManager.activeNetwork
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
            isNetworkAvailable.value = capabilities?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        viewModelScope.launch {
            val categories = repository.allCategories.first()
            if (categories.isEmpty()) {
                populateDatabaseSafely(linkDao)
            }
        }
    }

    private suspend fun populateDatabaseSafely(dao: com.example.data.LinkDao) {
        val categories = listOf(
            Category(name = "Technologie", colorHex = "#7A87B0"),
            Category(name = "Science", colorHex = "#9A8CB3"),
            Category(name = "Design", colorHex = "#BD8E96"),
            Category(name = "Divertissement", colorHex = "#C7AF84"),
            Category(name = "Développement", colorHex = "#6C8BB0"),
            Category(name = "Finance", colorHex = "#7EA18F"),
            Category(name = "Voyage", colorHex = "#C78A69"),
            Category(name = "Santé", colorHex = "#819991"),
            Category(name = "Cuisine", colorHex = "#C09F8F"),
            Category(name = "Sport", colorHex = "#7B92A2")
        )
        
        dao.insertCategories(categories)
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
        if (currentUser.value?.isBackupOnlineEnabled == true) {
            launch(Dispatchers.IO) {
                com.example.ui.CloudSync.deleteLinkFromCloud(link.id)
            }
        }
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
        if (currentUser.value?.isBackupOnlineEnabled == true) {
            launch(Dispatchers.IO) {
                com.example.ui.CloudSync.deleteCategoryFromCloud(category.id)
            }
        }
    }

    fun deleteAllLinks() = viewModelScope.launch {
        repository.deleteAllLinks()
        if (currentUser.value?.isBackupOnlineEnabled == true) {
            launch(Dispatchers.IO) {
                com.example.ui.CloudSync.deleteAllLinksFromCloud()
            }
        }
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
            
            val fullText = document.body()?.text()?.take(8000) ?: ""

            LinkMetadata(
                title = title.takeIf { it.isNotBlank() } ?: validUrl,
                description = description,
                imageUrl = imageUrl,
                fullTextContent = fullText
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun registerUser(email: String, name: String, passwordHash: String, isBackupEnabled: Boolean): Boolean {
        val existing = repository.getUserByEmail(email)
        if (existing != null) return false
        val newUser = com.example.data.LocalUser(email, name, passwordHash, isBackupEnabled)
        repository.insertUser(newUser)
        currentUser.value = newUser
        sharedPrefs.edit().putString("logged_in_user_email", email).apply()
        if (isBackupEnabled) {
            triggerAutoSync()
        }
        return true
    }

    suspend fun loginUser(email: String, passwordHash: String): Boolean {
        val user = repository.getUserByEmail(email)
        if (user != null && user.passwordHash == passwordHash) {
            currentUser.value = user
            sharedPrefs.edit().putString("logged_in_user_email", email).apply()
            if (user.isBackupOnlineEnabled) {
                triggerAutoSync()
            }
            return true
        }
        return false
    }

    fun logoutUser() {
        currentUser.value = null
        sharedPrefs.edit().remove("logged_in_user_email").apply()
        syncStatus.value = "idle"
    }

    fun toggleBackupOnline(enabled: Boolean) = viewModelScope.launch {
        val current = currentUser.value
        if (current != null) {
            val updated = current.copy(isBackupOnlineEnabled = enabled)
            repository.updateUser(updated)
            currentUser.value = updated
            if (enabled) {
                triggerAutoSync()
            }
        }
    }

    fun triggerAutoSync() {
        val user = currentUser.value
        if (user != null && user.isBackupOnlineEnabled) {
            syncStatus.value = "syncing"
            if (!isNetworkAvailable.value) {
                syncStatus.value = "pending_reconnect"
                return
            }
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val isAuthenticated = com.example.ui.CloudSync.authenticate(getApplication())
                    if (isAuthenticated) {
                        val linkDao = AppDatabase.getDatabase(getApplication()).linkDao()
                        com.example.ui.CloudSync.performSync(linkDao)
                        syncStatus.value = "success"
                    } else {
                        syncStatus.value = "failed"
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    syncStatus.value = "failed"
                }
            }
        }
    }

    fun syncWithCloud(context: android.content.Context, onResult: (Boolean, String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        try {
            syncStatus.value = "syncing"
            if (!isNetworkAvailable.value) {
                syncStatus.value = "pending_reconnect"
                withContext(Dispatchers.Main) {
                    onResult(false, "Hors connexion - Synchronisation planifiée lors de la reconnexion.")
                }
                return@launch
            }
            val isAuthenticated = com.example.ui.CloudSync.authenticate(context)
            if (isAuthenticated) {
                val linkDao = AppDatabase.getDatabase(getApplication()).linkDao()
                com.example.ui.CloudSync.performSync(linkDao)
                syncStatus.value = "success"
                withContext(Dispatchers.Main) { onResult(true, "Synchronisation cloud (Firebase) réussie !") }
            } else {
                syncStatus.value = "failed"
                withContext(Dispatchers.Main) { onResult(false, "Échec de l'authentification") }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            syncStatus.value = "failed"
            withContext(Dispatchers.Main) { onResult(false, e.message ?: "Erreur de synchronisation") }
        }
    }
}
