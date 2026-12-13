package com.motorcycletracker.ui.education

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
            EducationArticleTopic.entries.forEach { topic ->
                val topicArticles = educationArticles.filter { it.topic == topic }
                item(key = "guide_topic_${topic.name}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp)
                            .testTag("guide_topic_${topic.name.lowercase()}"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = topicIcon(topic),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(topicTitleResource(topic)),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
                items(topicArticles, key = { it.id }) { article ->
                    Card(
                        onClick = { onOpenArticle(article.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guide_item_${article.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = topicIcon(topic),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(article.titleResource),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(article.summaryResource),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(
                                        R.string.guide_reading_time,
                                        article.readingMinutes
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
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
    onOpenRelatedScreen: (EducationRelatedScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val article = educationArticles.firstOrNull { it.id == articleId }
    var expandedSections by remember(article?.id) { mutableStateOf(setOf(0)) }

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
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag("guide_article_summary_${article.id}")
                    )
                    article.sections.forEachIndexed { index, section ->
                        GuideArticleSectionCard(
                            articleId = article.id,
                            index = index,
                            section = section,
                            expanded = index in expandedSections,
                            onClick = {
                                expandedSections = if (index in expandedSections) {
                                    expandedSections - index
                                } else {
                                    expandedSections + index
                                }
                            }
                        )
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guide_article_key_points_${article.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.guide_article_key_points),
                                style = MaterialTheme.typography.titleMedium
                            )
                            article.keyPointResources.forEach { pointResource ->
                                Text(
                                    text = "• ${stringResource(pointResource)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    article.example?.let { example ->
                        GuideArticleExampleCard(
                            articleId = article.id,
                            example = example
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guide_related_section"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.guide_related_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        article.relatedScreens.forEach { destination ->
                            TextButton(
                                onClick = { onOpenRelatedScreen(destination) },
                                modifier = Modifier.testTag(relatedScreenTag(destination))
                            ) {
                                Text(stringResource(relatedScreenTitleResource(destination)))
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
private fun GuideArticleSectionCard(
    articleId: String,
    index: Int,
    section: EducationArticleSection,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_article_section_card_${articleId}_$index")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(section.titleResource),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("guide_article_section_${articleId}_$index")
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }
            if (expanded) {
                Text(
                    text = stringResource(section.textResource),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("guide_article_section_body_${articleId}_$index")
                )
                section.bulletResources.forEach { bulletResource ->
                    Text(
                        text = "• ${stringResource(bulletResource)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuideArticleExampleCard(
    articleId: String,
    example: EducationArticleExample
) {
    val segmentColors = listOf(
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer,
        MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.inverseSurface to MaterialTheme.colorScheme.inverseOnSurface
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_article_example_$articleId")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(example.titleResource),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = example.marking,
                style = MaterialTheme.typography.headlineSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                example.segments.forEachIndexed { index, segment ->
                    val (background, content) = segmentColors[index % segmentColors.size]
                    Surface(
                        color = background,
                        contentColor = content,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .widthIn(min = 132.dp, max = 220.dp)
                            .testTag("guide_example_segment_${articleId}_$index")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = segment.value,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = stringResource(segment.labelResource),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = stringResource(segment.explanationResource),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun topicIcon(topic: EducationArticleTopic) = when (topic) {
    EducationArticleTopic.TIRES -> Icons.Default.TwoWheeler
    EducationArticleTopic.OIL -> Icons.Default.Build
}

private fun topicTitleResource(topic: EducationArticleTopic) = when (topic) {
    EducationArticleTopic.TIRES -> R.string.guide_topic_tires
    EducationArticleTopic.OIL -> R.string.guide_topic_oil
}

private fun relatedScreenTitleResource(destination: EducationRelatedScreen) = when (destination) {
    EducationRelatedScreen.OIL_CATALOG -> R.string.guide_related_oil_catalog
    EducationRelatedScreen.TIRE_CATALOG -> R.string.guide_related_tire_catalog
    EducationRelatedScreen.MOTORCYCLE_PROFILE -> R.string.guide_related_tire_profile
}

private fun relatedScreenTag(destination: EducationRelatedScreen) =
    "guide_related_${destination.name.lowercase()}"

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
