package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.model.MixerSkin
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class UiInteractionRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land")
    fun landscapeTouchInput_canSwitchAll15Skins_andInteract() {
        composeRule.mainClock.advanceTimeBy(1200L)
        composeRule.waitForIdle()

        // Real pointer touch on TopBar Contact button
        composeRule.onNodeWithTag("contact_links_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contact_dialog_close").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()

        // Real pointer touch on Screen Menu -> switch through all 15 skins
        for (skin in MixerSkin.entries) {
            composeRule.onNodeWithTag("screen_menu_button").assertIsDisplayed().performTouchInput { click() }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("skin_option_${skin.testTagSuffix}")
                .performScrollTo()
                .assertIsDisplayed()
                .performTouchInput { click() }
            composeRule.waitForIdle()
        }

        // Now on Player 15 (last skin): real touch on Music button, close button, no floating zoom pill
        composeRule.onNodeWithTag("skin_flagship_tour_rack_15").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_zoom_in").assertDoesNotExist()
        composeRule.onNodeWithTag("rack10_music_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_music_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_music_sheet_close").performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("screen_menu_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_option_classic_vinyl")
            .performScrollTo()
            .assertIsDisplayed()
            .performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_flagship_tour_rack_15").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp-port")
    fun compactPortraitTouchInput_players10To15_controlsAndScreenSwitchWork() {
        composeRule.mainClock.advanceTimeBy(1200L)
        composeRule.waitForIdle()

        // Player 10
        composeRule.onNodeWithTag("screen_menu_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_option_pro_power_amp_rack")
            .performScrollTo()
            .assertIsDisplayed()
            .performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("skin_pro_power_amp_rack").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_zoom_in").assertDoesNotExist()
        composeRule.onNodeWithTag("rack_left_sequencer_power").performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("rack_unit_seq_a").assertIsDisplayed().performTouchInput { doubleClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_solo_unit_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_solo_card").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_solo_unit_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_solo_next").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_solo_close").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_solo_unit_overlay").assertDoesNotExist()

        composeRule.onNodeWithTag("rack_unit_graphic_eq_a").assertIsDisplayed().performTouchInput { doubleClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_solo_unit_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_solo_close").performTouchInput { click() }
        composeRule.waitForIdle()

        // Player 11
        composeRule.onNodeWithTag("screen_menu_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_option_tour_amp_rack_11")
            .performScrollTo()
            .assertIsDisplayed()
            .performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("skin_tour_amp_rack_11").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_zoom_in").assertDoesNotExist()
        composeRule.onNodeWithTag("rack11_left_seq11_power").performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("rack11_unit_ms_music_a").assertIsDisplayed().performTouchInput { doubleClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack11_solo_unit_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("rack11_solo_card").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack11_solo_unit_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("rack11_solo_next").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack11_solo_close").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack11_solo_unit_overlay").assertDoesNotExist()

        // Player 12
        composeRule.onNodeWithTag("screen_menu_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_option_pro_distributor_rack_12")
            .performScrollTo()
            .assertIsDisplayed()
            .performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("skin_pro_distributor_rack_12").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_zoom_in").assertDoesNotExist()
        composeRule.onNodeWithTag("rack12_lcd_ca20_r").performScrollTo().assertIsDisplayed().performTouchInput { doubleClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack12_solo_unit_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("rack12_solo_close").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack12_solo_unit_overlay").assertDoesNotExist()

        // Player 13
        composeRule.onNodeWithTag("screen_menu_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_option_na_comson_stack_13")
            .performScrollTo()
            .assertIsDisplayed()
            .performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("skin_na_comson_stack_13").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_zoom_in").assertDoesNotExist()
        composeRule.onNodeWithTag("rack13_comson_silver").performScrollTo().assertIsDisplayed().performTouchInput { doubleClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack13_solo_unit_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("rack13_solo_close").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack13_solo_unit_overlay").assertDoesNotExist()

        // Player 14
        composeRule.onNodeWithTag("screen_menu_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_option_digital_lcd_pro_rack_14")
            .performScrollTo()
            .assertIsDisplayed()
            .performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("skin_digital_lcd_rack_14").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_zoom_in").assertDoesNotExist()
        composeRule.onNodeWithTag("rack14_ca20_l").performScrollTo().assertIsDisplayed().performTouchInput { doubleClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack14_solo_unit_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("rack14_solo_close").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack14_solo_unit_overlay").assertDoesNotExist()

        // Player 15
        composeRule.onNodeWithTag("screen_menu_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_option_flagship_touring_rack_15")
            .performScrollTo()
            .assertIsDisplayed()
            .performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("skin_flagship_tour_rack_15").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_zoom_in").assertDoesNotExist()
        composeRule.onNodeWithTag("rack15_comson_silver").performScrollTo().assertIsDisplayed().performTouchInput { doubleClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack15_solo_unit_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("rack15_solo_close").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack15_solo_unit_overlay").assertDoesNotExist()

        // Test Music sheet inside card tap does NOT dismiss sheet, and interactive controls work
        composeRule.onNodeWithTag("rack10_music_button").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_music_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_music_sheet_card").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_music_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("rack10_key_lock").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_music_sheet_close").performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rack10_music_sheet").assertDoesNotExist()

        // Switch back to Skin 1 via real touch
        composeRule.onNodeWithTag("screen_menu_button").assertIsDisplayed().performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_option_classic_vinyl")
            .performScrollTo()
            .assertIsDisplayed()
            .performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_flagship_tour_rack_15").assertDoesNotExist()
    }
}
