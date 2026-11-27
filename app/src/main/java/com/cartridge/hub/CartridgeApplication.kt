package com.cartridge.hub

import android.app.Application
import android.os.Build
import com.cartridge.hub.data.service.PackageChangeReceiver
import com.cartridge.hub.data.service.ScreenOffReceiver
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CartridgeApplication : Application() {

    @Inject
    lateinit var packageChangeReceiver: PackageChangeReceiver

    @Inject
    lateinit var screenOffReceiver: ScreenOffReceiver

    override fun onCreate() {
        super.onCreate()
        val packageFilter = PackageChangeReceiver.createIntentFilter()
        val screenOffFilter = ScreenOffReceiver.createIntentFilter()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageChangeReceiver, packageFilter, RECEIVER_EXPORTED)
            registerReceiver(screenOffReceiver, screenOffFilter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(packageChangeReceiver, packageFilter)
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(screenOffReceiver, screenOffFilter)
        }
    }
}
