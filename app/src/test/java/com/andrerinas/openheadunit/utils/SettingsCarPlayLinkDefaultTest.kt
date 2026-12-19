package com.andrerinas.openheadunit.utils

import android.app.Application
import android.content.Context
import com.andrerinas.openheadunit.connection.carplaynative.wireless.CarPlayWirelessLink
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
class SettingsCarPlayLinkDefaultTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val raw get() = context.getSharedPreferences(Settings.PREFS_NAME, Context.MODE_PRIVATE)

    @Before
    fun clear() {
        raw.edit().clear().commit()
        ShadowBuild.setBoard("unknown")
        ShadowBuild.setModel("unknown")
    }

    @Test
    fun `the MT8163 board starts CarPlay on the unit hotspot, and nothing is written`() {
        ShadowBuild.setBoard("tb8163p3_bsp")
        assertEquals(CarPlayWirelessLink.NAMED_NETWORK, Settings(context).carPlayWirelessLink)
        assertFalse(raw.contains("carplay-wireless-link"))
    }

    @Test
    fun `a stale WiFi Direct value is ignored until the user chooses it again`() {
        ShadowBuild.setBoard("tb8163p3_bsp")
        raw.edit().putInt("carplay-wireless-link", CarPlayWirelessLink.WIFI_DIRECT.id).commit()
        assertEquals(CarPlayWirelessLink.NAMED_NETWORK, Settings(context).carPlayWirelessLink)
    }

    @Test
    fun `the user's own choice of WiFi Direct wins on that board`() {
        ShadowBuild.setBoard("tb8163p3_bsp")
        Settings(context).carPlayWirelessLink = CarPlayWirelessLink.WIFI_DIRECT
        assertEquals(CarPlayWirelessLink.WIFI_DIRECT, Settings(context).carPlayWirelessLink)
    }

    @Test
    fun `the restart watchdog can move a stale choice back to the unit hotspot`() {
        ShadowBuild.setBoard("tb8163p3_bsp")
        raw.edit()
            .putInt("carplay-wireless-link", CarPlayWirelessLink.WIFI_DIRECT.id)
            .putBoolean("carplay-wireless-link-user-set", true)
            .commit()
        assertEquals(CarPlayWirelessLink.WIFI_DIRECT, Settings(context).carPlayWirelessLink)
        assertEquals(true, Settings(context).forceCarPlayNamedNetworkForBoard())
        assertEquals(CarPlayWirelessLink.NAMED_NETWORK, Settings(context).carPlayWirelessLink)
        assertFalse(raw.getBoolean("carplay-wireless-link-user-set", true))
    }

    @Test
    fun `every other board keeps WiFi Direct`() {
        for (board in listOf("Essgoop3_bsp", "unknown", "")) {
            ShadowBuild.setBoard(board)
            assertEquals(board, CarPlayWirelessLink.WIFI_DIRECT, Settings(context).carPlayWirelessLink)
        }
    }
}
