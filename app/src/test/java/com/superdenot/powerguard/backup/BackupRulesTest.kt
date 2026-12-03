package com.superdenot.powerguard.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [34])
class BackupRulesTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun legacyAndModernRulesExcludeTransientSetupMonitoringAndWidgetConfigFiles() {
        assertEquals(
            setOf(
                "sharedpref:spg_initial_setup.xml",
                "file:datastore/battery_monitoring_prefs.preferences_pb",\n                "file:datastore/spg_widget_configs.preferences_pb"
            ),
            readExclusions(R.xml.backup_rules, modern = false)
        )
        assertEquals(
            setOf(
                "cloud-backup:sharedpref:spg_initial_setup.xml",
                "cloud-backup:file:datastore/battery_monitoring_prefs.preferences_pb",\n                "cloud-backup:file:datastore/spg_widget_configs.preferences_pb",
                "device-transfer:sharedpref:spg_initial_setup.xml",
                "device-transfer:file:datastore/battery_monitoring_prefs.preferences_pb",\n                "device-transfer:file:datastore/spg_widget_configs.preferences_pb"
            ),
            readExclusions(R.xml.data_extraction_rules, modern = true)
        )
    }

    private fun readExclusions(resourceId: Int, modern: Boolean): Set<String> {
        val parser = context.resources.getXml(resourceId)
        val result = linkedSetOf<String>()
        var section: String? = null
        try {
            var event = parser.eventType
            while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (event == org.xmlpull.v1.XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "cloud-backup", "device-transfer" -> section = parser.name
                        "exclude" -> {
                            val domain = parser.getAttributeValue(null, "domain")
                            val path = parser.getAttributeValue(null, "path")
                            val prefix = if (modern) "$section:" else ""
                            result += "$prefix$domain:$path"
                        }
                    }
                }
                event = parser.next()
            }
        } finally {
            parser.close()
        }
        return result
    }
}
