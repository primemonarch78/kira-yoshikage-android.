package com.max.kira

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.LinearLayout
import android.graphics.Color
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var input: EditText
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var autoListen = true
    private var resumed = false
    private var retries = 0
    private val handler = Handler(Looper.getMainLooper())
    private val autoRunnable = Runnable { if (autoListen && resumed && !listening) startListening() }
    // name, accent, light, center, dark
    private val themes = listOf(
        arrayOf("Cyan", "#22D3EE", "#A5F3FC", "#0891B2", "#082F49"),
        arrayOf("Purple", "#A855F7", "#E9D5FF", "#7E22CE", "#2E1065"),
        arrayOf("Green", "#22C55E", "#BBF7D0", "#15803D", "#052E16"),
        arrayOf("Orange", "#F97316", "#FED7AA", "#C2410C", "#431407"),
        arrayOf("Pink", "#EC4899", "#FBCFE8", "#BE185D", "#500724"),
        arrayOf("Gold", "#EAB308", "#FEF08A", "#A16207", "#422006"),
        arrayOf("Red", "#EF4444", "#FECACA", "#B91C1C", "#450A0A")
    )

    private val apps = mapOf(
        "whatsapp" to listOf("com.whatsapp", "com.whatsapp.w4b"),
        "youtube" to listOf("com.google.android.youtube"),
        "roblox" to listOf("com.roblox.client"),
        "chrome" to listOf("com.android.chrome"),
        "gmail" to listOf("com.google.android.gm"),
        "maps" to listOf("com.google.android.apps.maps"),
        "spotify" to listOf("com.spotify.music"),
        "instagram" to listOf("com.instagram.android"),
        "photos" to listOf("com.google.android.apps.photos"),
        "camera" to listOf("com.google.android.GoogleCamera", "com.android.camera2")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.status)
        input = findViewById(R.id.input)
        tts = TextToSpeech(this, this)
        findViewById<TextView>(R.id.orb).setOnClickListener { toggleListen() }
        findViewById<Button>(R.id.mic).setOnClickListener { toggleListen() }
        input.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) stopAuto() }
        findViewById<Button>(R.id.run).setOnClickListener { stopAuto(); handle(input.text.toString()) }
        findViewById<Button>(R.id.accessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            say("Open Installed apps, choose Kira Yoshikage Control, and turn it on.")
        }
        findViewById<Button>(R.id.overlay).setOnClickListener {
            if (Settings.canDrawOverlays(this)) {
                startService(Intent(this, OverlayService::class.java)); say("Floating orb on. Tap it anytime to call Kira.")
            } else {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                say("Allow display over other apps, then tap the orb button again.")
            }
        }
        buildColorDots()
        applyTheme(getSharedPreferences("kira", MODE_PRIVATE).getInt("theme", 0))
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
    }

    override fun onResume() {
        super.onResume(); resumed = true
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
            scheduleListen(700)
        else status.text = "Allow microphone so Kira can hear you."
    }
    override fun onPause() {
        resumed = false; handler.removeCallbacks(autoRunnable)
        if (listening) { recognizer?.stopListening(); listening = false }
        super.onPause()
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) scheduleListen(500)
        else if (requestCode == 1) status.text = "Microphone blocked. Tap 🎤 and allow it, or type below."
    }
    private fun scheduleListen(delayMs: Long) {
        handler.removeCallbacks(autoRunnable)
        if (autoListen) handler.postDelayed(autoRunnable, delayMs)
    }
    private fun stopAuto() {
        autoListen = false; handler.removeCallbacks(autoRunnable)
        if (listening) { recognizer?.stopListening(); listening = false }
    }

    private fun buildColorDots() {
        val row = findViewById<LinearLayout>(R.id.colorRow)
        row.removeAllViews()
        val selected = getSharedPreferences("kira", MODE_PRIVATE).getInt("theme", 0)
        themes.forEachIndexed { i, t ->
            val dot = TextView(this)
            dot.text = if (i == selected) "◉" else "●"
            dot.textSize = 34f
            dot.setTextColor(Color.parseColor(t[1]))
            dot.setPadding(14, 4, 14, 4)
            dot.contentDescription = t[0] + " theme"
            dot.setOnClickListener {
                getSharedPreferences("kira", MODE_PRIVATE).edit().putInt("theme", i).apply()
                buildColorDots(); applyTheme(i); say("UI color: " + t[0])
            }
            row.addView(dot)
        }
    }

    private fun applyTheme(i: Int) {
        val t = themes[i.coerceIn(0, themes.lastIndex)]
        val accent = Color.parseColor(t[1]); val light = Color.parseColor(t[2])
        findViewById<TextView>(R.id.title).setTextColor(light)
        status.setTextColor(light)
        val orb = findViewById<TextView>(R.id.orb)
        orb.setTextColor(Color.WHITE)
        orb.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = 260f
            colors = intArrayOf(light, Color.parseColor(t[3]), Color.parseColor(t[4]))
            setStroke(6, accent)
        }
        listOf(R.id.mic, R.id.run, R.id.accessibility, R.id.overlay).forEach { id ->
            val b = findViewById<Button>(id)
            b.backgroundTintList = ColorStateList.valueOf(Color.parseColor(t[3]))
            b.setTextColor(Color.WHITE)
        }
        input.setHintTextColor(accent)
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) tts?.language = Locale.US
    }
    override fun onDestroy() { recognizer?.destroy(); tts?.shutdown(); super.onDestroy() }

    private fun say(text: String) {
        status.text = text
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kira")
        // Voice-first: listen again shortly after replying (cancelled on pause/app-open).
        if (autoListen && resumed) scheduleListen(2200)
    }

    private fun toggleListen() {
        if (listening) { stopAuto(); status.text = "Stopped. Tap 🎤 SPEAK when you want Kira to listen."; return }
        autoListen = true; retries = 0; startListening()
    }

    private fun startListening() {
        if (listening || !resumed) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1); return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition is not available on this phone. Type a command below."; return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    listening = false
                    val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (heard.isNullOrBlank()) onNoMatch() else { retries = 0; handle(heard) }
                }
                override fun onError(error: Int) {
                    listening = false
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> onNoMatch()
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            status.text = "Microphone blocked. Allow it so Kira can hear you."
                            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
                        }
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> scheduleListen(900)
                        else -> status.text = "Listening stopped. Tap 🎤 SPEAK to try again."
                    }
                }
                override fun onReadyForSpeech(params: Bundle?) { status.text = "🎤 Listening… say: Kira, open WhatsApp" }
                override fun onBeginningOfSpeech() { status.text = "🎤 Hearing you…" }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "Got it…" }
                override fun onPartialResults(partialResults: Bundle?) {
                    val heard = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!heard.isNullOrBlank()) status.text = "🎤 \"$heard\""
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        listening = true
        status.text = "🎤 Listening… say: Kira, open WhatsApp"
        recognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Kira, open WhatsApp")
        })
    }

    private fun onNoMatch() {
        if (autoListen && retries < 1) {
            retries++; status.text = "Didn't catch that — listening again, say: open WhatsApp"
            scheduleListen(600)
        } else {
            retries = 0
            status.text = "Didn't catch that. Tap 🎤 SPEAK and say: Kira, open WhatsApp"
        }
    }

    private fun handle(raw: String) {
        var cmd = raw.trim().lowercase().removePrefix("kira").trim().trimStart(',', ' ')
        if (cmd.isEmpty()) { say("Yes? Say open WhatsApp, scroll down, or what time is it."); return }
        // Safety first: never automate secrets, money, sending, or deleting.
        if (listOf("password", "otp", "pay ", "payment", "send message", "delete", "buy ").any { cmd.contains(it) }) {
            say("I won't do that automatically, for your safety. Please do that step yourself."); return
        }
        val svc = KiraAccessibilityService.instance
        when {
            cmd in listOf("stop", "stop listening", "quiet") -> { stopAuto(); status.text = "Stopped. Tap 🎤 SPEAK to talk again."; tts?.speak("Stopped.", TextToSpeech.QUEUE_FLUSH, null, "kira") }
            cmd.contains("what time") -> say("It's " + SimpleDateFormat("h:mm a", Locale.US).format(Date()))
            cmd.contains("what date") || cmd.contains("what day") ->
                say("Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US).format(Date()))
            cmd == "back" || cmd == "go back" -> needSvc(svc) { it.back(); say("Back.") }
            cmd == "home" || cmd == "go home" -> needSvc(svc) { it.home(); say("Home.") }
            cmd.contains("recent") -> needSvc(svc) { it.recents(); say("Recent apps.") }
            cmd.contains("scroll down") -> needSvc(svc) { say(if (it.scroll(true)) "Scrolling down." else "Couldn't scroll here.") }
            cmd.contains("scroll up") -> needSvc(svc) { say(if (it.scroll(false)) "Scrolling up." else "Couldn't scroll here.") }
            cmd.startsWith("tap ") || cmd.startsWith("click ") -> {
                val target = cmd.removePrefix("tap ").removePrefix("click ").trim()
                needSvc(svc) { say(if (it.tapText(target)) "Tapped $target." else "I can't see '$target' on screen, or it's a sensitive button I won't tap.") }
            }
            cmd.contains("timer") -> setTimer(cmd)
            cmd.contains("alarm") -> setAlarm(cmd)
            cmd.startsWith("open ") || cmd.startsWith("launch ") ->
                openApp(cmd.removePrefix("open ").removePrefix("launch ").trim())
            else -> {
                val hit = apps.keys.firstOrNull { cmd.contains(it) }
                if (hit != null) openApp(hit)
                else say("I heard '$raw'. Try: open WhatsApp, go back, scroll down, tap Search, set timer 5 minutes.")
            }
        }
    }

    private fun needSvc(svc: KiraAccessibilityService?, block: (KiraAccessibilityService) -> Unit) {
        if (svc == null) say("Turn on Kira Yoshikage Control in Accessibility settings first — tap button 1.")
        else block(svc)
    }

    private fun openApp(name: String) {
        when (name) {
            "settings" -> { startActivity(Intent(Settings.ACTION_SETTINGS)); say("Opening Settings."); return }
            "camera" -> {
                try { startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE)); say("Opening Camera."); return }
                catch (e: Exception) { /* fall through to package launch */ }
            }
            "maps" -> {
                try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="))); say("Opening Maps."); return }
                catch (e: Exception) { /* fall through */ }
            }
        }
        val pkgs = apps[name] ?: apps.entries.firstOrNull { name.contains(it.key) }?.value
        if (pkgs != null) {
            for (p in pkgs) packageManager.getLaunchIntentForPackage(p)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(it)
                say("Opening ${name.replaceFirstChar { c -> c.uppercase() }}."); return
            }
            say("${name.replaceFirstChar { c -> c.uppercase() }} doesn't look installed on this phone."); return
        }
        // Generic: find any installed app whose label matches.
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val match = packageManager.queryIntentActivities(launch, 0)
            .firstOrNull { it.loadLabel(packageManager).toString().lowercase() == name }
        if (match != null) {
            startActivity(packageManager.getLaunchIntentForPackage(match.activityInfo.packageName))
            say("Opening ${match.loadLabel(packageManager)}.")
        } else say("I don't know an app called $name on this phone.")
    }

    private fun setTimer(cmd: String) {
        val mins = Regex("(\\d+)\\s*(minute|min)").find(cmd)?.groupValues?.get(1)?.toIntOrNull()
        val secs = Regex("(\\d+)\\s*(second|sec)").find(cmd)?.groupValues?.get(1)?.toIntOrNull()
        val total = (mins ?: 0) * 60 + (secs ?: 0)
        if (total <= 0) { say("Say it like: set timer 5 minutes."); return }
        try {
            startActivity(Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, total)
                .putExtra(AlarmClock.EXTRA_MESSAGE, "Kira timer")
                .putExtra(AlarmClock.EXTRA_SKIP_UI, false))
            say("Timer set for $total seconds.")
        } catch (e: Exception) { say("No clock app found for timers on this phone.") }
    }

    private fun setAlarm(cmd: String) {
        val m = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(cmd.removePrefix("set alarm").trim())
        if (m == null) { say("Say it like: set alarm 7 am."); return }
        var hour = m.groupValues[1].toInt(); val minute = m.groupValues[2].toIntOrNull() ?: 0
        when (m.groupValues[3]) { "pm" -> if (hour < 12) hour += 12; "am" -> if (hour == 12) hour = 0 }
        try {
            startActivity(Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hour).putExtra(AlarmClock.EXTRA_MINUTES, minute)
                .putExtra(AlarmClock.EXTRA_MESSAGE, "Kira alarm")
                .putExtra(AlarmClock.EXTRA_SKIP_UI, false))
            say("Alarm set for $hour:${minute.toString().padStart(2, '0')}.")
        } catch (e: Exception) { say("No clock app found for alarms on this phone.") }
    }
}
