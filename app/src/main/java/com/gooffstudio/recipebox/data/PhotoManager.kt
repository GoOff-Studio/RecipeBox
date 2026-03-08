package com.gooffstudio.recipebox.data

import android.content.Context
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class PhotoManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val photosDir: File
        get() = File(context.filesDir, "photos").also { it.mkdirs() }

    suspend fun downloadPhoto(url: String, recipeId: Long): String? {
        if (url.isBlank()) return null
        return try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return null
            val bytes = response.body?.bytes() ?: return null
            val ext = url.substringAfterLast('.').substringBefore('?').lowercase()
                .let { if (it in listOf("jpg", "jpeg", "png", "webp")) it else "jpg" }
            val file = File(photosDir, "recipe_${recipeId}_${System.currentTimeMillis()}.$ext")
            file.writeBytes(bytes)
            file.absolutePath
        } catch (e: Exception) {
            Log.w("PhotoManager", "Failed to download $url: ${e.message}")
            null
        }
    }

    fun deletePhoto(path: String) {
        try { File(path).delete() } catch (_: Exception) {}
    }

    fun getPhotoFile(path: String): File? {
        val file = File(path)
        return if (file.exists()) file else null
    }
}
