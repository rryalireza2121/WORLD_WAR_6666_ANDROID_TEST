package com.worldwar.game

import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.Executors

private const val SUPABASE_URL = "https://tuitjkkenjlwulhecwib.supabase.co"
private const val SUPABASE_PUBLIC_KEY = "sb_publishable_cFMmmd6XSNeSgMMFM2Jfug_uKk2tmMc"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    WorldWarHome()
                }
            }
        }
    }
}

@Composable
private fun WorldWarHome() {
    val context = LocalContext.current
    val logo = remember(context) {
        val encoded = context.getResources().openRawResource(R.raw.world_war_logo).bufferedReader().use { it.readText() }
        val imageBytes = Base64.decode(encoded, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size).asImageBitmap()
    }
    var status by remember { mutableStateOf("برای بررسی اتصال به سرور آماده است.") }
    var loading by remember { mutableStateOf(false) }
    val executor = remember { Executors.newSingleThreadExecutor() }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(bitmap = logo, contentDescription = "WORLD WAR logo", modifier = Modifier.size(220.dp), contentScale = ContentScale.Fit)
        Text("WORLD WAR", style = MaterialTheme.typography.headlineLarge)
        Text("نسخه آزمایشی 6.6.6.6", modifier = Modifier.padding(top = 8.dp))
        Text(status, modifier = Modifier.padding(vertical = 24.dp))
        if (loading) {
            CircularProgressIndicator()
        } else {
            Button(onClick = {
                loading = true
                status = "در حال بررسی اتصال..."
                executor.execute {
                    val result = checkSupabase()
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        status = result
                        loading = false
                    }
                }
            }) {
                Text("بررسی اتصال به سرور")
            }
        }
    }
}

private fun checkSupabase(): String {
    return try {
        val client = OkHttpClient()
        val request = Request.Builder()
            .url(SUPABASE_URL + "/rest/v1/ww_country_registry?select=country_code&limit=1")
            .addHeader("apikey", SUPABASE_PUBLIC_KEY)
            .addHeader("Authorization", "Bearer " + SUPABASE_PUBLIC_KEY)
            .build()
        client.newCall(request).execute().use { response ->
            when {
                response.isSuccessful -> "اتصال به Supabase برقرار است."
                response.code == 401 || response.code == 403 ->
                    "سرور در دسترس است؛ دسترسی جدول نیاز به بررسی دارد (" + response.code + ")."
                else -> "پاسخ سرور: " + response.code
            }
        }
    } catch (e: Exception) {
        "اتصال ناموفق: " + (e.localizedMessage ?: "خطای شبکه")
    }
}
