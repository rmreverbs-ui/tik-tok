package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ColomboWorldData
import com.example.game3d.ColomboWorldMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context matches Mathra Tuk Tuk`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Mathra Tuk Tuk", appName)
    }

    @Test
    fun `colombo world map builds roads intersections speed bumps and landmarks`() {
        ColomboWorldMap.buildWorldData()
        assertEquals(6, ColomboWorldMap.roadCoords.size)
        assertEquals(36, ColomboWorldMap.intersections.size)
        assertEquals(25, ColomboWorldMap.chunks.size)
        assertTrue(ColomboWorldMap.colliders.isNotEmpty())
        assertTrue(ColomboWorldMap.busStops.isNotEmpty())
        assertTrue(ColomboWorldMap.speedBumps.isNotEmpty())
        assertTrue(ColomboWorldData.landmarks.size >= 8)
        assertTrue(ColomboWorldData.missionContracts.size >= 5)
    }
}
