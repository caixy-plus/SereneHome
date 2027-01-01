package com.anxinkong.launcher.wallpaper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.anxinkong.launcher.data.model.CloudAiConfig
import com.anxinkong.launcher.data.model.WallpaperEngineType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class CloudAiWallpaperClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    suspend fun generate(prompt: String, config: CloudAiConfig): Result<Bitmap> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (config.apiKey.isBlank()) {
                    throw IllegalStateException("请先在云端 AI 设置中填写 API Key")
                }
                when (config.engineType) {
                    WallpaperEngineType.CLOUD_GEMINI_IMAGEN -> callGeminiImagen(prompt, config)
                    WallpaperEngineType.CLOUD_OPENAI_COMPAT -> callOpenAiCompat(prompt, config)
                    WallpaperEngineType.LOCAL_PROCEDURAL ->
                        throw IllegalStateException("当前未选择云端生成引擎")
                }
            }
        }

    private fun callGeminiImagen(prompt: String, config: CloudAiConfig): Bitmap {
        val model = config.modelName.ifBlank { "imagen-3.0-generate-002" }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:predict?key=${config.apiKey.trim()}"
        val enhancedPrompt = "Mobile smartphone wallpaper, vertical 9:20 aspect ratio, clean Pixel Material You aesthetic, no text, no watermark. $prompt"
        val bodyJson = JSONObject().apply {
            put(
                "instances",
                JSONArray().put(JSONObject().put("prompt", enhancedPrompt))
            )
            put(
                "parameters",
                JSONObject()
                    .put("sampleCount", 1)
                    .put("aspectRatio", "9:16")
            )
        }
        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Gemini 接口错误 (${response.code}): ${raw.take(180)}")
            }
            val root = JSONObject(raw)
            val preds = root.optJSONArray("predictions")
                ?: throw IOException("未返回生成图像 predictions")
            val b64 = preds.getJSONObject(0).optString("bytesBase64Encoded")
            if (b64.isBlank()) throw IOException("图像 base64 数据为空")
            return decodeBase64Bitmap(b64)
        }
    }

    private fun callOpenAiCompat(prompt: String, config: CloudAiConfig): Bitmap {
        val base = config.apiBaseUrl.trim().trimEnd('/')
        val url = if (base.endsWith("/images/generations")) base else "$base/images/generations"
        val enhancedPrompt = "Vertical smartphone wallpaper, clean minimalist Material You & ColorOS glass aesthetic, no text, no watermark. $prompt"
        val bodyJson = JSONObject().apply {
            put("model", config.modelName.ifBlank { "gpt-image-1" })
            put("prompt", enhancedPrompt)
            put("size", "1024x1792")
            put("n", 1)
        }
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("云端接口错误 (${response.code}): ${raw.take(180)}")
            }
            val data = JSONObject(raw).optJSONArray("data")
                ?: throw IOException("未返回 data 数组")
            val item = data.getJSONObject(0)
            val b64 = item.optString("b64_json")
            if (b64.isNotBlank()) return decodeBase64Bitmap(b64)
            val imageUrl = item.optString("url")
            if (imageUrl.isNotBlank()) return downloadBitmap(imageUrl)
            throw IOException("接口未返回 b64_json 或 url")
        }
    }

    private fun decodeBase64Bitmap(base64: String): Bitmap {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IOException("无法解码云端返回的图片数据")
    }

    private fun downloadBitmap(url: String): Bitmap {
        val request = Request.Builder().url(url).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("下载壁纸失败 (${response.code})")
            val bytes = response.body?.bytes() ?: throw IOException("下载内容为空")
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IOException("无法解码下载的壁纸图片")
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
