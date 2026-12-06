package com.example.batteryinfo

import android.app.Activity
import android.os.Bundle
import com.example.batteryinfo.data.BatteryInfo
import com.example.batteryinfo.data.BatteryStateMonitor
import com.example.batteryinfo.ui.screen.BatteryScreen
import com.example.batteryinfo.ui.theme.ThemeHelper

class MainActivity : Activity(), BatteryStateMonitor.BatteryStateListener {

    private lateinit var batteryScreen: BatteryScreen
    private lateinit var batteryMonitor: BatteryStateMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.applyDefaultTheme(this)

        batteryScreen = BatteryScreen(this)
        setContentView(batteryScreen.rootView)

        batteryMonitor = BatteryStateMonitor(this)
    }

    override fun onResume() {
        super.onResume()
        batteryMonitor.start(this)
    }

    override fun onPause() {
        super.onPause()
        batteryMonitor.stop()
    }

    override fun onBatteryInfoChanged(info: BatteryInfo) {
        batteryScreen.updateBatteryInfo(info)
    }
}
