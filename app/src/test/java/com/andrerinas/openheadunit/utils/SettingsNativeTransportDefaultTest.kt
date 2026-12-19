package com.andrerinas.openheadunit.utils

import android.app.Application
import android.content.Context
import com.andrerinas.openheadunit.connection.wifi.modes.nativeaa.LocalHotspotPolicy
import com.andrerinas.openheadunit.connection.wifi.modes.nativeaa.NativeStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [28])
class SettingsNativeTransportDefaultTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val raw get() = context.getSharedPreferences(Settings.PREFS_NAME, Context.MODE_PRIVATE)

    @Before
    fun clear() {
        raw.edit().clear().commit()
        ShadowBuild.setBoard("unknown")
        ShadowBuild.setModel("unknown")
    }

    @Test
    fun `a board that WiFi Direct restarts starts on the hotspot, and nothing is written`() {
        ShadowBuild.setBoard("tb8163p3_bsp")
        assertEquals(NativeStrategy.HOTSPOT, Settings(context).nativeApStrategy)
        assertFalse(raw.contains("native-ap-transport"))
    }

    @Test
    fun `the MT8163 reference board starts on the hotspot with any revision suffix`() {
        for (board in listOf("tb8163p3_bsp", "tb8163p1_bsp", "TB8163P3_BSP")) {
            ShadowBuild.setBoard(board)
            assertEquals(board, NativeStrategy.HOTSPOT, Settings(context).nativeApStrategy)
        }
    }

    @Test
    fun `the ATOTO A5L model starts on the hotspot when the board is not the reference name`() {
        for (model in listOf("A5LG2A7T", "ATOTO A5L")) {
            ShadowBuild.setBoard("atoto_a5l")
            ShadowBuild.setModel(model)
            assertEquals(model, NativeStrategy.HOTSPOT, Settings(context).nativeApStrategy)
            assertFalse(raw.contains("native-ap-transport"))
        }
    }

    @Test
    fun `the user's own choice of WiFi Direct wins on that board`() {
        ShadowBuild.setBoard("tb8163p3_bsp")
        Settings(context).nativeApStrategy = NativeStrategy.WIFI_DIRECT
        assertEquals(NativeStrategy.WIFI_DIRECT, Settings(context).nativeApStrategy)
    }

    @Test
    fun `a stale WiFi Direct value from an older install is ignored on that board`() {
        ShadowBuild.setBoard("tb8163p3_bsp")
        raw.edit().putInt("native-ap-transport", NativeStrategy.WIFI_DIRECT.id).commit()
        assertEquals(NativeStrategy.HOTSPOT, Settings(context).nativeApStrategy)
    }

    @Test
    fun `the restart watchdog can move a stale choice back to the hotspot`() {
        ShadowBuild.setBoard("tb8163p3_bsp")
        raw.edit()
            .putInt("native-ap-transport", NativeStrategy.WIFI_DIRECT.id)
            .putBoolean("native-ap-transport-user-set", true)
            .commit()
        assertEquals(NativeStrategy.WIFI_DIRECT, Settings(context).nativeApStrategy)
        assertEquals(true, Settings(context).forceNativeHotspotForBoard())
        assertEquals(NativeStrategy.HOTSPOT, Settings(context).nativeApStrategy)
        assertFalse(raw.getBoolean("native-ap-transport-user-set", true))
    }

    @Test
    fun `every other board keeps WiFi Direct, the same SoC included`() {
        for (board in listOf("Essgoop3_bsp", "unknown", "")) {
            ShadowBuild.setBoard(board)
            assertEquals(board, NativeStrategy.WIFI_DIRECT, Settings(context).nativeApStrategy)
        }
    }

    @Test
    fun `below Android 8 the hotspot needs typing, so the default does not move`() {
        assertEquals(NativeStrategy.WIFI_DIRECT, LocalHotspotPolicy.defaultTransport("tb8163p3_bsp", 25))
        assertEquals(NativeStrategy.HOTSPOT, LocalHotspotPolicy.defaultTransport("tb8163p3_bsp", 26))
    }
}
