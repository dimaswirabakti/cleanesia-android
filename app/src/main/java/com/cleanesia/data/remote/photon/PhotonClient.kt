package com.cleanesia.data.remote.photon

import android.content.Context
import com.cleanesia.core.network.isOnlineNow
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit

// endpoint pencarian Photon
// parameter lang sengaja nggak dikirim biar server balikin nama lokal tempat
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

// bentuk JSON dari Photon (GeoJSON), cukup field yang dipakai aja karena sisanya diabaikan parser
@Serializable
internal data class PhotonResponse(val features: List<PhotonFeature> = emptyList())

@Serializable
internal data class PhotonFeature(
    val geometry: PhotonGeometry? = null,
    val properties: PhotonProperties = PhotonProperties(),
)

// urutan koordinat GeoJSON itu [lon, lat], kebalikan dari kebiasaan kita
@Serializable
internal data class PhotonGeometry(val coordinates: List<Double> = emptyList())

@Serializable
internal data class PhotonProperties(
    val name: String? = null,
    val street: String? = null,
    val housenumber: String? = null,
    val district: String? = null,
    val city: String? = null,
    val county: String? = null,
    val state: String? = null,
)

// satu hasil pencarian yang siap ditampilkan, label contohnya "Kretek, Bantul, Yogyakarta"
data class Place(val name: String, val label: String, val lat: Double, val lon: Double)

// semua kemungkinan hasil dibikin jadi tipe biar layar bisa pilih pesan yang pas tanpa try-catch
sealed interface PlaceSearchResult {
    data class Success(val places: List<Place>) : PlaceSearchResult
    data object Offline : PlaceSearchResult
    data object NetworkError : PlaceSearchResult
    data class HttpError(val code: Int) : PlaceSearchResult
    data object BadResponse : PlaceSearchResult
}

// server publik Photon nggak dijamin selalu hidup, makanya semua error dibalikin sebagai hasil biasa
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
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return PlaceSearchResult.Success(emptyList())
        // kalau luring langsung balik, nggak usah nunggu timeout
        if (!isOnline()) return PlaceSearchResult.Offline
        return try {
            val response = api.search(
                query = trimmed,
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
        private const val RESULT_LIMIT = 5

        // dipakai juga buat tile osmdroid, kebijakan OSM minta User-Agent yang nyebut nama aplikasi
        const val USER_AGENT = "Cleanesia/1.0 (Android; com.cleanesia)"

        // titik tengah pesisir Bantul, hasil di sekitar sini diutamakan tapi wilayah lain tetap bisa muncul
        const val BIAS_LAT = -8.0086
        const val BIAS_LON = 110.2800
        private const val BIAS_ZOOM = 12

        // makin kecil, tempat kecil yang dekat Bantul makin menang lawan kota besar yang jauh
        private const val BIAS_SCALE = 0.2

        private val json = Json { ignoreUnknownKeys = true }

        // timeout dibikin pendek biar pengguna nggak nunggu lama kalau server lambat
        internal fun buildHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
            }
            .connectTimeout(5, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()

        fun create(context: Context): PhotonClient {
            val appContext = context.applicationContext
            return PhotonClient(httpClient = buildHttpClient(), isOnline = { isOnlineNow(appContext) })
        }
    }
}

// fitur tanpa koordinat atau tanpa nama dibuang karena nggak bisa ditampilkan
private fun PhotonFeature.toPlace(): Place? {
    val coordinates = geometry?.coordinates ?: return null
    if (coordinates.size < 2) return null
    val props = properties
    val street = listOfNotNull(props.street, props.housenumber).joinToString(" ").ifEmpty { null }
    val name = props.name ?: street ?: props.city ?: return null
    val label = listOfNotNull(props.district, props.city, props.county, props.state)
        .distinct()
        .filter { it != name }
        .joinToString(", ")
    return Place(name = name, label = label, lat = coordinates[1], lon = coordinates[0])
}
