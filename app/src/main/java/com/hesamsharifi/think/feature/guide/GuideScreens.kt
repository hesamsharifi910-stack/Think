package com.hesamsharifi.think.feature.guide

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hesamsharifi.think.core.ui.GameTopBar
import com.hesamsharifi.think.core.ui.TutorialContentBody
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.core.ui.thinkStaggeredEntrance
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.GameCatalog
import com.hesamsharifi.think.domain.model.GameCategory
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.feature.home.CategoryHeader
import com.hesamsharifi.think.feature.home.gameIconFor
import com.hesamsharifi.think.ui.theme.ThinkThemeExtras

@Composable
fun GuideListScreen(
    onBack: () -> Unit,
    onOpenGuideGame: (GameId) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "راهنمای بازی‌ها",
            subtitle = "آموزش کامل هر ۱۷ بازی",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("guide_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            var staggerIndex = 0
            GameCategory.entries.forEach { category ->
                val games = GameCatalog.gamesIn(category)
                val headerIdx = staggerIndex++
                item(key = "guide_header_${category.id}") {
                    CategoryHeader(
                        category = category,
                        count = games.size,
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 2.dp)
                            .thinkStaggeredEntrance(index = headerIdx)
                    )
                }
                val baseIdx = staggerIndex
                staggerIndex += games.size
                itemsIndexed(items = games, key = { _, g -> "guide_game_${g.id.id}" }) { idx, game ->
                    val accent = ThinkThemeExtras.colors.accentFor(category)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .thinkStaggeredEntrance(index = baseIdx + idx)
                            .thinkBouncePress(pressedScale = 0.96f)
                            .clickable { onOpenGuideGame(game.id) }
                            .testTag("guide_card_${game.id.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.container),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = gameIconFor(game.id),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = accent.content
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = game.titleFa,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = game.shortDescriptionFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "مشاهده آموزش ${game.titleFa}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GuideDetailScreen(
    gameId: GameId,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tutorial = GameTutorialRepository.tutorialFor(gameId)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "آموزش ${tutorial.titleFa}",
            subtitle = "راهنمای کامل",
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            TutorialContentBody(
                tutorial = tutorial,
                modifier = Modifier.thinkStaggeredEntrance(index = 0)
            )
        }
    }
}
