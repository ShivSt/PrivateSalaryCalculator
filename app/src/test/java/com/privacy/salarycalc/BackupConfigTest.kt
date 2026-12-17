package com.privacy.salarycalc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the "nothing leaves the device" claim in the manifest and backup rules.
 * Gradle runs unit tests with the module directory (app/) as the working directory,
 * so the fallback to "app/..." covers runs from the repository root.
 */
class BackupConfigTest {

    private fun appFile(path: String): File {
        val fromModule = File(path)
        return if (fromModule.exists()) fromModule else File("app/$path")
    }

    @Test
    fun manifest_disablesBackup_andDropsLegacyBackupRules() {
        val manifest = appFile("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        assertFalse(manifest.contains("android:fullBackupContent"))
        assertTrue(manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))
        // allowBackup=false fully disables backup on Android 11 and lower, so the legacy
        // full-backup-content file is unused and must not linger with incomplete rules.
        assertFalse(appFile("src/main/res/xml/backup_rules.xml").exists())
    }

    @Test
    fun dataExtractionRules_excludeEveryDomainFromCloudBackupAndDeviceTransfer() {
        val rules = appFile("src/main/res/xml/data_extraction_rules.xml").readText()
        val domains = listOf(
            "root", "file", "database", "sharedpref", "external",
            "device_root", "device_file", "device_database", "device_sharedpref"
        )
        for (section in listOf("cloud-backup", "device-transfer")) {
            val start = rules.indexOf("<$section>")
            val end = rules.indexOf("</$section>")
            assertTrue("missing <$section> section", start >= 0 && end > start)
            val block = rules.substring(start, end)
            for (domain in domains) {
                assertTrue(
                    "$section must exclude domain \"$domain\"",
                    block.contains("<exclude domain=\"$domain\" path=\".\" />")
                )
            }
        }
    }
}
