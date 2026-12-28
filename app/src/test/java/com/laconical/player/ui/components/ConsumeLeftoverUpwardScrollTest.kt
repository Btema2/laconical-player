package com.laconical.player.ui.components

import android.app.Application
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
class ConsumeLeftoverUpwardScrollTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `content taller than the sheet can be scrolled`() {
        val scroll = ScrollState(0)
        composeTestRule.setContent {
            Box(Modifier.size(200.dp).nestedScroll(ConsumeLeftoverUpwardScroll)) {
                Column(Modifier.testTag("content").verticalScroll(scroll)) { Box(Modifier.height(600.dp)) }
            }
        }
        composeTestRule.onNodeWithTag("content").performTouchInput { swipeUp() }
        composeTestRule.runOnIdle { assertTrue("content did not scroll", scroll.value > 0) }
    }

    @Test
    fun `only leftover upward scroll is kept from the sheet`() {
        fun leftover(y: Float) =
            ConsumeLeftoverUpwardScroll.onPostScroll(Offset.Zero, Offset(0f, y), NestedScrollSource.UserInput)
        assertEquals(Offset(0f, -30f), leftover(-30f))
        assertEquals(Offset.Zero, leftover(30f))
    }
}
