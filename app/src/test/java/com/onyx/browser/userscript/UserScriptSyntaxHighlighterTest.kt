package com.onyx.browser.userscript

import com.onyx.browser.R
import com.onyx.browser.ui.settings.userscript.UserScriptSyntaxHighlighter
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class UserScriptSyntaxHighlighterTest {

    @Test
    fun `theme colors provide distinct palette for dark and light modes`() {
        val darkPalette = mapOf(
            R.color.syntax_metadata to 0xFF78ABFF.toInt(),
            R.color.syntax_comment to 0xFF38C971.toInt(),
            R.color.syntax_string to 0xFFFF8258.toInt(),
            R.color.syntax_number to 0xFF54EA8B.toInt(),
            R.color.syntax_keyword to 0xFFBCC6F3.toInt(),
            R.color.syntax_constant to 0xFFBBC1FF.toInt(),
            R.color.syntax_gm_api to 0xFFF2B1DB.toInt()
        )
        val lightPalette = mapOf(
            R.color.syntax_metadata to 0xFF0154CC.toInt(),
            R.color.syntax_comment to 0xFF1C713D.toInt(),
            R.color.syntax_string to 0xFFCD4400.toInt(),
            R.color.syntax_number to 0xFF38C971.toInt(),
            R.color.syntax_keyword to 0xFF434FCF.toInt(),
            R.color.syntax_constant to 0xFF78ABFF.toInt(),
            R.color.syntax_gm_api to 0xFF6C355B.toInt()
        )

        val dark = UserScriptSyntaxHighlighter.getThemeColors { darkPalette.getValue(it) }
        val light = UserScriptSyntaxHighlighter.getThemeColors { lightPalette.getValue(it) }

        assertNotNull(dark)
        assertNotNull(light)

        // Verify distinct syntax categories
        assertNotEquals(dark.keyword, dark.string)
        assertNotEquals(dark.comment, dark.metadata)
        assertNotEquals(dark.gmApi, dark.number)

        assertNotEquals(light.keyword, light.string)
        assertNotEquals(light.comment, light.metadata)
        assertNotEquals(light.gmApi, light.number)

        // Verify dark and light themes have different contrast colors
        assertNotEquals(dark.keyword, light.keyword)
        assertNotEquals(dark.string, light.string)
        assertNotEquals(dark.metadata, light.metadata)
    }
}
