package com.cristianku.nav2pilot

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlayUpdateTest {
    @Test
    fun `offers only a newer version available from Play`() {
        val manager = FakeAppUpdateManager(ApplicationProvider.getApplicationContext<Context>())
        assertNull(manager.appUpdateInfo.result.newerVersionCode(1000041))

        manager.setUpdateAvailable(1000041)
        assertNull(manager.appUpdateInfo.result.newerVersionCode(1000041))

        manager.setUpdateAvailable(1000042)
        assertEquals(1000042, manager.appUpdateInfo.result.newerVersionCode(1000041))
    }
}
