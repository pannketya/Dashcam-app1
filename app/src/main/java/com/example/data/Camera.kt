package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

const val CAMERA_HOST = "http://192.168.169.1"
const val CAMERA_RTSP_URL = "rtsp://192.168.169.1:554"

enum class RecordingFolder(val apiKey: String) {
    LOOP("loop"),
    PARK("park"),
    EVENT("event"),
    EMR("emr"),
}

class CameraApi(val http: OkHttpClient) {

    suspend fun call(path: String): JSONObject = withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url("$CAMERA_HOST/app/$path").build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful && raw.isBlank()) {
                throw IOException("HTTP ${response.code}")
            }
            try {
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            } catch (_: JSONException) {
                JSONObject()
            }
        }
    }

    suspend fun start() {
        call("getdeviceattr")
        val tzHours = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000
        call("settimezone?timezone=$tzHours")
        val now = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).format(Date())
        call("setsystime?date=$now")
        call("enterrecorder")
    }

    suspend fun set(name: String, value: Int): JSONObject =
        call("setparamvalue?param=$name&value=$value")

    companion object {
        fun client(network: Network): OkHttpClient = OkHttpClient.Builder()
            .socketFactory(network.socketFactory)
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}

class WifiBinder(context: Context) {
    private val cm = context.applicationContext.getSystemService(ConnectivityManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var callback: ConnectivityManager.NetworkCallback? = null

    fun bind(onReady: (Network) -> Unit, onLost: () -> Unit) {
        release()
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                cm?.bindProcessToNetwork(network)
                mainHandler.post { onReady(network) }
            }

            override fun onLost(network: Network) {
                cm?.bindProcessToNetwork(null)
                mainHandler.post { onLost() }
            }
        }
        callback = cb
        cm?.requestNetwork(request, cb)
    }

    fun release() {
        callback?.let { cb ->
            runCatching { cm?.unregisterNetworkCallback(cb) }
        }
        callback = null
        runCatching { cm?.bindProcessToNetwork(null) }
    }
}

data class Clip(
    val path: String,
    val sizeKb: Long,
    val time: String,
) {
    val fileName: String get() = path.substringAfterLast('/')
    val url: String get() = CAMERA_HOST + if (path.startsWith('/')) path else "/$path"
    val rear: Boolean get() = fileName.contains("_b", ignoreCase = true)
    val formattedSize: String
        get() = if (sizeKb >= 1024L) {
            String.format(Locale.US, "%.1f MB", sizeKb / 1024f)
        } else {
            "$sizeKb KB"
        }
}

class Recordings(private val api: CameraApi) {

    suspend fun enter() {
        api.set("rec", 0)
        api.call("playback?param=enter")
    }

    suspend fun exit() {
        api.call("playback?param=exit")
        api.set("rec", 1)
    }

    suspend fun list(folder: String): List<Clip> {
        val response = api.call("getfilelist?folder=$folder&start=0&end=99")
        val files = response
            .optJSONArray("info")
            ?.optJSONObject(0)
            ?.optJSONArray("files")
            ?: return emptyList()

        return buildList(files.length()) {
            for (index in 0 until files.length()) {
                val obj = files.optJSONObject(index) ?: continue
                val name = obj.optString("name")
                if (name.isBlank()) continue
                add(
                    Clip(
                        path = name,
                        sizeKb = obj.optLong("size"),
                        time = obj.optString("createtimestr").ifBlank { name.substringAfterLast('/') },
                    )
                )
            }
        }
    }

    suspend fun export(ctx: Context, clip: Clip) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, clip.fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp2t")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_MOVIES}/DashCam"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val uri = ctx.contentResolver.insert(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: throw IOException("Could not create MediaStore entry")

        try {
            api.http.newCall(Request.Builder().url(clip.url).build()).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                val body = response.body ?: throw IOException("Empty response body")
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    body.byteStream().copyTo(out)
                } ?: throw IOException("Could not open output stream")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                ctx.contentResolver.update(uri, done, null, null)
            }
        } catch (e: Exception) {
            ctx.contentResolver.delete(uri, null, null)
            throw e
        }
    }
}
