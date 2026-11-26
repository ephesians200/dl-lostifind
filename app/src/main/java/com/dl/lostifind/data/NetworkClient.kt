package com.dl.lostifind.data

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * A single OkHttpClient shared across the whole app.
 *
 * OkHttpClient is meant to be reused — it owns a connection pool, thread pool
 * and cache internally, so creating a new one per screen/ViewModel (as the
 * app previously did in AppViewModel) throws that reuse away and wastes
 * sockets/threads. Lazily initialized so it's only built the first time it's
 * actually needed.
 */
object NetworkClient {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
