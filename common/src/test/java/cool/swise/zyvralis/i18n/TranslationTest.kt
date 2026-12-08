package cool.swise.zyvralis.i18n

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationTest {

    @After
    fun resetLanguage() {
        LanguageState.current = AppLanguage.Chinese
    }

    @Test
    fun chineseReturnsSourceText() {
        LanguageState.current = AppLanguage.Chinese
        assertEquals("未知应用", t("未知应用"))
        assertEquals("3 条", t("%d 条", 3))
    }

    @Test
    fun englishTranslatesPlainAndFormattedStrings() {
        LanguageState.current = AppLanguage.English
        assertEquals("Unknown app", t("未知应用"))
        assertEquals("3 connections", t("%d 条", 3))
        assertEquals("Line 2, column 4: bad", t("第 %d 行，第 %d 列：%s", 2, 4, "bad"))
    }

    @Test
    fun missingTranslationFallsBackToChinese() {
        LanguageState.current = AppLanguage.English
        assertEquals("未翻译的文本", t("未翻译的文本"))
    }

    @Test
    fun resolvesSystemLanguage() {
        assertEquals(AppLanguage.Chinese, resolveLanguage(AppLanguage.Chinese.tag))
        assertEquals(
            AppLanguage.ChineseTraditional,
            resolveLanguage(AppLanguage.ChineseTraditional.tag)
        )
        assertEquals(AppLanguage.English, resolveLanguage(AppLanguage.English.tag))
    }
}
