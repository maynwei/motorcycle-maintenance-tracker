package com.motorcycletracker.ui.education

import com.motorcycletracker.R

object EducationArticleIds {
    const val TIRE_RATINGS = "tire_ratings"
    const val TIRE_DOT = "tire_dot"
    const val TIRE_COMPOUND = "tire_compound"
    const val ENGINE_OIL = "engine_oil"
    const val FINAL_DRIVE_OIL = "final_drive_oil"
}

enum class EducationArticleTopic {
    TIRES,
    OIL
}

enum class EducationRelatedScreen {
    OIL_CATALOG,
    TIRE_CATALOG,
    MOTORCYCLE_PROFILE
}

data class EducationArticleSection(
    val titleResource: Int,
    val textResource: Int,
    val bulletResources: List<Int> = emptyList()
)

data class EducationArticleExampleSegment(
    val value: String,
    val labelResource: Int,
    val explanationResource: Int
)

data class EducationArticleExample(
    val marking: String,
    val titleResource: Int,
    val segments: List<EducationArticleExampleSegment>
)

data class EducationArticle(
    val id: String,
    val topic: EducationArticleTopic,
    val titleResource: Int,
    val summaryResource: Int,
    val readingMinutes: Int,
    val sections: List<EducationArticleSection>,
    val keyPointResources: List<Int>,
    val relatedScreens: List<EducationRelatedScreen>,
    val example: EducationArticleExample? = null,
    val generalInformationNoteResource: Int = R.string.guide_general_information_note
)

internal val educationArticles = listOf(
    EducationArticle(
        id = EducationArticleIds.TIRE_RATINGS,
        topic = EducationArticleTopic.TIRES,
        titleResource = R.string.education_article_tire_ratings_title,
        summaryResource = R.string.guide_article_tire_ratings_summary,
        readingMinutes = 2,
        sections = listOf(
            EducationArticleSection(
                titleResource = R.string.guide_tire_ratings_size_title,
                textResource = R.string.guide_tire_ratings_size_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_tire_ratings_load_speed_title,
                textResource = R.string.guide_tire_ratings_load_speed_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_tire_ratings_check_title,
                textResource = R.string.guide_tire_ratings_check_text
            )
        ),
        keyPointResources = listOf(
            R.string.guide_tire_ratings_key_point_marking,
            R.string.guide_tire_ratings_key_point_fitment
        ),
        relatedScreens = listOf(
            EducationRelatedScreen.TIRE_CATALOG,
            EducationRelatedScreen.MOTORCYCLE_PROFILE
        ),
        example = EducationArticleExample(
            marking = "110/70-17 54H",
            titleResource = R.string.guide_example_tire_marking_title,
            segments = listOf(
                EducationArticleExampleSegment(
                    "90",
                    R.string.guide_example_width,
                    R.string.guide_example_width_text
                ),
                EducationArticleExampleSegment(
                    "80",
                    R.string.guide_example_sidewall,
                    R.string.guide_example_sidewall_text
                ),
                EducationArticleExampleSegment(
                    "17",
                    R.string.guide_example_rim,
                    R.string.guide_example_rim_text
                ),
                EducationArticleExampleSegment(
                    "46",
                    R.string.guide_example_load,
                    R.string.guide_example_load_text
                ),
                EducationArticleExampleSegment(
                    "S",
                    R.string.guide_example_speed,
                    R.string.guide_example_speed_text
                )
            )
        )
    ),
    EducationArticle(
        id = EducationArticleIds.TIRE_DOT,
        topic = EducationArticleTopic.TIRES,
        titleResource = R.string.education_article_tire_dot_title,
        summaryResource = R.string.guide_article_tire_dot_summary,
        readingMinutes = 2,
        sections = listOf(
            EducationArticleSection(
                titleResource = R.string.guide_tire_dot_read_title,
                textResource = R.string.guide_tire_dot_read_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_tire_dot_age_title,
                textResource = R.string.guide_tire_dot_age_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_tire_dot_record_title,
                textResource = R.string.guide_tire_dot_record_text
            )
        ),
        keyPointResources = listOf(
            R.string.guide_tire_dot_key_point_age,
            R.string.guide_tire_dot_key_point_record
        ),
        relatedScreens = listOf(
            EducationRelatedScreen.TIRE_CATALOG,
            EducationRelatedScreen.MOTORCYCLE_PROFILE
        ),
        example = EducationArticleExample(
            marking = "3525",
            titleResource = R.string.guide_example_dot_title,
            segments = listOf(
                EducationArticleExampleSegment(
                    "35",
                    R.string.guide_example_week,
                    R.string.guide_example_week_text
                ),
                EducationArticleExampleSegment(
                    "25",
                    R.string.guide_example_year,
                    R.string.guide_example_year_text
                )
            )
        )
    ),
    EducationArticle(
        id = EducationArticleIds.TIRE_COMPOUND,
        topic = EducationArticleTopic.TIRES,
        titleResource = R.string.education_article_tire_compound_title,
        summaryResource = R.string.guide_article_tire_compound_summary,
        readingMinutes = 2,
        sections = listOf(
            EducationArticleSection(
                titleResource = R.string.guide_tire_compound_characteristics_title,
                textResource = R.string.guide_tire_compound_characteristics_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_tire_compound_classification_title,
                textResource = R.string.guide_tire_compound_classification_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_tire_compound_selection_title,
                textResource = R.string.guide_tire_compound_selection_text
            )
        ),
        keyPointResources = listOf(
            R.string.guide_tire_compound_key_point_owner,
            R.string.guide_tire_compound_key_point_unknown
        ),
        relatedScreens = listOf(
            EducationRelatedScreen.TIRE_CATALOG,
            EducationRelatedScreen.MOTORCYCLE_PROFILE
        )
    ),
    EducationArticle(
        id = EducationArticleIds.ENGINE_OIL,
        topic = EducationArticleTopic.OIL,
        titleResource = R.string.education_article_engine_oil_title,
        summaryResource = R.string.guide_article_engine_oil_summary,
        readingMinutes = 2,
        sections = listOf(
            EducationArticleSection(
                titleResource = R.string.guide_engine_oil_sae_title,
                textResource = R.string.guide_engine_oil_sae_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_engine_oil_api_jaso_title,
                textResource = R.string.guide_engine_oil_api_jaso_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_engine_oil_selection_title,
                textResource = R.string.guide_engine_oil_selection_text
            )
        ),
        keyPointResources = listOf(
            R.string.guide_engine_oil_key_point_manual,
            R.string.guide_engine_oil_key_point_clutch
        ),
        relatedScreens = listOf(EducationRelatedScreen.OIL_CATALOG)
    ),
    EducationArticle(
        id = EducationArticleIds.FINAL_DRIVE_OIL,
        topic = EducationArticleTopic.OIL,
        titleResource = R.string.education_article_final_drive_oil_title,
        summaryResource = R.string.guide_article_final_drive_oil_summary,
        readingMinutes = 2,
        sections = listOf(
            EducationArticleSection(
                titleResource = R.string.guide_final_drive_separate_title,
                textResource = R.string.guide_final_drive_separate_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_final_drive_interval_title,
                textResource = R.string.guide_final_drive_interval_text
            ),
            EducationArticleSection(
                titleResource = R.string.guide_final_drive_product_title,
                textResource = R.string.guide_final_drive_product_text
            )
        ),
        keyPointResources = listOf(
            R.string.guide_final_drive_key_point_interval,
            R.string.guide_final_drive_key_point_records
        ),
        relatedScreens = listOf(EducationRelatedScreen.OIL_CATALOG)
    )
)
