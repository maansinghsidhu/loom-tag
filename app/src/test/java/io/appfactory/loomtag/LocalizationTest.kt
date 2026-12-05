package io.appfactory.loomtag

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareTag
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.care.FiberShare
import io.appfactory.loomtag.domain.care.LoadCompatibilityEngine
import io.appfactory.loomtag.domain.care.LoadGarmentInput
import io.appfactory.loomtag.domain.stain.ComplexStainAdvisor
import io.appfactory.loomtag.domain.stain.ComplexStainQuery
import io.appfactory.loomtag.domain.stain.FabricType
import io.appfactory.loomtag.domain.stain.StainTriageEngine
import io.appfactory.loomtag.domain.stain.StainType
import io.appfactory.loomtag.domain.stain.TrimFlag
import io.appfactory.loomtag.platform.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enSettings = enContext.getString(R.string.nav_settings)
        val arSettings = arContext.getString(R.string.nav_settings)
        assertTrue(arSettings.isNotBlank())
        assertNotEquals(enSettings, arSettings)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enSettings = AppLocaleManager.createLocalizedContext(appContext, "en").getString(R.string.nav_settings)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val settingsTitle = localized.getString(R.string.nav_settings)
            val langTitle = localized.getString(R.string.settings_language_title)
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank nav_settings for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertNotEquals("Untranslated nav_settings for ${locale.languageTag}", enSettings, settingsTitle)
        }
    }

    @Test
    fun allThirteenLocalesResolveStainComplexAndLoadCompatibilityWithoutEnglishLeftovers() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val stainProtocol = StainTriageEngine.triage(StainType.RED_WINE, FabricType.SILK)
        val complexAdvice =
            ComplexStainAdvisor.advise(
                ComplexStainQuery(
                    primaryStain = StainType.RED_WINE,
                    secondaryStain = StainType.GREASE,
                    primaryFabric = FabricType.WOOL,
                    secondaryFiber = Fiber.ACETATE,
                    trims = setOf(TrimFlag.VINTAGE),
                ),
            )
        val loadReport =
            LoadCompatibilityEngine.analyze(
                listOf(
                    LoadGarmentInput(
                        id = 1L,
                        name = "Wool Knit",
                        tag =
                        CareTag(
                            symbols = mapOf(CareCategory.WASH to "wash_30_delicate"),
                            fibers = listOf(FiberShare(Fiber.WOOL, 100)),
                        ),
                    ),
                    LoadGarmentInput(
                        id = 2L,
                        name = "Cotton Sheet",
                        tag = CareTag(symbols = mapOf(CareCategory.WASH to "wash_60")),
                    ),
                ),
            )

        val enProtocolTitle = stainProtocol.titleText!!.resolve(enContext)
        val enComplexHeadline = complexAdvice.headlineText!!.resolve(enContext)
        val enLoadSummary = loadReport.summaryText!!.resolve(enContext)

        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val ctx = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val locTitle = stainProtocol.titleText!!.resolve(ctx)
            val locChem = stainProtocol.chemistryNoteText!!.resolve(ctx)
            val locHeadline = complexAdvice.headlineText!!.resolve(ctx)
            val locSummary = loadReport.summaryText!!.resolve(ctx)

            assertTrue("Blank protocol title for ${locale.languageTag}", locTitle.isNotBlank())
            assertTrue("Blank chemistry note for ${locale.languageTag}", locChem.isNotBlank())
            assertTrue("Blank complex headline for ${locale.languageTag}", locHeadline.isNotBlank())
            assertTrue("Blank load summary for ${locale.languageTag}", locSummary.isNotBlank())
            assertNotEquals("Untranslated protocol title for ${locale.languageTag}", enProtocolTitle, locTitle)
            assertNotEquals("Untranslated complex headline for ${locale.languageTag}", enComplexHeadline, locHeadline)
            assertNotEquals("Untranslated load summary for ${locale.languageTag}", enLoadSummary, locSummary)
            stainProtocol.steps.forEach { step ->
                assertTrue(step.titleText!!.resolve(ctx).isNotBlank())
                assertTrue(step.detailText!!.resolve(ctx).isNotBlank())
            }
            loadReport.alerts.forEach { alert ->
                assertTrue(alert.titleText!!.resolve(ctx).isNotBlank())
                assertTrue(alert.detailText!!.resolve(ctx).isNotBlank())
            }
        }
    }
}
