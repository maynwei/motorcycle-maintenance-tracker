package com.motorcycletracker.ui.education

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EducationArticleCatalogTest {
    @Test
    fun allExistingArticlesHaveStructuredBilingualContentAndRelevantDestinations() {
        val expectedIds = setOf(
            EducationArticleIds.TIRE_RATINGS,
            EducationArticleIds.TIRE_DOT,
            EducationArticleIds.TIRE_COMPOUND,
            EducationArticleIds.ENGINE_OIL,
            EducationArticleIds.FINAL_DRIVE_OIL
        )

        assertEquals(expectedIds, educationArticles.map { it.id }.toSet())
        assertTrue(educationArticles.all { article ->
            article.summaryResource != 0 &&
                article.readingMinutes > 0 &&
                article.sections.size >= 3 &&
                article.sections.all { it.titleResource != 0 && it.textResource != 0 } &&
                article.keyPointResources.isNotEmpty() &&
                article.generalInformationNoteResource != 0
        })

        assertTrue(educationArticles
            .filter { it.topic == EducationArticleTopic.TIRES }
            .all {
                EducationRelatedScreen.TIRE_CATALOG in it.relatedScreens &&
                    EducationRelatedScreen.MOTORCYCLE_PROFILE in it.relatedScreens
            })
        assertTrue(educationArticles
            .filter { it.topic == EducationArticleTopic.OIL }
            .all { EducationRelatedScreen.OIL_CATALOG in it.relatedScreens })
    }

    @Test
    fun examplesPreserveExistingTireAndDotMarkings() {
        val tireExample = requireNotNull(educationArticles.single {
            it.id == EducationArticleIds.TIRE_RATINGS
        }.example)
        val dotExample = requireNotNull(educationArticles.single {
            it.id == EducationArticleIds.TIRE_DOT
        }.example)

        assertEquals("110/70-17 54H", tireExample.marking)
        assertEquals(listOf("90", "80", "17", "46", "S"), tireExample.segments.map { it.value })
        assertEquals("3525", dotExample.marking)
        assertEquals(listOf("35", "25"), dotExample.segments.map { it.value })
    }
}
