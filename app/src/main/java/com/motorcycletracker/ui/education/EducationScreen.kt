package com.motorcycletracker.ui.education

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motorcycletracker.R

object EducationArticleIds {
    const val TIRE_RATINGS = "tire_ratings"
    const val TIRE_DOT = "tire_dot"
    const val TIRE_COMPOUND = "tire_compound"
    const val ENGINE_OIL = "engine_oil"
    const val FINAL_DRIVE_OIL = "final_drive_oil"
}

private data class EducationArticle(
    val id: String,
    val titleResource: Int,
    val contentResource: Int
)

private val educationArticles = listOf(
    EducationArticle(
        EducationArticleIds.TIRE_RATINGS,
        R.string.education_article_tire_ratings_title,
        R.string.education_article_tire_ratings_content
    ),
    EducationArticle(
        EducationArticleIds.TIRE_DOT,
        R.string.education_article_tire_dot_title,
        R.string.education_article_tire_dot_content
    ),
    EducationArticle(
        EducationArticleIds.TIRE_COMPOUND,
        R.string.education_article_tire_compound_title,
        R.string.education_article_tire_compound_content
    ),
    EducationArticle(
        EducationArticleIds.ENGINE_OIL,
        R.string.education_article_engine_oil_title,
        R.string.education_article_engine_oil_content
    ),
    EducationArticle(
        EducationArticleIds.FINAL_DRIVE_OIL,
        R.string.education_article_final_drive_oil_title,
        R.string.education_article_final_drive_oil_content
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EducationScreen(
    onNavigateBack: () -> Unit,
    onOpenArticle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.more_education)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("education_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(educationArticles, key = { it.id }) { article ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenArticle(article.id) }
                        .testTag("education_item_${article.id}")
                ) {
                    Text(
                        text = stringResource(article.titleResource),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EducationArticleScreen(
    articleId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val article = educationArticles.firstOrNull { it.id == articleId }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.more_education)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (article == null) {
            Text(
                text = stringResource(R.string.education_article_not_found),
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp)
                    .testTag("education_article_not_found")
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(article.titleResource),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.testTag("education_article_title_${article.id}")
                )
                Text(
                    text = stringResource(article.contentResource),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.testTag("education_article_content_${article.id}")
                )
            }
        }
    }
}

@Composable
fun EducationArticleLink(
    labelResource: Int,
    testTag: String,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, modifier = Modifier.testTag(testTag)) {
        Text(stringResource(labelResource))
    }
}
