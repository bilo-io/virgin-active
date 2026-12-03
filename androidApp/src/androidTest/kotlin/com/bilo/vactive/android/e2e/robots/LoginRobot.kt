package com.bilo.vactive.android.e2e.robots

import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.bilo.vactive.android.e2e.E2eRule
import com.bilo.vactive.android.e2e.TestUser
import com.bilo.vactive.auth.presentation.LoginTags

/** The login form (F1), found by the screen's own [LoginTags]. */
class LoginRobot(
    private val e2e: E2eRule,
) {
    private val rule get() = e2e.compose

    fun awaitScreen() = apply { rule.waitFor(hasTestTag(LoginTags.USERNAME)) }

    fun signIn(
        user: TestUser,
        password: String = TestUser.PASSWORD,
    ) = apply {
        awaitScreen()
        rule.onNodeWithTag(LoginTags.USERNAME).performTextReplacement(user.username)
        rule.onNodeWithTag(LoginTags.PASSWORD).performTextReplacement(password)
        rule.onNodeWithTag(LoginTags.SUBMIT).performClick()
    }

    fun assertError(message: String) =
        apply {
            rule.waitFor(
                hasTestTag(LoginTags.ERROR) and
                    (hasText(message, substring = true) or hasAnyDescendant(hasText(message, substring = true))),
            )
        }

    fun assertNotShown() = apply { rule.waitForAbsent(hasTestTag(LoginTags.USERNAME)) }

    companion object {
        const val INVALID_CREDENTIALS = "Incorrect email or password."
    }
}
