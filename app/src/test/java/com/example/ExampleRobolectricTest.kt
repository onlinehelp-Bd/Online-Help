package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SmsSyncPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SMS Sync", appName)
  }

  @Test
  fun `verify preferences manage configurations correctly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = SmsSyncPrefs(context)

    assertEquals(SmsSyncPrefs.DEFAULT_BOT_TOKEN, prefs.botToken)
    assertEquals(SmsSyncPrefs.DEFAULT_CHAT_ID, prefs.chatId)
    assertTrue(prefs.isEnabled)

    prefs.botToken = "customToken123"
    prefs.chatId = "987654321"
    prefs.isEnabled = false

    assertEquals("customToken123", prefs.botToken)
    assertEquals("987654321", prefs.chatId)
    assertEquals(false, prefs.isEnabled)
  }
}
