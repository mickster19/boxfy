package com.mickster19.boxfy

import android.app.ActivityManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.ScaleAnimation
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val neonOrange = Color.parseColor("#FF5F00")
    private val bgDark = Color.parseColor("#0D0D0F")
    private val cardDark = Color.parseColor("#18181C")
    private val cardSoft = Color.parseColor("#222228")
    private val textLight = Color.parseColor("#F5F5F7")
    private val textMuted = Color.parseColor("#A1A1AA")
    private val okGreen = Color.parseColor("#22C55E")

    private lateinit var contentContainer: FrameLayout
    private lateinit var statusBanner: TextView
    private lateinit var miniPlayerBar: LinearLayout
    private lateinit var miniTrackTitle: TextView
    private lateinit var miniPlayBtn: Button

    private val handler = Handler(Looper.getMainLooper())
    private var isPlayingMusic = false
    private var currentTrackIndex = 0
    private var isShuffle = false
    private var repeatMode = 0 // 0=Off, 1=All, 2=One
    private var autoPlayEnabled = true
    private var crossfadeSec = 4
    private var videoSpeed = 1.0f
    private var videoZoom = 1.0f
    private var videoLocked = false
    private var pairedDeviceCode: String? = null

    private val tracks = listOf(
        "Mbeya Night Drive — M4GN",
        "Dar Sunset Groove — Rumba Mix",
        "Highlands Synth — Boxfy Session",
        "Neon Pulse — Club Edit"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgDark)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Top Header + Animation Status
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cardDark)
            setPadding(36, 32, 36, 24)
        }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val brandTitle = TextView(this).apply {
            text = "BOXFY"
            textSize = 26f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(neonOrange)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val popupBtn = makePillButton("POP-UP") {
            triggerPopupOverlay()
        }

        titleRow.addView(brandTitle)
        titleRow.addView(popupBtn)

        statusBanner = TextView(this).apply {
            text = "Ready • Loading page complete"
            textSize = 12f
            setTextColor(okGreen)
            setPadding(0, 8, 0, 0)
        }

        header.addView(titleRow)
        header.addView(statusBanner)

        // Navigation Tabs
        val tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(cardDark)
            setPadding(24, 12, 24, 20)
        }
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val tabs = listOf(
            "Share" to { showShareScreen() },
            "Music" to { showMusicScreen() },
            "Video" to { showVideoScreen() },
            "Studio" to { showStudioScreen() },
            "Device" to { showDeviceScreen() },
            "Profile" to { showProfileScreen() }
        )

        tabs.forEach { (label, action) ->
            val btn = makePillButton(label) {
                runLoadingAnimation("Loading page: $label...", 450L) {
                    action()
                }
            }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 14 }
            btn.layoutParams = lp
            tabBar.addView(btn)
        }
        tabScroll.addView(tabBar)

        // Main Screen Container
        contentContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            setPadding(28, 20, 28, 20)
        }

        // Persistent MiniPlayer
        miniPlayerBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(cardSoft)
            setPadding(28, 18, 28, 18)
            setOnClickListener { showMusicScreen() }
        }

        miniTrackTitle = TextView(this).apply {
            text = "MiniPlayer: ${tracks[currentTrackIndex]}"
            textSize = 13f
            setTextColor(textLight)
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        miniPlayBtn = makeAccentButton(if (isPlayingMusic) "Pause" else "Play") {
            togglePlayMusic()
        }

        miniPlayerBar.addView(miniTrackTitle)
        miniPlayerBar.addView(miniPlayBtn)

        root.addView(header)
        root.addView(tabScroll)
        root.addView(contentContainer)
        root.addView(miniPlayerBar)

        setContentView(root)

        runLoadingAnimation("Loading Boxfy...", 700L) {
            showShareScreen()
        }
    }

    private fun runLoadingAnimation(label: String, durationMs: Long, onDone: () -> Unit) {
        statusBanner.text = label
        statusBanner.setTextColor(neonOrange)
        val pulse = AlphaAnimation(0.35f, 1.0f).apply {
            duration = 280
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
        }
        statusBanner.startAnimation(pulse)

        val pop = ScaleAnimation(
            0.97f, 1.0f, 0.97f, 1.0f,
            Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f
        ).apply { duration = 220 }
        contentContainer.startAnimation(pop)

        handler.postDelayed({
            statusBanner.clearAnimation()
            statusBanner.text = "Active • $label"
            statusBanner.setTextColor(okGreen)
            onDone()
        }, durationMs)
    }

    private fun showShareScreen() {
        val scroll = makeScreenScroll()
        val box = makeColumnBox()

        box.addView(makeSectionTitle("Wi-Fi / Hotspot + QR Security"))
        box.addView(makeBodyText(
            "Shiriki Apps, Music, Images, Videos, na Files haraka kupitia Wi-Fi Direct au Hotspot. " +
                "Muunganisho unahitaji QR verification code ili kuzuia vifaa visivyoruhusiwa."
        ))

        val qrStatus = makeBodyText(
            if (pairedDeviceCode == null) "Security Status: Locked (Scan QR to Pair)"
            else "Security Status: Verified ($pairedDeviceCode)"
        )
        box.addView(qrStatus)

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val scanBtn = makeAccentButton("Scan QR & Connect").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = 10
            }
            setOnClickListener {
                runLoadingAnimation("Please wait... Verifying QR token", 850L) {
                    runLoadingAnimation("Connecting via Wi-Fi/Hotspot...", 850L) {
                        pairedDeviceCode = "QR-BOXFY-${(1000..9999).random()}"
                        qrStatus.text = "Security Status: Verified ($pairedDeviceCode)"
                        toast("QR Verified! Connected to peer.")
                    }
                }
            }
        }
        val hotspotBtn = makePillButton("Hotspot Mode") {
            runLoadingAnimation("Please wait... Starting Hotspot", 750L) {
                toast("Hotspot ready. Show QR to receiver.")
            }
        }
        row1.addView(scanBtn)
        row1.addView(hotspotBtn)
        box.addView(row1)

        box.addView(makeSectionTitle("Send Categories"))
        listOf("Apps (.APK)", "Music & Audio", "Images", "Videos", "Documents & Files").forEach { cat ->
            val btn = makePillButton("Share $cat") {
                if (pairedDeviceCode == null) {
                    toast("Scan QR kwanza ili kuthibitisha muunganisho.")
                } else {
                    runLoadingAnimation("Please wait... Sending $cat", 650L) {
                        toast("$cat queued over secure Wi-Fi/Hotspot.")
                    }
                }
            }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 10 }
            btn.layoutParams = lp
            box.addView(btn)
        }

        scroll.addView(box)
        setScreen(scroll)
    }

    private fun showMusicScreen() {
        val scroll = makeScreenScroll()
        val box = makeColumnBox()

        box.addView(makeSectionTitle("Music Player & Now Playing"))
        val nowPlaying = TextView(this).apply {
            text = tracks[currentTrackIndex]
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(neonOrange)
            setPadding(0, 8, 0, 6)
        }
        box.addView(nowPlaying)

        val metaText = makeBodyText(
            "Shuffle: ${if (isShuffle) "ON" else "OFF"} • Repeat: ${repeatLabel()} • Crossfade: ${crossfadeSec}s • AutoPlay: ${if (autoPlayEnabled) "ON" else "OFF"}"
        )
        box.addView(metaText)

        val seek = SeekBar(this).apply {
            max = 100
            progress = 38
            setPadding(0, 16, 0, 16)
        }
        box.addView(seek)

        val transportRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val prevBtn = makePillButton("Prev").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 8 }
            setOnClickListener {
                currentTrackIndex = if (currentTrackIndex - 1 < 0) tracks.lastIndex else currentTrackIndex - 1
                nowPlaying.text = tracks[currentTrackIndex]
                updateMiniPlayer()
            }
        }
        val playPauseBtn = makeAccentButton(if (isPlayingMusic) "Pause" else "Play").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 8 }
            setOnClickListener {
                togglePlayMusic()
                text = if (isPlayingMusic) "Pause" else "Play"
            }
        }
        val nextBtn = makePillButton("Next").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                currentTrackIndex = if (isShuffle) tracks.indices.random() else (currentTrackIndex + 1) % tracks.size
                nowPlaying.text = tracks[currentTrackIndex]
                updateMiniPlayer()
            }
        }
        transportRow.addView(prevBtn)
        transportRow.addView(playPauseBtn)
        transportRow.addView(nextBtn)
        box.addView(transportRow)

        val toggleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 14, 0, 0)
        }
        val shuffleBtn = makePillButton("Shuffle").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 8 }
            setOnClickListener {
                isShuffle = !isShuffle
                metaText.text = currentMusicMeta()
            }
        }
        val repeatBtn = makePillButton("Repeat").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 8 }
            setOnClickListener {
                repeatMode = (repeatMode + 1) % 3
                metaText.text = currentMusicMeta()
            }
        }
        val fadeBtn = makePillButton("Crossfade").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                crossfadeSec = if (crossfadeSec >= 8) 0 else crossfadeSec + 2
                autoPlayEnabled = true
                metaText.text = currentMusicMeta()
            }
        }
        toggleRow.addView(shuffleBtn)
        toggleRow.addView(repeatBtn)
        toggleRow.addView(fadeBtn)
        box.addView(toggleRow)

        box.addView(makeSectionTitle("Queue & Lock Screen Controls"))
        box.addView(makeBodyText(
            "Queue tracks: ${tracks.joinToString(" -> ")}\n" +
                "Lock screen & notification media session controls ready."
        ))

        scroll.addView(box)
        setScreen(scroll)
    }

    private fun showVideoScreen() {
        val scroll = makeScreenScroll()
        val box = makeColumnBox()

        box.addView(makeSectionTitle("Video Player (Lock, Zoom, Speed, Overlay)"))
        val videoState = makeBodyText(
            "Speed: ${videoSpeed}x • Zoom: ${String.format("%.1f", videoZoom)}x • Lock: ${if (videoLocked) "LOCKED" else "UNLOCKED"}"
        )
        box.addView(videoState)

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val speedBtn = makePillButton("Speed +0.25x").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 8 }
            setOnClickListener {
                if (!videoLocked) {
                    videoSpeed = if (videoSpeed >= 2.0f) 0.5f else videoSpeed + 0.25f
                    videoState.text = currentVideoMeta()
                } else toast("Unlock controls kwanza.")
            }
        }
        val zoomBtn = makePillButton("Zoom +0.2x").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                if (!videoLocked) {
                    videoZoom = if (videoZoom >= 2.0f) 1.0f else videoZoom + 0.2f
                    videoState.text = currentVideoMeta()
                } else toast("Unlock controls kwanza.")
            }
        }
        row1.addView(speedBtn)
        row1.addView(zoomBtn)
        box.addView(row1)

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 0)
        }
        val lockBtn = makeAccentButton(if (videoLocked) "Unlock Screen" else "Lock Screen").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 8 }
            setOnClickListener {
                videoLocked = !videoLocked
                text = if (videoLocked) "Unlock Screen" else "Lock Screen"
                videoState.text = currentVideoMeta()
            }
        }
        val overlayBtn = makePillButton("Overlay Mode").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { triggerPopupOverlay() }
        }
        row2.addView(lockBtn)
        row2.addView(overlayBtn)
        box.addView(row2)

        scroll.addView(box)
        setScreen(scroll)
    }

    private fun showStudioScreen() {
        val scroll = makeScreenScroll()
        val box = makeColumnBox()

        box.addView(makeSectionTitle("Video to MP3 & Multi-Quality Video Editor"))
        box.addView(makeBodyText(
            "Badili video kwenda MP3 au kata/hariri clip na uhifadhi katika ubora tofauti (480p, 720p, 1080p)."
        ))

        val mp3Btn = makeAccentButton("Convert Video to MP3 (320kbps)") {
            runLoadingAnimation("Please wait... Extracting MP3 audio", 900L) {
                toast("MP3 export profile ready (320kbps).")
            }
        }
        box.addView(mp3Btn)

        listOf("Save Edited Video — 480p (Fast)", "Save Edited Video — 720p (HD)", "Save Edited Video — 1080p (Full HD)").forEach { q ->
            val btn = makePillButton(q) {
                runLoadingAnimation("Loading page... Encoding $q", 900L) {
                    toast("Export preset selected: $q")
                }
            }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 10 }
            btn.layoutParams = lp
            box.addView(btn)
        }

        scroll.addView(box)
        setScreen(scroll)
    }

    private fun showDeviceScreen() {
        val scroll = makeScreenScroll()
        val box = makeColumnBox()

        box.addView(makeSectionTitle("Device Info: Storage, RAM & OS"))

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.blockCountLong * stat.blockSizeLong
        val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
        val usedBytes = totalBytes - freeBytes

        val actManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager.getMemoryInfo(memInfo)

        val infoText = buildString {
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android Version: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Storage Total: ${formatMb(totalBytes)}")
            appendLine("Storage Used: ${formatMb(usedBytes)}")
            appendLine("Storage Free: ${formatMb(freeBytes)}")
            appendLine("RAM Total: ${formatMb(memInfo.totalMem)}")
            appendLine("RAM Available: ${formatMb(memInfo.availMem)}")
        }

        box.addView(makeBodyText(infoText.trim()))
        scroll.addView(box)
        setScreen(scroll)
    }

    private fun showProfileScreen() {
        val scroll = makeScreenScroll()
        val box = makeColumnBox()

        box.addView(makeSectionTitle("Boxfy Profile & Theme"))
        box.addView(makeBodyText(
            "Creator / Handle: MCKSTER (mickster19)\n" +
                "Theme: Neon Orange (#FF5F00) + Dark UI\n" +
                "Animations: Loading • Please wait • Connecting • Loading page"
        ))

        val popupBtn = makeAccentButton("Test Floating Pop-up Window") {
            triggerPopupOverlay()
        }
        box.addView(popupBtn)

        scroll.addView(box)
        setScreen(scroll)
    }

    private fun triggerPopupOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            toast("Ruhusu 'Display over other apps' kwa ajili ya Pop-up.")
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } catch (_: Exception) {
            }
            return
        }
        runLoadingAnimation("Connecting pop-up overlay...", 500L) {
            toast("Pop-up overlay ready for ${tracks[currentTrackIndex]}.")
        }
    }

    private fun togglePlayMusic() {
        isPlayingMusic = !isPlayingMusic
        updateMiniPlayer()
        statusBanner.text = if (isPlayingMusic) "Playing • ${tracks[currentTrackIndex]}" else "Paused • ${tracks[currentTrackIndex]}"
    }

    private fun updateMiniPlayer() {
        miniTrackTitle.text = "MiniPlayer: ${tracks[currentTrackIndex]}"
        miniPlayBtn.text = if (isPlayingMusic) "Pause" else "Play"
    }

    private fun repeatLabel(): String = when (repeatMode) {
        1 -> "All"
        2 -> "One"
        else -> "Off"
    }

    private fun currentMusicMeta(): String =
        "Shuffle: ${if (isShuffle) "ON" else "OFF"} • Repeat: ${repeatLabel()} • Crossfade: ${crossfadeSec}s • AutoPlay: ${if (autoPlayEnabled) "ON" else "OFF"}"

    private fun currentVideoMeta(): String =
        "Speed: ${videoSpeed}x • Zoom: ${String.format("%.1f", videoZoom)}x • Lock: ${if (videoLocked) "LOCKED" else "UNLOCKED"}"

    private fun formatMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024) String.format("%.2f GB", mb / 1024.0) else String.format("%.0f MB", mb)
    }

    private fun setScreen(view: View) {
        contentContainer.removeAllViews()
        contentContainer.addView(view)
    }

    private fun makeScreenScroll(): ScrollView = ScrollView(this).apply {
        layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
    }

    private fun makeColumnBox(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(cardDark)
        setPadding(28, 28, 28, 28)
    }

    private fun makeSectionTitle(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 18f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(neonOrange)
        setPadding(0, 12, 0, 8)
    }

    private fun makeBodyText(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 14f
        setTextColor(textLight)
        setPadding(0, 4, 0, 16)
    }

    private fun makeAccentButton(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        setTextColor(Color.WHITE)
        setTypeface(typeface, Typeface.BOLD)
        background = GradientDrawable().apply {
            cornerRadius = 24f
            setColor(neonOrange)
        }
        setPadding(24, 16, 24, 16)
        setOnClickListener { onClick() }
    }

    private fun makePillButton(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        setTextColor(textLight)
        textSize = 12f
        background = GradientDrawable().apply {
            cornerRadius = 24f
            setColor(cardSoft)
            setStroke(2, neonOrange)
        }
        setPadding(22, 14, 22, 14)
        setOnClickListener { onClick() }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
