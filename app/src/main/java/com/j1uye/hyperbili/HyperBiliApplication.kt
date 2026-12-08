package com.j1uye.hyperbili

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.j1uye.hyperbili.data.local.UserPreferences
import com.j1uye.hyperbili.data.network.BiliApiService
import com.j1uye.hyperbili.data.network.BiliHttpClient

class HyperBiliApplication : Application(), SingletonImageLoader.Factory {

    lateinit var userPreferences: UserPreferences
        private set

    lateinit var httpClient: BiliHttpClient
        private set

    lateinit var apiService: BiliApiService
        private set

    override fun onCreate() {
        super.onCreate()
        userPreferences = UserPreferences(this)
        httpClient = BiliHttpClient(userPreferences)
        apiService = BiliApiService(httpClient, userPreferences)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .crossfade(true)
            .components {
                add(
                    OkHttpNetworkFetcherFactory(
                        callFactory = { httpClient.okHttpClient }
                    )
                )
            }
            .build()
    }
}
