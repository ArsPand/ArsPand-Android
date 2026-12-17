package io.github.crazyfull.arspand

import android.app.Application
import io.github.crazyfull.arspand.data.Repository

class ArsPandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repository.init(this)
    }
}
