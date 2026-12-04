package com.bilo.vactive.core

import androidx.compose.ui.test.junit4.createComposeRule
import com.bilo.vactive.core.ui.format.DateNames
import com.bilo.vactive.core.ui.format.rememberDateNames
import com.bilo.vactive.testing.DateFixtures
import com.bilo.vactive.testing.KoinIsolationRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/** The names in `strings.xml` are the ones the unit tests assume, so formatting tests and screens can't drift apart. */
@RunWith(RobolectricTestRunner::class)
class DateNamesResourceTest {
    @get:Rule(order = 0)
    val koin = KoinIsolationRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @Test
    fun stringResourcesMatchTheEnglishFixture() {
        var names: DateNames? = null
        composeRule.setContent { names = rememberDateNames() }
        composeRule.waitForIdle()
        assertEquals(DateFixtures.english, names)
    }
}
