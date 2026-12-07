package br.rafaelmayer.modocrise

import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class CrisisActivity : Activity() {
    private val headline = "Estou em sobrecarga sensorial. Posso ter dificuldade para falar agora."
    private val instructions = listOf(
        "Pergunte antes de me tocar.",
        "Fale baixo, uma pessoa por vez.",
        "Ajude-me a ir para um lugar mais silencioso e com menos luz."
    )
    private var tts: TextToSpeech? = null
    private var player: MediaPlayer? = null
    private var animation: ValueAnimator? = null
    private val preferences by lazy { getSharedPreferences("regulacao", MODE_PRIVATE) }
    private var wantsSound = false
    private var reading = false
    private var active = false
    private lateinit var circle: View
    private lateinit var breathe: Button
    private lateinit var speech: Button
    private lateinit var sound: Button
    private lateinit var vibration: Switch
    private lateinit var status: TextView

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = 0xff131c21.toInt()
        window.navigationBarColor = 0xff131c21.toInt()

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xff131c21.toInt())
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(0xff131c21.toInt())
            if (android.os.Build.VERSION.SDK_INT >= 35) {
                setOnApplyWindowInsetsListener { view, insets ->
                    val bars = insets.getInsets(
                        WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                    )
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                    insets
                }
            }
            addView(column)
        }
        column.setPadding(dp(22), dp(18), dp(22), dp(18))
        setContentView(scroll)
        column.addView(label(headline, 25).apply {
            setTypeface(typeface, Typeface.BOLD)
            isAccessibilityHeadingCompat()
        })
        instructions.forEach { column.addView(label(it, 19).apply {
            setPadding(0, dp(10), 0, 0)
        }) }
        speech = button("Ler em voz alta") { readCard() }
        column.addView(speech)
        status = label("", 16).apply {
            visibility = View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        column.addView(status)

        circle = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xff6eaaa4.toInt())
            }
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        column.addView(circle, LinearLayout.LayoutParams(dp(90), dp(90)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setMargins(0, dp(16), 0, dp(12))
        })
        breathe = button("Pausar guia de respiração") {
            if (animation == null) startGuide() else stopGuide()
        }
        column.addView(breathe)
        sound = button("Ouvir ruído marrom") {
            wantsSound = !wantsSound
            applySound()
        }
        column.addView(sound)
        column.addView(Switch(this).apply {
            text = "Iniciar som ao abrir"
            textSize = 17f
            minHeight = dp(48)
            isChecked = preferences.getBoolean("autoSound", false)
            setOnCheckedChangeListener { _, enabled ->
                preferences.edit().putBoolean("autoSound", enabled).apply()
            }
        })
        wantsSound = preferences.getBoolean("autoSound", false)
        vibration = Switch(this).apply {
            text = "Vibração no ritmo da respiração"
            isChecked = preferences.getBoolean("vibration", false)
            setOnCheckedChangeListener { _, enabled ->
                preferences.edit().putBoolean("vibration", enabled).apply()
            }
            textSize = 17f
            minHeight = dp(48)
        }
        column.addView(vibration)
        setupVoice()
        startGuide()
    }

    private fun TextView.isAccessibilityHeadingCompat() {
        if (android.os.Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun label(copy: String, size: Int) = TextView(this).apply {
        text = copy
        textSize = size.toFloat()
        setTextColor(0xffe7eeed.toInt())
    }

    private fun button(copy: String, action: () -> Unit) = Button(this).apply {
        text = copy
        isAllCaps = false
        minHeight = dp(52)
        setOnClickListener { action() }
    }

    private fun setupVoice() {
        tts = TextToSpeech(this) { result ->
            runOnUiThread {
                if (isDestroyed || result != TextToSpeech.SUCCESS) return@runOnUiThread
                val engine = tts ?: return@runOnUiThread
                val voice = runCatching {
                    engine.voices?.firstOrNull {
                        it.locale.toLanguageTag() == "pt-BR" && !it.isNetworkConnectionRequired
                    }
                }.getOrNull() ?: return@runOnUiThread
                voiceReady = engine.setVoice(voice) == TextToSpeech.SUCCESS
                engine.setSpeechRate(0.85f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit
                    override fun onDone(id: String?) = finishSpeech(id)
                    @Deprecated("Legacy Android callback")
                    override fun onError(id: String?) = finishSpeech(id, failed = true)
                })
            }
        }
    }

    private var voiceReady = false
    private var utterance = 0

    private fun readCard() {
        if (reading) {
            tts?.stop()
            finishSpeech(utterance.toString())
            return
        }
        if (!voiceReady) {
            showStatus("Voz offline em português indisponível.")
            return
        }
        status.visibility = View.GONE
        reading = true
        speech.text = "Parar leitura"
        applySound()
        val id = (++utterance).toString()
        val text = (listOf(headline) + instructions).joinToString(" ")
        if (tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
            finishSpeech(id, failed = true)
        }
    }

    private fun finishSpeech(id: String?, failed: Boolean = false) {
        runOnUiThread {
            if (isDestroyed || id != utterance.toString() || !reading) return@runOnUiThread
            reading = false
            speech.text = "Ler em voz alta"
            if (failed) showStatus("Leitura indisponível.")
            applySound()
        }
    }

    private fun showStatus(message: String) {
        status.text = message
        status.visibility = View.VISIBLE
    }

    private fun applySound() {
        if (active && wantsSound && !reading) {
            val started = runCatching {
                val audio = player ?: checkNotNull(MediaPlayer.create(this, R.raw.brown_noise))
                    .also {
                        player = it
                        it.isLooping = true
                        it.setVolume(0.20f, 0.20f)
                    }
                audio.start()
            }
            if (started.isFailure) {
                wantsSound = false
                player?.release()
                player = null
                showStatus("Som indisponível.")
            }
        } else {
            player?.let { if (it.isPlaying) it.pause() }
        }
        sound.text = if (wantsSound) "Pausar som" else "Ouvir ruído marrom"
    }

    @Suppress("DEPRECATION")
    private fun startGuide() {
        var wasInhaling = true
        animation = ValueAnimator.ofFloat(0f, 10f).apply {
            duration = 10_000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                val second = it.animatedValue as Float
                val inhaling = second < 4f
                val fraction = if (inhaling) second / 4f else (10f - second) / 6f
                val scale = 0.60f + 0.40f * fraction
                circle.scaleX = scale
                circle.scaleY = scale
                if (inhaling != wasInhaling && active && vibration.isChecked) {
                    val motor = getSystemService(Vibrator::class.java)
                    motor?.vibrate(VibrationEffect.createOneShot(35, 45))
                }
                wasInhaling = inhaling
            }
            start()
        }
        breathe.text = "Pausar guia de respiração"
    }

    private fun stopGuide() {
        animation?.cancel()
        animation = null
        breathe.text = "Retomar guia de respiração"
    }

    override fun onResume() {
        super.onResume()
        active = true
        animation?.resume()
        applySound()
    }

    override fun onPause() {
        active = false
        animation?.pause()
        tts?.stop()
        utterance++
        reading = false
        speech.text = "Ler em voz alta"
        wantsSound = false
        applySound()
        super.onPause()
    }

    override fun onDestroy() {
        animation?.cancel()
        tts?.shutdown()
        player?.release()
        super.onDestroy()
    }
}
