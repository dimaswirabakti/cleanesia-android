package com.cleanesia.data.remote.photon

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Endpoint pencarian Photon (photon.komoot.io).
 * Parameter `lang` sengaja tidak dikirim: dokumentasi Photon tidak mencantumkan bahasa
 * Indonesia, dan tanpa `lang` server mengembalikan nama lokal tempat.
 */
internal interface PhotonApi {
    @GET("api/")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int,
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("zoom") zoom: Int,
        @Query("location_bias_scale") locationBiasScale: Double,
    ): PhotonResponse
}
