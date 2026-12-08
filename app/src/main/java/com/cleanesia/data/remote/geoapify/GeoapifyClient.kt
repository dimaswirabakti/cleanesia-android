package com.cleanesia.data.remote.geoapify

import android.content.Context
import com.cleanesia.BuildConfig
import com.cleanesia.core.network.isOnlineNow
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

// endpoint autocomplete Geoapify
internal interface GeoapifyApi {
    @GET("v1/geocode/autocomplete")
    suspend fun search(
        @Query("text") query: String,
        // null berarti semua jenis, Retrofit nggak ikut mengirim parameternya
        @Query("type") type: String?,
        @Query("limit") limit: Int,
        @Query("lang") lang: String,
        @Query("bias") bias: String,
        @Query("apiKey") apiKey: String,
    ): GeoapifyResponse
}

// bentuk JSON dari Geoapify (GeoJSON), cukup field yang dipakai aja karena sisanya diabaikan parser
@Serializable
internal data class GeoapifyResponse(val features: List<GeoapifyFeature> = emptyList())

@Serializable
internal data class GeoapifyFeature(
    val geometry: GeoapifyGeometry? = null,
    val properties: GeoapifyProperties = GeoapifyProperties(),
)

// urutan koordinat GeoJSON itu [lon, lat], kebalikan dari kebiasaan kita
@Serializable
internal data class GeoapifyGeometry(val coordinates: List<Double> = emptyList())

// di data Indonesia, city biasanya berisi desa dan municipality berisi kecamatan
@Serializable
internal data class GeoapifyProperties(
    val name: String? = null,
    val street: String? = null,
    val housenumber: String? = null,
    val city: String? = null,
    val municipality: String? = null,
    val county: String? = null,
    val state: String? = null,
)

// satu hasil pencarian yang siap ditampilkan, label contohnya "Kretek, Bantul, Yogyakarta"
data class Place(val name: String, val label: String, val lat: Double, val lon: Double)

// semua kemungkinan hasil dibikin jadi tipe biar layar bisa pilih pesan yang pas tanpa try-catch
sealed interface PlaceSearchResult {
    data class Success(val places: List<Place>) : PlaceSearchResult
    data object NoApiKey : PlaceSearchResult
    data object Offline : PlaceSearchResult
    data object NetworkError : PlaceSearchResult
    data class HttpError(val code: Int) : PlaceSearchResult
    data object BadResponse : PlaceSearchResult
}

// layanan luar nggak dijamin selalu hidup, makanya semua error dibalikin sebagai hasil biasa
class GeoapifyClient internal constructor(
    httpClient: OkHttpClient,
    private val apiKey: String,
    private val isOnline: () -> Boolean,
    baseUrl: String = BASE_URL,
) {
    private val api: GeoapifyApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(httpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(GeoapifyApi::class.java)

    suspend fun search(query: String): PlaceSearchResult {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return PlaceSearchResult.Success(emptyList())
        if (apiKey.isBlank()) return PlaceSearchResult.NoApiKey
        // kalau luring langsung balik, nggak usah nunggu timeout
        if (!isOnline()) return PlaceSearchResult.Offline
        return try {
            // autocomplete umum sering nggak mengangkat pantai, jadi ditambah request khusus tempat (amenity)
            val (amenities, general) = coroutineScope {
                listOf("amenity", null).map { type ->
                    async {
                        api.search(
                            query = trimmed,
                            type = type,
                            limit = RESULT_LIMIT,
                            lang = LANGUAGE,
                            // Geoapify minta urutan lon,lat
                            bias = "proximity:$BIAS_LON,$BIAS_LAT",
                            apiKey = apiKey,
                        ).features
                    }
                }.awaitAll()
            }
            // diselang-seling biar desa dan jalan dari hasil umum nggak tergusur
            val merged = (0 until RESULT_LIMIT).flatMap { listOfNotNull(amenities.getOrNull(it), general.getOrNull(it)) }
            PlaceSearchResult.Success(merged.mapNotNull { it.toPlace() }.distinct().take(RESULT_LIMIT))
        } catch (e: HttpException) {
            PlaceSearchResult.HttpError(e.code())
        } catch (e: SerializationException) {
            PlaceSearchResult.BadResponse
        } catch (e: IOException) {
            PlaceSearchResult.NetworkError
        }
    }

    companion object {
        private const val BASE_URL = "https://api.geoapify.com/"
        private const val RESULT_LIMIT = 5

        // tanpa ini nama tempat keluar dalam bahasa Inggris, misalnya "Depok Beach"
        private const val LANGUAGE = "id"

        // dipakai juga buat tile osmdroid, kebijakan OSM minta User-Agent yang nyebut nama aplikasi
        const val USER_AGENT = "Cleanesia/1.0 (Android; com.cleanesia)"

        // titik tengah pesisir Bantul, hasil di sekitar sini diutamakan tapi wilayah lain tetap bisa muncul
        const val BIAS_LAT = -8.0086
        const val BIAS_LON = 110.2800

        private val json = Json { ignoreUnknownKeys = true }

        // timeout dibikin pendek biar pengguna nggak nunggu lama kalau server lambat
        internal fun buildHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
            }
            .connectTimeout(5, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()

        fun create(context: Context): GeoapifyClient {
            val appContext = context.applicationContext
            return GeoapifyClient(
                httpClient = buildHttpClient(),
                apiKey = BuildConfig.GEOAPIFY_API_KEY,
                isOnline = { isOnlineNow(appContext) },
            )
        }
    }
}

// fitur tanpa koordinat atau tanpa nama dibuang karena nggak bisa ditampilkan
private fun GeoapifyFeature.toPlace(): Place? {
    val coordinates = geometry?.coordinates ?: return null
    if (coordinates.size < 2) return null
    val props = properties
    val street = listOfNotNull(props.street, props.housenumber).joinToString(" ").ifEmpty { null }
    val name = props.name ?: street ?: props.city ?: return null
    val label = listOfNotNull(props.city, props.municipality, props.county, props.state)
        .distinct()
        .filter { it != name }
        .joinToString(", ")
    return Place(name = name, label = label, lat = coordinates[1], lon = coordinates[0])
}
