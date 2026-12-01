package io.appfactory.loomtag

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.loomtag.data.local.LoomTagDatabase
import io.appfactory.loomtag.data.repository.SaveGarmentResult
import io.appfactory.loomtag.data.repository.WardrobeRepository
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareGlossaryCatalog
import io.appfactory.loomtag.domain.care.CareTag
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.care.FiberShare
import io.appfactory.loomtag.domain.care.LoadCompatibilityEngine
import io.appfactory.loomtag.domain.care.LoadConflictSeverity
import io.appfactory.loomtag.domain.care.LoadGarmentInput
import io.appfactory.loomtag.domain.stain.ComplexStainAdvisor
import io.appfactory.loomtag.domain.stain.ComplexStainQuery
import io.appfactory.loomtag.domain.stain.FabricType
import io.appfactory.loomtag.domain.stain.StainType
import io.appfactory.loomtag.domain.stain.TrimFlag
import io.appfactory.loomtag.domain.wardrobe.GarmentCard
import io.appfactory.loomtag.domain.wardrobe.WardrobeExportFormatter
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import io.appfactory.loomtag.platform.AppTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

class CareGlossaryCatalogTest {
    @Test
    fun searchSymbols_matchesWoolTempAndDryCleanCode() {
        val thirtyMatches = CareGlossaryCatalog.searchSymbols("30", category = null)
        assertTrue(thirtyMatches.any { it.id == "wash_30" })
        assertTrue(thirtyMatches.all { it.maxTempC == 30 || it.description.contains("30") })

        val pMatches = CareGlossaryCatalog.searchSymbols("P", category = CareCategory.DRY_CLEAN)
        assertTrue(pMatches.any { it.id == "dryclean_p" })

        val woolFabrics = CareGlossaryCatalog.searchFabrics("wool")
        assertTrue(woolFabrics.any { it.fiber == Fiber.WOOL })
    }

    @Test
    fun searchSymbols_filtersByIronCategory() {
        val ironSymbols = CareGlossaryCatalog.searchSymbols(query = "", category = CareCategory.IRON)
        assertTrue(ironSymbols.isNotEmpty())
        assertTrue(ironSymbols.all { it.category == CareCategory.IRON })
        assertTrue(ironSymbols.any { it.id == "iron_medium" })
    }
}

class LoadCompatibilityEngineTest {
    @Test
    fun analyze_mixedWoolAndHotCotton_flagsConflictsAndSplitsSubLoads() {
        val woolSweater =
            LoadGarmentInput(
                id = 1L,
                name = "Wool Sweater",
                tag =
                CareTag(
                    symbols =
                    mapOf(
                        CareCategory.WASH to "wash_30_delicate",
                        CareCategory.TUMBLE_DRY to "tumble_no",
                        CareCategory.BLEACH to "bleach_no",
                    ),
                    fibers = listOf(FiberShare(Fiber.WOOL, 100)),
                ),
            )
        val cottonTowel =
            LoadGarmentInput(
                id = 2L,
                name = "Cotton Towel",
                tag =
                CareTag(
                    symbols =
                    mapOf(
                        CareCategory.WASH to "wash_60",
                        CareCategory.TUMBLE_DRY to "tumble_high",
                        CareCategory.BLEACH to "bleach_any",
                    ),
                    fibers = listOf(FiberShare(Fiber.COTTON, 100)),
                ),
            )

        val report = LoadCompatibilityEngine.analyze(listOf(woolSweater, cottonTowel))

        assertFalse(report.isCompatible)
        assertEquals(30, report.safeMaxTempC)
        assertFalse(report.allowTumbleDry)
        assertFalse(report.allowBleach)
        assertTrue(report.alerts.any { it.severity == LoadConflictSeverity.CONFLICT })
        assertTrue(report.recommendedSubLoads.size >= 2)
    }

    @Test
    fun analyze_compatibleColdLoad_returnsSafeReport() {
        val tee =
            LoadGarmentInput(
                id = 1L,
                name = "Soft Tee",
                tag =
                CareTag(
                    symbols =
                    mapOf(
                        CareCategory.WASH to "wash_30",
                        CareCategory.TUMBLE_DRY to "tumble_low",
                        CareCategory.BLEACH to "bleach_oxygen",
                    ),
                ),
            )
        val polo =
            LoadGarmentInput(
                id = 2L,
                name = "Cotton Polo",
                tag =
                CareTag(
                    symbols =
                    mapOf(
                        CareCategory.WASH to "wash_30_gentle",
                        CareCategory.TUMBLE_DRY to "tumble_low",
                        CareCategory.BLEACH to "bleach_oxygen",
                    ),
                ),
            )

        val report = LoadCompatibilityEngine.analyze(listOf(tee, polo))

        assertTrue(report.isCompatible)
        assertEquals(30, report.safeMaxTempC)
        assertTrue(report.allowTumbleDry)
        assertTrue(report.alerts.any { it.severity == LoadConflictSeverity.SAFE })
    }
}

class ComplexStainAdvisorTest {
    @Test
    fun advise_redWineAndGreaseOnVintageSilk_ordersOilFirstAndWarns() {
        val query =
            ComplexStainQuery(
                primaryStain = StainType.RED_WINE,
                secondaryStain = StainType.GREASE,
                primaryFabric = FabricType.SILK,
                secondaryFiber = null,
                trims = setOf(TrimFlag.VINTAGE),
                notes = "Heirloom cuff",
            )

        val advice = ComplexStainAdvisor.advise(query)

        assertTrue(advice.headline.startsWith("Grease & oil -> Red wine"))
        val greaseIndex = advice.orderedSteps.indexOfFirst { it.contains("Absorb oil") }
        val wineIndex = advice.orderedSteps.indexOfFirst { it.contains("Lift tannins") }
        assertTrue(greaseIndex >= 0 && wineIndex > greaseIndex)
        assertTrue(
            advice.riskWarnings.any {
                it.contains("enzyme", ignoreCase = true) &&
                    it.contains("bleach", ignoreCase = true) &&
                    it.contains("silk", ignoreCase = true)
            },
        )
        assertTrue(advice.riskWarnings.any { it.contains("Vintage", ignoreCase = true) })
    }

    @Test
    fun buildByokPrompt_includesStainsFabricTrimsAndNotes() {
        val query =
            ComplexStainQuery(
                primaryStain = StainType.RED_WINE,
                secondaryStain = StainType.GREASE,
                primaryFabric = FabricType.SILK,
                secondaryFiber = Fiber.ACETATE,
                trims = setOf(TrimFlag.VINTAGE),
                notes = "Lace collar",
            )

        val prompt = ComplexStainAdvisor.buildByokPrompt(query)

        assertTrue(prompt.isNotBlank())
        assertTrue(prompt.contains("Red wine"))
        assertTrue(prompt.contains("Grease & oil"))
        assertTrue(prompt.contains("Silk"))
        assertTrue(prompt.contains("Vintage / fragile"))
        assertTrue(prompt.contains("Lace collar"))
    }
}

@RunWith(RobolectricTestRunner::class)
class WardrobeExportAndRepositoryTest {
    private lateinit var database: LoomTagDatabase
    private lateinit var repository: WardrobeRepository

    @Before
    fun setupDb() {
        database =
            Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext(),
                LoomTagDatabase::class.java,
            ).allowMainThreadQueries().build()
        repository = WardrobeRepository(database.garmentDao())
    }

    @After
    fun tearDownDb() {
        database.close()
    }

    @Test
    fun exportFormatter_roundTripsJsonHandlesMalformedAndFormatsMarkdown() {
        val cards =
            listOf(
                sampleCard(id = 1L, name = "Merino Cardigan", fiber = Fiber.WOOL, percent = 100, pinned = true),
                sampleCard(id = 2L, name = "Linen Trouser", fiber = Fiber.LINEN, percent = 100, pinned = false),
            )

        val json = WardrobeExportFormatter.toJson(cards)
        val decoded = WardrobeExportFormatter.fromJson(json)
        assertEquals(cards, decoded)
        assertEquals(emptyList<GarmentCard>(), WardrobeExportFormatter.fromJson("{bad"))

        val markdown = WardrobeExportFormatter.toMarkdown(cards)
        assertTrue(markdown.contains("Merino Cardigan"))
        assertTrue(markdown.contains("100% Wool"))
        assertTrue(markdown.contains("Linen Trouser"))
        assertTrue(markdown.contains("100% Linen"))
    }

    @Test
    fun wardrobeRepository_enforcesFreeLimitAllowsProAndTogglesPinned() = runTest {
        var firstSavedId = 0L
        repeat(WardrobeRepository.FREE_LIMIT) { idx ->
            val result = repository.save(sampleCard(id = 0L, name = "Garment $idx"), AppTier.FREE)
            assertTrue(result is SaveGarmentResult.Saved)
            if (idx == 0) {
                firstSavedId = (result as SaveGarmentResult.Saved).id
            }
        }

        val blocked = repository.save(sampleCard(id = 0L, name = "Garment 16"), AppTier.FREE)
        assertEquals(SaveGarmentResult.FreeLimitReached, blocked)

        val proAllowed = repository.save(sampleCard(id = 0L, name = "Garment 16 Pro"), AppTier.PRO)
        assertTrue(proAllowed is SaveGarmentResult.Saved)

        repository.togglePinned(firstSavedId, pinned = true)
        val stored = repository.garments.first()
        val pinnedCard = stored.first { it.id == firstSavedId }
        assertTrue(pinnedCard.isPinnedDelicate)
    }

    private fun sampleCard(
        id: Long,
        name: String,
        fiber: Fiber = Fiber.COTTON,
        percent: Int = 100,
        pinned: Boolean = false,
    ): GarmentCard = GarmentCard(
        id = id,
        name = name,
        brandOrNote = "Archive note",
        categoryLabel = "Top",
        cycleTag = WashCycleTag.DELICATES,
        tag =
        CareTag(
            symbols = mapOf(CareCategory.WASH to "wash_30_gentle", CareCategory.BLEACH to "bleach_no"),
            fibers = listOf(FiberShare(fiber, percent)),
            warnings = listOf("Dry flat"),
        ),
        isPinnedDelicate = pinned,
        seasonalCheckedIds = setOf("clean_before_store"),
        updatedAtEpochMs = 1_700_000_000_000L,
    )
}
