package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp")
class CompanySelectorUiTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `create new company and enter isolated workspace`() {
    composeRule.waitForIdle()

    // Open Create Company dialog from FAB
    composeRule.onNodeWithTag("add_company_fab").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("company_name_input").performTextInput("هلدینگ پارس")
    composeRule.onNodeWithTag("company_code_input").performTextInput("PRS-101")
    composeRule.onNodeWithTag("company_industry_input").performTextInput("صنعت و فناوری")
    composeRule.onNodeWithTag("save_company_button").performClick()

    composeRule.waitUntil(timeoutMillis = 8000) {
      composeRule.onAllNodes(hasTestTag("enter_company_PRS-101")).fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("company_card_PRS-101").assertIsDisplayed()

    // Enter isolated workspace
    composeRule.onNodeWithTag("enter_company_PRS-101").performScrollTo().performClick()
    composeRule.waitUntil(timeoutMillis = 8000) {
      composeRule.onAllNodes(hasText("پروفایل و هویت شرکت")).fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithText("پروفایل و هویت شرکت").assertIsDisplayed()
  }
}
