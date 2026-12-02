package com.cleanesia.data.remote.photon

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Semua respons dipalsukan oleh interceptor terakhir di rantai OkHttp, yang tidak pernah
 * memanggil chain.proceed(). Jadi tidak ada koneksi jaringan sungguhan.
 */
class PhotonClientTest {

    private val fixture: String =
        PhotonClientTest::class.java.classLoader!!.getResource("photon-search.json")!!.readText()

    /** Server palsu: mencatat request terakhir lalu menjawab dengan [code] dan [body]. */
    private class FakeServer(
        private val code: Int = 200,
        private val body: String = """{"features":[]}""",
        private val failure: IOException? = null,
    ) : Interceptor {
        var lastRequest: Request? = null
        var calls = 0

        override fun intercept(chain: Interceptor.Chain): Response {
            calls++
            lastRequest = chain.request()
            failure?.let { throw it }
            return Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("fake")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
    }

    private fun client(server: FakeServer, online: Boolean = true) = PhotonClient(
        httpClient = PhotonClient.buildHttpClient().newBuilder().addInterceptor(server).build(),
        isOnline = { online },
        baseUrl = "https://photon.test/",
    )

    @Test
    fun sendsQueryLimitBiasAndNoLang() = runBlocking {
        val server = FakeServer()
        client(server).search("  parangtritis  ")

        val url = server.lastRequest!!.url
        assertEquals("/api/", url.encodedPath)
        assertEquals("parangtritis", url.queryParameter("q"))
        assertEquals("5", url.queryParameter("limit"))
        assertEquals(PhotonClient.BIAS_LAT, url.queryParameter("lat")!!.toDouble(), 0.0)
        assertEquals(PhotonClient.BIAS_LON, url.queryParameter("lon")!!.toDouble(), 0.0)
        assertEquals("12", url.queryParameter("zoom"))
        assertEquals("0.2", url.queryParameter("location_bias_scale"))
        assertNull(url.queryParameter("lang"))
    }

    @Test
    fun sendsOwnUserAgent() = runBlocking {
        val server = FakeServer()
        client(server).search("bantul")
        assertEquals(PhotonClient.USER_AGENT, server.lastRequest!!.header("User-Agent"))
    }

    @Test
    fun parsesFixtureWithLonLatOrder() = runBlocking {
        val result = client(FakeServer(body = fixture)).search("parangtritis")

        val places = (result as PlaceSearchResult.Success).places
        assertEquals(5, places.size)
        val first = places[0]
        assertEquals("Parangtritis", first.name)
        assertEquals("Bantul, Yogyakarta", first.label)
        assertEquals(-8.0031654, first.lat, 0.0)
        assertEquals(110.3166865, first.lon, 0.0)
        assertEquals("Pantai Parangtritis", places[3].name)
        assertEquals("Parangtritis, Bantul, Yogyakarta", places[3].label)
    }

    @Test
    fun skipsFeaturesWithoutCoordinatesOrName() = runBlocking {
        val body = """
            {"features":[
              {"properties":{"name":"Tanpa geometri"}},
              {"properties":{},"geometry":{"coordinates":[110.0,-8.0]}},
              {"properties":{"street":"Jalan Samas","housenumber":"3"},"geometry":{"coordinates":[110.25,-8.0]}}
            ]}
        """.trimIndent()
        val places = (client(FakeServer(body = body)).search("samas") as PlaceSearchResult.Success).places
        assertEquals(listOf("Jalan Samas 3"), places.map { it.name })
    }

    @Test
    fun blankQueryDoesNotHitNetwork() = runBlocking {
        val server = FakeServer()
        val result = client(server).search("   ")
        assertEquals(PlaceSearchResult.Success(emptyList()), result)
        assertEquals(0, server.calls)
    }

    @Test
    fun offlineDoesNotHitNetwork() = runBlocking {
        val server = FakeServer()
        val result = client(server, online = false).search("bantul")
        assertEquals(PlaceSearchResult.Offline, result)
        assertEquals(0, server.calls)
    }

    @Test
    fun ioFailureBecomesNetworkError() = runBlocking {
        val result = client(FakeServer(failure = IOException("timeout"))).search("bantul")
        assertEquals(PlaceSearchResult.NetworkError, result)
    }

    @Test
    fun rateLimitAndServerErrorBecomeHttpError() = runBlocking {
        assertEquals(PlaceSearchResult.HttpError(429), client(FakeServer(code = 429)).search("bantul"))
        assertEquals(PlaceSearchResult.HttpError(500), client(FakeServer(code = 500)).search("bantul"))
    }

    @Test
    fun malformedBodyBecomesBadResponse() = runBlocking {
        val result = client(FakeServer(body = "<html>bukan json</html>")).search("bantul")
        assertTrue(result is PlaceSearchResult.BadResponse)
    }
}
