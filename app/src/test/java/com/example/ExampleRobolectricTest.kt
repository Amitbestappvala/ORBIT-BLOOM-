package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name and bundled Orbit Bloom game asset exist`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Orbit Bloom", appName)

    val html = context.assets.open("index.html").bufferedReader().use { it.readText() }
    assertTrue("HTML should contain ORBIT BLOOM title", html.contains("ORBIT BLOOM"))
    assertTrue("HTML should include YouTube Playables SDK", html.contains("https://www.youtube.com/game_api/v1"))
  }
}
