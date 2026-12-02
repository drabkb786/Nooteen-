package me.nooteen.app

import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrivacyManifestTest {
    @Test fun limitedPermissionsInPreview() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = info.requestedPermissions.orEmpty().toSet()
        val forbidden = setOf("android.permission.RECORD_AUDIO",
            "android.permission.CAMERA", "android.permission.READ_CONTACTS", "android.permission.SEND_SMS",
            "android.permission.SYSTEM_ALERT_WINDOW", "android.permission.QUERY_ALL_PACKAGES")
        assertTrue(permissions.intersect(forbidden).isEmpty())
        assertTrue("android.permission.INTERNET" in permissions)
        assertEquals(28, info.applicationInfo!!.minSdkVersion)
        assertEquals(36, info.applicationInfo!!.targetSdkVersion)
        assertFalse(android.security.NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted)
        @Suppress("DEPRECATION")
        val service=context.packageManager.getServiceInfo(android.content.ComponentName(context,me.nooteen.app.network.DnsShieldService::class.java),0)
        assertEquals("android.permission.BIND_VPN_SERVICE",service.permission)
        @Suppress("DEPRECATION")
        val visual=context.packageManager.getServiceInfo(android.content.ComponentName(context,me.nooteen.app.visual.VisualSessionService::class.java),0)
        assertFalse(visual.exported)
        assertTrue("android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION" in permissions)
        assertEquals(0, info.applicationInfo!!.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
