package com.focusblock.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Walks the real UI on a device and records every method/class the app touches.
 * The result is baseline-prof.txt, which ART compiles ahead of time at install,
 * so startup and screen switches skip JIT warm-up.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(packageName = TARGET_PACKAGE) {
            pressHome()
            startActivityAndWait()

            device.wait(Until.hasObject(By.text("Blocked applications")), 10_000)

            // Block tab: category toggles + list rows
            device.findObject(By.text("Block"))?.click()
            device.wait(Until.hasObject(By.text("Blocking")), 5_000)
            device.waitForIdle()

            // Statistics tab: usage chart and most-blocked list
            device.findObject(By.text("Statistics"))?.click()
            device.wait(Until.hasObject(By.text("Screen Time")), 5_000)
            device.waitForIdle()

            // Settings tab: all rows + dialogs
            device.findObject(By.text("Settings"))?.click()
            device.wait(Until.hasObject(By.text("DNS filtering")), 5_000)
            device.waitForIdle()

            // Appearance dialog round-trip
            device.findObject(By.text("Appearance"))?.click()
            device.wait(Until.hasObject(By.text("Appearance")), 3_000)
            device.pressBack()

            // Back home, then into the app blocklist and out again
            device.findObject(By.text("Home"))?.click()
            device.wait(Until.hasObject(By.text("Blocked applications")), 5_000)
            device.findObject(By.text("Blocked applications"))?.click()
            device.wait(Until.hasObject(By.text("Search apps")), 5_000)
            device.waitForIdle()
            device.pressBack()

            // Add-block dialog
            device.findObject(By.text("Block"))?.click()
            device.wait(Until.hasObject(By.text("Add Block")), 5_000)
            device.findObject(By.text("Add Block"))?.click()
            device.wait(Until.hasObject(By.text("Add a block")), 5_000)
            device.pressBack()
        }
    }

    private companion object {
        const val TARGET_PACKAGE = "com.focusblock"
    }
}
