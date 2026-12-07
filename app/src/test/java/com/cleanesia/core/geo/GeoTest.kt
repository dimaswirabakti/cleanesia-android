package com.cleanesia.core.geo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

// fixture yang sama dengan versi Flutter, jadi kalau test ini lulus berarti id kotaknya identik
private val fixture: JsonObject by lazy {
    val text = GeoTest::class.java.classLoader!!.getResource("geo-fixtures.json")!!.readText()
    Json.parseToJsonElement(text).jsonObject
}

class GeoTest {
    @Test
    fun cellSizeMatchesFixture() {
        assertEquals(fixture["cellSizeDeg"]!!.jsonPrimitive.double, CELL_SIZE_DEG, 0.0)
    }

    @Test
    fun cellIsReplacedOnlyByNewerReport() {
        assertTrue(shouldReplaceCell(currentLatestAt = null, incomingCreatedAt = 1_000))
        assertTrue(shouldReplaceCell(currentLatestAt = 1_000, incomingCreatedAt = 2_000))
        assertFalse(shouldReplaceCell(currentLatestAt = 2_000, incomingCreatedAt = 1_000))
        assertFalse(shouldReplaceCell(currentLatestAt = 1_000, incomingCreatedAt = 1_000))
    }
}

// satu test per kasus computeCellId di fixture biar kasus yang gagal kelihatan namanya
@RunWith(Parameterized::class)
class ComputeCellIdFixtureTest(
    @Suppress("unused") private val label: String,
    private val lat: Double,
    private val lng: Double,
    private val expected: String,
) {
    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = fixture["computeCellId"]!!.jsonArray.map {
            val case = it.jsonObject
            arrayOf(
                "(${case["lat"]}, ${case["lng"]}) -> ${case["cellId"]!!.jsonPrimitive.content}",
                case["lat"]!!.jsonPrimitive.double,
                case["lng"]!!.jsonPrimitive.double,
                case["cellId"]!!.jsonPrimitive.content,
            )
        }
    }

    @Test
    fun matchesFixture() {
        assertEquals(expected, computeCellId(lat, lng))
    }
}

// dibandingkan persis tanpa toleransi karena batas kotak harus sama sampai digit terakhir
@RunWith(Parameterized::class)
class CellBoundsFixtureTest(private val cellId: String, private val expected: CellBounds) {
    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = fixture["cellBounds"]!!.jsonArray.map {
            val case = it.jsonObject
            arrayOf(
                case["cellId"]!!.jsonPrimitive.content,
                CellBounds(
                    latLo = case["latLo"]!!.jsonPrimitive.double,
                    latHi = case["latHi"]!!.jsonPrimitive.double,
                    lngLo = case["lngLo"]!!.jsonPrimitive.double,
                    lngHi = case["lngHi"]!!.jsonPrimitive.double,
                ),
            )
        }
    }

    @Test
    fun matchesFixture() {
        val actual = cellBounds(cellId)
        assertEquals("latLo", expected.latLo, actual.latLo, 0.0)
        assertEquals("latHi", expected.latHi, actual.latHi, 0.0)
        assertEquals("lngLo", expected.lngLo, actual.lngLo, 0.0)
        assertEquals("lngHi", expected.lngHi, actual.lngHi, 0.0)
    }
}
