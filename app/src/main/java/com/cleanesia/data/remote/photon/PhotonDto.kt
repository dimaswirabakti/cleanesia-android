package com.cleanesia.data.remote.photon

import kotlinx.serialization.Serializable

/**
 * Respons Photon berformat GeoJSON FeatureCollection. Hanya field yang dipakai yang
 * dideklarasikan; sisanya diabaikan oleh parser (ignoreUnknownKeys).
 */
@Serializable
internal data class PhotonResponse(
    val features: List<PhotonFeature> = emptyList(),
)

@Serializable
internal data class PhotonFeature(
    val geometry: PhotonGeometry? = null,
    val properties: PhotonProperties = PhotonProperties(),
)

/** Urutan [coordinates] mengikuti GeoJSON: [lon, lat]. */
@Serializable
internal data class PhotonGeometry(
    val coordinates: List<Double> = emptyList(),
)

@Serializable
internal data class PhotonProperties(
    val name: String? = null,
    val street: String? = null,
    val housenumber: String? = null,
    val district: String? = null,
    val city: String? = null,
    val county: String? = null,
    val state: String? = null,
    val country: String? = null,
)
