package com.example.namao

import android.animation.ValueAnimator
import android.app.DownloadManager
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.MediaStore
import android.view.*
import android.view.animation.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import kotlin.concurrent.thread

private val GOLD = Color.parseColor("#D4AF37")
private val LIGHT = Color.parseColor("#FFF1B8")
private val PANEL = Color.parseColor("#17150F")

// কালোর উপর সোনালী টেক্সচার, ধীরে ধীরে নড়ে
class Texture(c: Context) : View(c) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; alpha = 22; strokeWidth = 2f }
    private var shift = 0f
    private val anim = ValueAnimator.ofFloat(0f, 48f).apply {
        duration = 3000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { shift = it.animatedValue as Float; invalidate() }
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.parseColor("#0A0906"))
        var x = -height.toFloat() + shift
        while (x < width) { canvas.drawLine(x, height.toFloat(), x + height, 0f, paint); x += 48f }
    }
}

// সোনালী বোতাম, ডাউনলোডের সময় শতাংশ দেখায়
class GoldButton(c: Context) : View(c) {
    var label = "ডাউনলোড করুন"; set(v) { field = v; invalidate() }
    var progress = -1f; set(v) { field = v; invalidate() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var shine = 0f
    private val anim = ValueAnimator.ofFloat(-0.4f, 1.4f).apply {
        duration = 1800; repeatCount = ValueAnimator.INFINITE
        addUpdateListener { shine = it.animatedValue as Float; invalidate() }
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val r = h / 2
        paint.shader = null; paint.color = PANEL
        canvas.drawRoundRect(0f, 0f, w, h, r, r, paint)
        val fill = if (progress < 0) w else w * progress / 100
        canvas.save(); canvas.clipRect(0f, 0f, fill, h)
        val x = shine * w
        paint.shader = LinearGradient(x - w / 4, 0f, x + w / 4, h,
            intArrayOf(GOLD, LIGHT, GOLD), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(0f, 0f, w, h, r, r, paint)
        canvas.restore()
        paint.shader = null
        paint.color = if (progress < 0 || progress > 55) Color.BLACK else LIGHT
        paint.textAlign = Paint.Align.CENTER; paint.textSize = h * 0.32f; paint.isFakeBoldText = true
        canvas.drawText(label, w / 2, h / 2 - (paint.ascent() + paint.descent()) / 2, paint)
    }
}

class MainActivity : AppCompatActivity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun box(fill: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), GOLD)
    }
    private fun text(s: String, size: Float, color: Int) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); gravity = Gravity.CENTER
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        val names = listOf("Facebook", "YouTube", "Instagram", "TikTok")
        val chips = names.map { text(it, 12f, LIGHT).apply { background = box(PANEL, 20); setPadding(0, dp(9), 0, dp(9)) } }
        val chipRow = LinearLayout(this)
        chips.forEach { chipRow.addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) }) }

        val title = text("Namao", 44f, GOLD).apply { typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
        val input = EditText(this).apply {
            hint = "ভিডিওর লিংক পেস্ট করুন"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = box(PANEL, 14); setPadding(dp(16), dp(16), dp(16), dp(16)); isSingleLine = true
        }
        val paste = text("📋  লিংক পেস্ট করুন", 14f, GOLD).apply { setPadding(0, dp(14), 0, dp(14)) }
        val button = GoldButton(this)
        val done = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = box(PANEL, 18)
            setPadding(dp(16), dp(16), dp(16), dp(16)); visibility = View.GONE
        }
        val doneIcon = text("✓", 40f, GOLD)
        val doneText = text("ভিডিওটি Downloads ফোল্ডারে চলে গেছে", 15f, LIGHT)
        val open = text("ফোল্ডার খুলুন ›", 15f, GOLD).apply { setPadding(0, dp(12), 0, 0) }
        done.addView(doneIcon); done.addView(doneText); done.addView(open)
        val status = text("", 14f, LIGHT)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        fun add(v: View, top: Int, h: Int = -2) =
            column.addView(v, LinearLayout.LayoutParams(-1, h).apply { topMargin = dp(top) })
        add(chipRow, 0); add(title, 48); add(text("লিংক দিন, ভিডিও নামান", 14f, Color.LTGRAY), 0)
        add(input, 32); add(paste, 0); add(button, 4, dp(62)); add(status, 12); add(done, 12)

        val screen = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; fitsSystemWindows = true }
        screen.addView(ScrollView(this).apply { addView(column) }, LinearLayout.LayoutParams(-1, 0, 1f))
        screen.addView(text("Powered by হৃদয়", 13f, GOLD).apply { setPadding(0, dp(12), 0, dp(12)) })
        setContentView(FrameLayout(this).apply { addView(Texture(context)); addView(screen) })

        // খোলার অ্যানিমেশন
        for (i in 0 until column.childCount) column.getChildAt(i).apply {
            alpha = 0f; translationY = dp(30).toFloat()
            animate().alpha(1f).translationY(0f).setStartDelay(i * 80L).setDuration(450).start()
        }

        // লিংক দেখে সংশ্লিষ্ট প্ল্যাটফর্ম জ্বলে ওঠে
        fun highlight(url: String) {
            val keys = listOf(listOf("facebook.", "fb.watch"), listOf("youtube.", "youtu.be"), listOf("instagram."), listOf("tiktok."))
            chips.forEachIndexed { i, chip ->
                val on = keys[i].any { url.contains(it) }
                chip.background = box(if (on) GOLD else PANEL, 20)
                chip.setTextColor(if (on) Color.BLACK else LIGHT)
                chip.animate().scaleX(if (on) 1.1f else 1f).scaleY(if (on) 1.1f else 1f).setDuration(200).start()
            }
        }
        input.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = highlight(s.toString())
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        fun fill(s: CharSequence?) {
            Regex("https?://\\S+").find(s ?: "")?.let { input.setText(it.value) }
        }
        fill(intent.getStringExtra(Intent.EXTRA_TEXT))
        paste.setOnClickListener {
            val clip = getSystemService(ClipboardManager::class.java).primaryClip
            fill(clip?.getItemAt(0)?.text)
        }
        open.setOnClickListener { startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }

        button.setOnClickListener {
            val url = input.text.toString().trim()
            if (!url.startsWith("http")) { status.text = "সঠিক লিংক দিন।"; return@setOnClickListener }
            button.isEnabled = false; done.visibility = View.GONE; status.text = ""
            button.progress = 0f; button.label = "প্রস্তুত হচ্ছে…"
            thread {
                try {
                    download(url) { p -> runOnUiThread {
                        button.progress = p; button.label = "ডাউনলোড হচ্ছে ${p.toInt()}%"
                    } }
                    runOnUiThread {
                        done.visibility = View.VISIBLE; done.alpha = 0f; done.translationY = dp(60).toFloat()
                        done.animate().alpha(1f).translationY(0f).setDuration(500)
                            .setInterpolator(OvershootInterpolator()).start()
                        doneIcon.scaleX = 0f; doneIcon.scaleY = 0f
                        doneIcon.animate().scaleX(1f).scaleY(1f).setStartDelay(250).setDuration(400).start()
                    }
                } catch (e: Exception) {
                    runOnUiThread { status.text = "ডাউনলোড হয়নি: ${e.message?.take(200)}" }
                }
                runOnUiThread { button.isEnabled = true; button.progress = -1f; button.label = "ডাউনলোড করুন" }
            }
        }
    }

    private fun download(url: String, onProgress: (Float) -> Unit) {
        YoutubeDL.getInstance().init(applicationContext)
        runCatching {
            YoutubeDL.getInstance().updateYoutubeDL(applicationContext, YoutubeDL.UpdateChannel.STABLE)
        }
        val dir = File(cacheDir, "dl").apply { deleteRecursively(); mkdirs() }
        val request = YoutubeDLRequest(url)
        request.addOption("-o", "${dir.absolutePath}/%(id)s.%(ext)s")
        request.addOption("-f", "best[ext=mp4]/best")
        request.addOption("--no-playlist")
        YoutubeDL.getInstance().execute(request, null) { p, _, _ -> if (p >= 0) onProgress(p) }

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
