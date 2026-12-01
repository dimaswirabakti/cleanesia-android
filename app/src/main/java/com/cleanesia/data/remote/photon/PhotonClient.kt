package com.cleanesia.data.remote.photon

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Satu hasil pencarian lokasi. */
data class Place(
    val name: String,
    /** Keterangan wilayah, misalnya "Kretek, Bantul, Daerah Istimewa Yogyakarta". */
    val label: String,
    val lat: Double,
    val lon: Double,
)

sealed interface PlaceSearchResult {
    data class Success(val places: List<Place>) : PlaceSearchResult

    /** Perangkat tidak punya koneksi; request tidak dikirim. */
    data object Offline : PlaceSearchResult

    /** Koneksi gagal atau timeout. */
    data object NetworkError : PlaceSearchResult

    /** Server menjawab dengan status selain 2xx, misalnya 429 saat dibatasi. */
    data class HttpError(val code: Int) : PlaceSearchResult

    /** Respons tidak bisa dibaca sebagai GeoJSON Photon. */
    data object BadResponse : PlaceSearchResult
}

/**
 * Client pencarian lokasi Photon. Server publik photon.komoot.io bersifat fair use tanpa
 * jaminan ketersediaan, jadi semua kegagalan dikembalikan sebagai [PlaceSearchResult],
 * bukan exception. Debounce dan pembatalan request lama diatur oleh pemanggil.
 */
class PhotonClient internal constructor(
    httpClient: OkHttpClient,
    private val isOnline: () -> Boolean,
    baseUrl: String = BASE_URL,
) {
    private val api: PhotonApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(httpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(PhotonApi::class.java)

    suspend fun search(query: String): PlaceSearchResult {
        val q = query.trim()
        if (q.isEmpty()) return PlaceSearchResult.Success(emptyList())
        if (!isOnline()) return PlaceSearchResult.Offline
        return try {
            val response = api.search(
                query = q,
                limit = RESULT_LIMIT,
                lat = BIAS_LAT,
                lon = BIAS_LON,
                zoom = BIAS_ZOOM,
                locationBiasScale = BIAS_SCALE,
            )
            PlaceSearchResult.Success(response.features.mapNotNull { it.toPlace() })
        } catch (e: HttpException) {
            PlaceSearchResult.HttpError(e.code())
        } catch (e: SerializationException) {
            PlaceSearchResult.BadResponse
        } catch (e: IOException) {
            PlaceSearchResult.NetworkError
        }
    }

    companion object {
        private const val BASE_URL = "https://photon.komoot.io/"

        /** User-Agent unik untuk Photon, terpisah dari User-Agent tile osmdroid. */
        const val USER_AGENT = "Cleanesia/1.0 (Android; com.cleanesia)"

        const val RESULT_LIMIT = 5

        /**
         * Titik bias: tengah pesisir Bantul antara Pantai Baru (-7.9899, 110.2229) dan
         * Pantai Parangtritis (-8.0273, 110.3370), area yang sama dengan peta cadangan.
         * Bias hanya mengutamakan hasil di sekitar titik ini, tidak membatasi wilayah.
         */
        const val BIAS_LAT = -8.0086
        const val BIAS_LON = 110.2800

        /** Radius fokus setara zoom peta; 12 adalah default Photon. */
        const val BIAS_ZOOM = 12

        /**
         * 0.0 mengabaikan ketenaran tempat, 1.0 menyamakan bobotnya dengan jarak (default 0.4).
         * Nilai rendah membuat tempat kecil di dekat Bantul mengalahkan kota besar yang jauh.
         */
        const val BIAS_SCALE = 0.2

        private val json = Json { ignoreUnknownKeys = true }

        /** OkHttp dengan User-Agent Photon dan batas waktu pendek. */
        internal fun buildHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", USER_AGENT)
                        .build()
                )
            }
            .connectTimeout(5, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()

        fun create(context: Context): PhotonClient {
            val cm = context.applicationContext.getSystemService(ConnectivityManager::class.java)
            return PhotonClient(
                httpClient = buildHttpClient(),
                isOnline = {
                    cm.getNetworkCapabilities(cm.activeNetwork)
                        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                },
            )
        }
    }
}

private fun PhotonFeature.toPlace(): Place? {
    val coords = geometry?.coordinates ?: return null
    if (coords.size < 2) return null
    val p = properties
    val street = listOfNotNull(p.street, p.housenumber).joinToString(" ").ifEmpty { null }
    val name = p.name ?: street ?: p.city ?: return null
    val label = listOfNotNull(p.district, p.city, p.county, p.state)
        .distinct()
        .filter { it != name }
        .joinToString(", ")
    return Place(name = name, label = label, lat = coords[1], lon = coords[0])
}
