package com.laconical.player.ui.components

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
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
class SwipeUpGestureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var dragged = 0f
    private var ends = 0

    private fun setContent() = composeTestRule.setContent {
        Box(
            Modifier
                .size(300.dp)
                .testTag("area")
                .swipeUpGesture(onDragDelta = { dragged += it }, onDragEnd = { ends++ })
        )
    }

    @Test
    fun `upward drag follows the finger`() {
        setContent()
        composeTestRule.onNodeWithTag("area").performTouchInput {
            swipe(start = Offset(100f, 280f), end = Offset(100f, 80f), durationMillis = 200)
        }
        // Everything past touch slop must reach the caller, not zeros from consumed changes.
        assertTrue("dragged only $dragged px of -200", dragged < -120f)
        assertEquals(1, ends)
    }

    @Test
    fun `downward drag is left to the parent`() {
        setContent()
        composeTestRule.onNodeWithTag("area").performTouchInput {
            swipe(start = Offset(100f, 80f), end = Offset(100f, 280f), durationMillis = 200)
        }
        assertEquals(0f, dragged)
        assertEquals(0, ends)
    }

    @Test
    fun `tap is ignored`() {
        setContent()
        composeTestRule.onNodeWithTag("area").performTouchInput { click() }
        assertEquals(0, ends)
    }
}
