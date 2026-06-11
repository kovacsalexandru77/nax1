package com.lagradost.cloudstream3.plugins

import android.content.Context
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin

@CloudstreamPlugin
class NapiFilmPlugin : Plugin() {
    override fun load(context: Context) {
        registerMainAPI(NapiFilmProvider())
    }
}
