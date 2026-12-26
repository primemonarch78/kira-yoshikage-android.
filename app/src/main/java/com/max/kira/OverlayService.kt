package com.max.kira

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

class OverlayService : Service() {
    private var view: TextView? = null
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this) || view != null) return START_NOT_STICKY
        val wm = getSystemService(WindowManager::class.java)
        val orb = TextView(this).apply {
            text = "◉"; textSize = 34f; gravity = Gravity.CENTER
            setTextColor(0xFFECFEFF.toInt()); setBackgroundResource(R.drawable.orb)
            setOnClickListener {
                startActivity(Intent(this@OverlayService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        val size = (72 * resources.displayMetrics.density).toInt()
        val params = WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.END; x = 24; y = 240
        }
        wm.addView(orb, params); view = orb
        return START_STICKY
    }
    override fun onDestroy() {
        view?.let { getSystemService(WindowManager::class.java).removeView(it) }
        view = null; super.onDestroy()
    }
}
