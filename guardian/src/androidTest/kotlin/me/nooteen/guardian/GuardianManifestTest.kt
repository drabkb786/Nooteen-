package me.nooteen.guardian

import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GuardianManifestTest {
    @Suppress("DEPRECATION")
    @Test fun companionHasNoNetworkOrManagementPermissions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS or PackageManager.GET_RECEIVERS or PackageManager.GET_SERVICES)
        assertFalse(info.requestedPermissions.orEmpty().contains("android.permission.INTERNET"))
        assertFalse(info.requestedPermissions.orEmpty().contains("android.permission.QUERY_ALL_PACKAGES"))
        assertFalse(info.receivers.orEmpty().any { it.permission == "android.permission.BIND_DEVICE_ADMIN" })
        assertFalse(info.services.orEmpty().any { it.permission == "android.permission.BIND_ACCESSIBILITY_SERVICE" })
        assertEquals(28, info.applicationInfo!!.minSdkVersion)
        assertEquals(0, info.applicationInfo!!.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
