package com.aetherops.xr.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.aetherops.xr.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
