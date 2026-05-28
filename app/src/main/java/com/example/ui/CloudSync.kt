package com.example.ui

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.example.BuildConfig
import com.example.data.LinkDao
import com.example.data.Link
import com.example.data.Category
import kotlinx.coroutines.tasks.await

object CloudSync {

    suspend fun authenticate(context: Context): Boolean {
        val auth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
        if (auth == null) return false
        
        if (auth.currentUser != null) return true // Already authenticated

        if (BuildConfig.GOOGLE_CLIENT_ID == "your_google_web_client_id_here") {
            throw Exception("Veuillez configurer GOOGLE_CLIENT_ID dans les Secrets")
        }

        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(BuildConfig.GOOGLE_CLIENT_ID)
            .setAutoSelectEnabled(false)
            .build()
            
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
            
        try {
            val result = credentialManager.getCredential(context as Activity, request)
            val credential = result.credential
            
            if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken
                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                auth.signInWithCredential(firebaseCredential).await()
                return true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
        return false
    }

    suspend fun performSync(dao: LinkDao) {
        val auth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
        val user = auth?.currentUser ?: throw Exception("Utilisateur non connecté")
        
        val db = FirebaseFirestore.getInstance()
        val userDoc = db.collection("users").document(user.uid)
        
        // 1. Push local links that might be missing or updated
        val localLinks = dao.getAllLinksDirectly() // We need a suspend List<Link> method
        val localCategories = dao.getAllCategoriesDirectly()
        
        localCategories.forEach { category ->
            userDoc.collection("categories").document(category.id.toString())
                .set(category, SetOptions.merge())
                .await()
        }
        
        localLinks.forEach { link ->
            userDoc.collection("links").document(link.id.toString())
                .set(link, SetOptions.merge())
                .await()
        }
        
        // 2. Pull from Firestore
        val cloudCategories = userDoc.collection("categories").get().await()
        cloudCategories.documents.forEach { doc ->
            val id = doc.getLong("id")?.toInt() ?: return@forEach
            val name = doc.getString("name") ?: ""
            val colorHex = doc.getString("colorHex") ?: ""
            dao.insertCategory(Category(id = id, name = name, colorHex = colorHex))
        }
        
        val cloudLinks = userDoc.collection("links").get().await()
        cloudLinks.documents.forEach { doc ->
            val id = doc.getLong("id")?.toInt() ?: return@forEach
            val url = doc.getString("url") ?: ""
            val title = doc.getString("title") ?: ""
            val description = doc.getString("description")
            val categoryId = doc.getLong("categoryId")?.toInt()
            val hasReminder = doc.getBoolean("hasReminder") ?: false
            val dueDate = doc.getLong("dueDate")
            val isFavorite = doc.getBoolean("isFavorite") ?: false
            val isPeriodic = doc.getBoolean("isPeriodic") ?: false
            val periodicIntervalDays = doc.getLong("periodicIntervalDays")?.toInt()
            val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
            val imageUrl = doc.getString("imageUrl")
            val clickCount = doc.getLong("clickCount")?.toInt() ?: 0
            val lastOpenedTimestamp = doc.getLong("lastOpenedTimestamp")
            val lastEditedTimestamp = doc.getLong("lastEditedTimestamp") ?: System.currentTimeMillis()
            
            dao.insertLink(
                Link(
                    id = id,
                    url = url,
                    title = title,
                    description = description,
                    categoryId = categoryId,
                    hasReminder = hasReminder,
                    dueDate = dueDate,
                    isFavorite = isFavorite,
                    isPeriodic = isPeriodic,
                    periodicIntervalDays = periodicIntervalDays,
                    timestamp = timestamp,
                    clickCount = clickCount,
                    imageUrl = imageUrl,
                    lastOpenedTimestamp = lastOpenedTimestamp,
                    lastEditedTimestamp = lastEditedTimestamp
                )
            )
        }
    }

    suspend fun deleteLinkFromCloud(linkId: Int) {
        val auth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
        val user = auth?.currentUser ?: return
        try {
            val db = FirebaseFirestore.getInstance()
            db.collection("users").document(user.uid)
                .collection("links").document(linkId.toString())
                .delete()
                .await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteAllLinksFromCloud() {
        val auth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
        val user = auth?.currentUser ?: return
        try {
            val db = FirebaseFirestore.getInstance()
            val collectionRef = db.collection("users").document(user.uid).collection("links")
            val snapshots = collectionRef.get().await()
            for (doc in snapshots.documents) {
                doc.reference.delete().await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteCategoryFromCloud(categoryId: Int) {
        val auth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
        val user = auth?.currentUser ?: return
        try {
            val db = FirebaseFirestore.getInstance()
            db.collection("users").document(user.uid)
                .collection("categories").document(categoryId.toString())
                .delete()
                .await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
