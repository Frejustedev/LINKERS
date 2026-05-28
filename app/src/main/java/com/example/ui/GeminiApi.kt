package com.example.ui

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.BuildConfig
import com.example.data.Category

@Serializable
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
)

@Serializable
data class Content(val parts: List<Part>)

@Serializable
data class Part(val text: String? = null)

@Serializable
data class GenerateContentResponse(val candidates: List<Candidate>)

@Serializable
data class Candidate(val content: Content)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

suspend fun categorizeLink(title: String, description: String, existingCategories: List<Category>): Category? {
    if (BuildConfig.GEMINI_API_KEY.isBlank() || BuildConfig.GEMINI_API_KEY == "MY_GEMINI_API_KEY") return null
    if (existingCategories.isEmpty()) return null

    val categoriesText = existingCategories.joinToString("\n") { "- ${it.name}" }
    val prompt = """
        Titre du lien: $title
        Description: $description
        
        Choisis la catégorie la plus pertinente parmi cette liste:
        $categoriesText
        
        Réponds uniquement avec le nom exact de la catégorie (sans ponctuation).
    """.trimIndent()
    
    return withContext(Dispatchers.IO) {
        try {
            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                systemInstruction = Content(parts = listOf(Part(text = "Tu es un assistant de catégorisation. Réponds avec exactement un nom de la liste donnée, rien d'autre.")))
            )
            val response = RetrofitClient.service.generateContent(BuildConfig.GEMINI_API_KEY, request)
            val responseText = response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
            
            existingCategories.find { it.name.equals(responseText, ignoreCase = true) }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
