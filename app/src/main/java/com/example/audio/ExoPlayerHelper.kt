package com.example.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object ExoPlayerHelper {

    private val sharedOkHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    @OptIn(UnstableApi::class)
    fun buildAudioPlayer(
        context: Context,
        usage: Int = C.USAGE_MEDIA,
        handleAudioFocus: Boolean = true,
        networkWakeLock: Boolean = false
    ): ExoPlayer {
        val httpFactory = OkHttpDataSource.Factory(sharedOkHttp)
            .setUserAgent("AlDanafIslamicApp/1.0 (Android)")
            .setDefaultRequestProperties(mapOf("Accept" to "*/*"))
        val dataSourceFactory = DefaultDataSource.Factory(context.applicationContext, httpFactory)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000,
                50_000,
                1_500,
                2_500
            )
            .build()

        return ExoPlayer.Builder(context.applicationContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, handleAudioFocus)
            .setHandleAudioBecomingNoisy(true)
            .apply {
                if (networkWakeLock) {
                    setWakeMode(C.WAKE_MODE_NETWORK)
                }
            }
            .build()
    }

    @OptIn(UnstableApi::class)
    fun rawResourceUri(resId: Int): Uri = RawResourceDataSource.buildRawResourceUri(resId)
}
