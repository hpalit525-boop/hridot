package com.example.namao

import android.content.ContentValues
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val input = EditText(this).apply { hint = "ভিডিওর লিংক পেস্ট করুন" }
        val button = Button(this).apply { text = "ডাউনলোড করুন" }
        val status = TextView(this)
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 200, 48, 48)
            addView(input); addView(button); addView(status)
        })
        // অন্য অ্যাপ থেকে Share করলে লিংকটি বসে যাবে
        intent.getStringExtra(Intent.EXTRA_TEXT)?.let { shared ->
            input.setText(Regex("https?://\\S+").find(shared)?.value ?: "")
        }

        button.setOnClickListener {
            val url = input.text.toString().trim()
            if (!url.startsWith("http")) {
                status.text = "সঠিক লিংক দিন।"
                return@setOnClickListener
            }
            button.isEnabled = false
            status.text = "ডাউনলোড হচ্ছে, অপেক্ষা করুন…"
            thread {
                val message = try {
                    download(url)
                    "Downloads ফোল্ডারে সেভ হয়েছে।"
                } catch (e: Exception) {
                    "ডাউনলোড হয়নি: ${e.message}"
                }
                runOnUiThread { status.text = message; button.isEnabled = true }
            }
        }
    }

    private fun download(url: String) {
        YoutubeDL.getInstance().init(applicationContext)
        // yt-dlp আপডেট; ব্যর্থ হলে পুরোনোটি দিয়েই চলবে
        runCatching {
            YoutubeDL.getInstance().updateYoutubeDL(applicationContext, YoutubeDL.UpdateChannel.STABLE)
        }
        val dir = File(cacheDir, "dl").apply { deleteRecursively(); mkdirs() }
        val request = YoutubeDLRequest(url)
        request.addOption("-o", "${dir.absolutePath}/%(id)s.%(ext)s")
        request.addOption("-f", "best[ext=mp4]/best")
        request.addOption("--no-playlist")
        YoutubeDL.getInstance().execute(request)

        val file = dir.listFiles()?.firstOrNull() ?: error("কোনো ফাইল পাওয়া যায়নি")
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, file.name)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("ফাইল সেভ করা যায়নি")
        contentResolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
        file.delete()
    }
}
