package fr.babeuloula.tapshot.di

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppInfoModuleTest {
    @Test
    fun `reads the version name of the installed app`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expected = context.packageManager.getPackageInfo(context.packageName, 0).versionName

        assertEquals(expected, AppInfoModule.provideAppInfo(context).version)
    }
}
