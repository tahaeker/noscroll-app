package com.noscroll.app

import android.app.Application
import com.noscroll.app.service.core.rules.RuleEngine

/**
 * NoScroll Uygulama Giriş Noktası.
 * Tek süreçli mimaride yerel kural motorunu açılışta belleğe yükler.
 */
class NoScrollApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        RuleEngine.init(this)
    }
}
