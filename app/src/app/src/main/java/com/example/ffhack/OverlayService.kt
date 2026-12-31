package com.example.ffhack

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat

object HackState {
    @Volatile var espEnabled = false
    @Volatile var aimbotEnabled = false
    @Volatile var antiBanEnabled = true
    // offsets — update per game version
    @Volatile var il2cppBase: Long = 0
    @Volatile var entityListOffset: Long = 0x0      // placeholder
    @Volatile var viewMatrixOffset: Long = 0x0      // placeholder
    @Volatile var entityPosOffset: Long = 0x0       // placeholder
    @Volatile var entityStride: Long = 0x0          // placeholder
    @Volatile var entityCount: Int = 0              // placeholder
}

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var espView: EspView? = null
    private var panel: PanelView? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForeground(1, buildNotification())

        if (HackState.antiBanEnabled && NativeBridge.isCompromised()) {
            stopSelf()
            return
        }

        // attach to game
        val r = NativeBridge.attach("com.dts.freefireth")
        if (r == 0) {
            HackState.il2cppBase = NativeBridge.getModuleBase("libil2cpp.so")
        }

        addOverlays()
    }

    private fun buildNotification(): Notification {
        val ch = "ffhack"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(ch) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(ch, "FF Hack",
                        NotificationManager.IMPORTANCE_LOW))
            }
        }
        return NotificationCompat.Builder(this, ch)
            .setContentTitle("FF Hack")
            .setContentText("running")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
    }

    private fun addOverlays() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

        // full-screen ESP layer (not touchable)
        espView = EspView(this).also {
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT)
            lp.gravity = Gravity.TOP or Gravity.START
            wm.addView(it, lp)
        }

        // draggable panel
        panel = PanelView(this).also {
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT)
            lp.gravity = Gravity.TOP or Gravity.START
            lp.x = 40; lp.y = 200
            wm.addView(it, lp)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        espView?.let { wm.removeView(it) }
        panel?.let { wm.removeView(it) }
        NativeBridge.detach()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
