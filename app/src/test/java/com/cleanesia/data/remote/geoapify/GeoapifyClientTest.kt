package com.cleanesia.data.remote.geoapify

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList

// semua respons dipalsukan interceptor terakhir yang nggak pernah manggil chain.proceed()
// jadi test ini nggak butuh koneksi internet maupun API key sungguhan
class GeoapifyClientTest {

    private val fixture: String =
        GeoapifyClientTest::class.java.classLoader!!.getResource("geoapify-search.json")!!.readText()

    // server palsu yang nyatat semua request lalu jawab pakai code dan body yang diminta
    private class FakeServer(
        private val code: Int = 200,
        private val body: String = """{"features":[]}""",
        private val failure: IOException? = null,
        private val amenityBody: String = body,
    ) : Interceptor {
        // dua request jalan barengan, jadi list-nya harus aman dipakai banyak thread
        val requests = CopyOnWriteArrayList<Request>()

        override fun intercept(chain: Interceptor.Chain): Response {
            requests += chain.request()
            failure?.let { throw it }
            val reply = if (chain.request().url.queryParameter("type") == "amenity") amenityBody else body
            return Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("fake")
                .body(reply.toResponseBody("application/json".toMediaType()))
                .build()
        }
    }

    private fun client(server: FakeServer, online: Boolean = true, apiKey: String = "test-key") = GeoapifyClient(
        httpClient = GeoapifyClient.buildHttpClient().newBuilder().addInterceptor(server).build(),
        apiKey = apiKey,
        isOnline = { online },
        baseUrl = "https://geoapify.test/",
    )

    @Test
    fun sendsAmenityAndGeneralRequest() = runBlocking {
        val server = FakeServer()
        client(server).search("  parangtritis  ")

        assertEquals(2, server.requests.size)
        assertEquals(setOf("amenity", null), server.requests.map { it.url.queryParameter("type") }.toSet())
        for (url in server.requests.map { it.url }) {
            assertEquals("/v1/geocode/autocomplete", url.encodedPath)
            assertEquals("parangtritis", url.queryParameter("text"))
            assertEquals("5", url.queryParameter("limit"))
            assertEquals("id", url.queryParameter("lang"))
            assertEquals(
                "proximity:${GeoapifyClient.BIAS_LON},${GeoapifyClient.BIAS_LAT}",
                url.queryParameter("bias"),
            )
            assertEquals("test-key", url.queryParameter("apiKey"))
        }
    }

    @Test
    fun mergesAmenityFirstWithoutDuplicatesUpToLimit() = runBlocking {
        fun body(vararg names: String) = names.joinToString(",", """{"features":[""", "]}") {
            """{"properties":{"name":"$it"},"geometry":{"coordinates":[110.0,-8.0]}}"""
        }
        val server = FakeServer(
            body = body("Desa", "Pantai", "Jalan", "Dusun"),
            amenityBody = body("Pantai", "Masjid", "Museum", "TPR"),
        )
        val places = (client(server).search("pantai") as PlaceSearchResult.Success).places
        assertEquals(listOf("Pantai", "Desa", "Masjid", "Museum", "Jalan"), places.map { it.name })
    }

    @Test
    fun sendsOwnUserAgent() = runBlocking {
        val server = FakeServer()
        client(server).search("bantul")
        assertTrue(server.requests.all { it.header("User-Agent") == GeoapifyClient.USER_AGENT })
    }

    @Test
    fun parsesFixtureWithLonLatOrder() = runBlocking {
        val result = client(FakeServer(body = fixture)).search("pantai depok")

        val places = (result as PlaceSearchResult.Success).places
        assertEquals(4, places.size)
        val first = places[0]
        assertEquals("Depok Beach", first.name)
        assertEquals("Parangtritis, Kretek, Bantul Regency, Special Region of Yogyakarta", first.label)
        assertEquals(-8.0133611, first.lat, 0.0)
        assertEquals(110.2893764, first.lon, 0.0)
        // city dan county sama-sama "Bantul", cukup ditulis sekali
        assertEquals("Bantul, Yogyakarta", places[3].label)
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
        assertEquals(0, server.requests.size)
    }

    @Test
    fun missingApiKeyDoesNotHitNetwork() = runBlocking {
        val server = FakeServer()
        val result = client(server, apiKey = "").search("bantul")
        assertEquals(PlaceSearchResult.NoApiKey, result)
        assertEquals(0, server.requests.size)
    }

    @Test
    fun offlineDoesNotHitNetwork() = runBlocking {
        val server = FakeServer()
        val result = client(server, online = false).search("bantul")
        assertEquals(PlaceSearchResult.Offline, result)
        assertEquals(0, server.requests.size)
    }

    @Test
    fun ioFailureBecomesNetworkError() = runBlocking {
        val result = client(FakeServer(failure = IOException("timeout"))).search("bantul")
        assertEquals(PlaceSearchResult.NetworkError, result)
    }

    @Test
    fun rejectedKeyRateLimitAndServerErrorBecomeHttpError() = runBlocking {
        for (code in listOf(401, 429, 500)) {
            assertEquals(PlaceSearchResult.HttpError(code), client(FakeServer(code = code)).search("bantul"))
        }
    }

    @Test
    fun malformedBodyBecomesBadResponse() = runBlocking {
        val result = client(FakeServer(body = "<html>bukan json</html>")).search("bantul")
        assertTrue(result is PlaceSearchResult.BadResponse)
    }
}
