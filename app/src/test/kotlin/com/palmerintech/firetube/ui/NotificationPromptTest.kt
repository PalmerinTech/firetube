package com.palmerintech.firetube.ui

import android.Manifest
import android.app.Activity
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class NotificationPromptTest {

    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()

    @Before
    fun notAllowedAndNeverRefused() {
        shadowOf(activity.application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        setRefused(false)
    }

    private fun setRefused(refused: Boolean) =
        shadowOf(activity.packageManager).setShouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS, refused)

    @Test
    fun asksOnAFreshStart() {
        assertTrue(activity.shouldAskForNotifications(recreated = false))
    }

    @Test
    fun doesNotAskAgainAfterRotation() {
        assertFalse(activity.shouldAskForNotifications(recreated = true))
    }

    @Test
    fun doesNotAskAgainAfterANo() {
        setRefused(true)
        assertFalse(activity.shouldAskForNotifications(recreated = false))
    }

    @Test
    fun doesNotAskOnceAllowed() {
        shadowOf(activity.application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(activity.shouldAskForNotifications(recreated = false))
    }
}
