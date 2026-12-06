package com.example.batteryinfo.alerts

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.batteryinfo.MainActivity
import com.example.batteryinfo.R
import com.example.batteryinfo.data.BatteryStatus

/** Плитка быстрых настроек с текущим зарядом и температурой. */
class BatteryTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val info = BatteryStatus.read(this)
        qsTile?.apply {
            state = if (info.isCharging) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = getString(R.string.tile_battery)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = "${info.level}% · ${info.temperature} °C"
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
