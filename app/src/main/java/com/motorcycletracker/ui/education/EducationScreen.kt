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
                title = { Text(stringResource(R.string.more_guide)) },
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
                .testTag("guide_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(educationArticles, key = { it.id }) { article ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenArticle(article.id) }
                        .testTag("guide_item_${article.id}")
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
                title = { Text(stringResource(R.string.more_guide)) },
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
                text = stringResource(R.string.guide_article_not_found),
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp)
                    .testTag("guide_article_not_found")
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
                    modifier = Modifier.testTag("guide_article_title_${article.id}")
                )
                Column(
                    modifier = Modifier.testTag("guide_article_content_${article.id}"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(article.summaryResource),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    article.sections.forEachIndexed { index, section ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(section.titleResource),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.testTag(
                                    "guide_article_section_${article.id}_$index"
                                )
                            )
                            Text(
                                text = stringResource(section.textResource),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            section.bulletResources.forEach { bulletResource ->
                                Text(
                                    text = "• ${stringResource(bulletResource)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(article.generalInformationNoteResource),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("guide_article_note_${article.id}")
                    )
                }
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
