package com.moxi.app

import android.os.Bundle
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.moxi.app.player.Player
import com.moxi.app.player.PlayerEngine
import com.moxi.app.player.PlayerFactory
import timber.log.Timber

class NativePlayerActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_STREAM_URL = "extra_stream_url"
    }

    private var player: Player? = null
    private var isPaused = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val streamUrl = intent.getStringExtra(EXTRA_STREAM_URL)?.trim().orEmpty()
        if (streamUrl.isEmpty()) {
            finish()
            return
        }

        val root = FrameLayout(this).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        val surfaceView = SurfaceView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val backButton = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setBackgroundColor(0x66000000)
            setColorFilter(android.graphics.Color.WHITE)
            setPadding(24, 24, 24, 24)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply {
                setMargins(32, 48, 0, 0)
            }
            setOnClickListener { finish() }
        }

        root.addView(surfaceView)
        root.addView(backButton)
        setContentView(root)

        val nativePlayer = try {
            PlayerFactory.create(this, PlayerEngine.MPV)
        } catch (e: Throwable) {
            Timber.w(e, "MPV init failed, falling back to EXO")
            PlayerFactory.create(this, PlayerEngine.EXO)
        }
        player = nativePlayer

        surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                nativePlayer.setSurface(holder.surface)
                nativePlayer.load(streamUrl)
                nativePlayer.play()
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                nativePlayer.setSurface(holder.surface)
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                nativePlayer.setSurface(null)
            }
        })

        surfaceView.setOnClickListener {
            isPaused = !isPaused
            if (isPaused) {
                nativePlayer.pause()
                backButton.visibility = View.VISIBLE
            } else {
                nativePlayer.play()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        player?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            player?.release()
        } catch (_: Throwable) {}
        player = null
    }
}
