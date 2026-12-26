package com.hesamsharifi.think.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hesamsharifi.think.R
import com.hesamsharifi.think.core.common.RecordFormatter
import com.hesamsharifi.think.core.ui.ThinkMotion
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.core.ui.thinkStaggeredEntrance
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.GameCatalog
import com.hesamsharifi.think.domain.model.GameCategory
import com.hesamsharifi.think.domain.model.GameDefinition
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.domain.model.ThemeMode
import com.hesamsharifi.think.ui.theme.ThinkThemeExtras

@Composable
fun HomeScreen(
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onCycleTheme: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGame: (GameId) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HomeTopHeader(
            themeMode = settings.themeMode,
            onCycleTheme = onCycleTheme,
            onOpenGuide = onOpenGuide,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_games_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            var staggerIndex = 0
            GameCategory.entries.forEach { category ->
                val headerIdx = staggerIndex++
                item(key = "header_${category.id}") {
                    CategoryHeader(
                        category = category,
                        count = GameCatalog.gamesIn(category).size,
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 2.dp)
                            .thinkStaggeredEntrance(index = headerIdx)
                    )
                }
                val categoryGames = GameCatalog.gamesIn(category)
                val baseIdx = staggerIndex
                staggerIndex += categoryGames.size
                itemsIndexed(
                    items = categoryGames,
                    key = { _, game -> "game_${game.id.id}" }
                ) { idx, game ->
                    val gameRecords = records.entries
                        .filter { it.key.gameId == game.id }
                        .associate { it.key.difficulty to it.value }
                    GameHomeCard(
                        game = game,
                        recordSummary = RecordFormatter.homeSummary(game.id, gameRecords),
                        onClick = { onOpenGame(game.id) },
                        modifier = Modifier.thinkStaggeredEntrance(index = baseIdx + idx)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    themeMode: ThemeMode,
    onCycleTheme: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val themeIcon = when (themeMode) {
        ThemeMode.LIGHT -> Icons.Default.LightMode
        ThemeMode.DARK -> Icons.Default.DarkMode
        ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
    }
    val badgeScale = remember { Animatable(0.55f) }
    val badgeSpin = remember { Animatable(-28f) }
    LaunchedEffect(Unit) {
        badgeScale.animateTo(1f, ThinkMotion.bouncySpring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow))
    }
    LaunchedEffect(Unit) {
        badgeSpin.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_think_brand),
                contentDescription = "نشان برنامه Think",
                modifier = Modifier
                    .size(42.dp)
                    .graphicsLayer {
                        scaleX = badgeScale.value
                        scaleY = badgeScale.value
                        rotationZ = badgeSpin.value
                    }
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Think",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "۱۷ بازی تمرین ذهن و حافظه",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpenGuide,
                modifier = Modifier
                    .thinkBouncePress(pressedScale = 0.86f)
                    .testTag("home_guide_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = "راهنما",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onCycleTheme,
                modifier = Modifier
                    .thinkBouncePress(pressedScale = 0.86f)
                    .testTag("home_theme_button")
            ) {
                AnimatedContent(
                    targetState = themeIcon,
                    transitionSpec = {
                        (scaleIn(ThinkMotion.snappySpring()) + fadeIn(tween(120)))
                            .togetherWith(scaleOut(tween(90)) + fadeOut(tween(90)))
                    },
                    label = "home_theme_icon"
                ) { icon ->
                    Icon(
                        imageVector = icon,
                        contentDescription = "تغییر تم (${themeMode.labelFa})",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .thinkBouncePress(pressedScale = 0.86f)
                    .testTag("home_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "تنظیمات",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
fun CategoryHeader(
    category: GameCategory,
    count: Int,
    modifier: Modifier = Modifier
) {
    val accent = ThinkThemeExtras.colors.accentFor(category)
    val icon = when (category) {
        GameCategory.MEMORY -> Icons.Default.Psychology
        GameCategory.FOCUS -> Icons.Default.Visibility
        GameCategory.SPEED -> Icons.Default.Bolt
        GameCategory.LOGIC_AND_WORDS -> Icons.Default.Extension
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = accent.content
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.titleFa,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = category.subtitleFa,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = CircleShape,
            color = accent.container
        ) {
            Text(
                text = com.hesamsharifi.think.core.common.PersianUtils.toPersianDigits(count),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent.content,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun GameHomeCard(
    game: GameDefinition,
    recordSummary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = ThinkThemeExtras.colors.accentFor(game.category)
    val icon = gameIconFor(game.id)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .thinkBouncePress(pressedScale = 0.96f)
            .clickable(onClick = onClick)
            .testTag("game_card_${game.id.id}"),
        shape = RoundedCornerShape(18.dp),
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
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = accent.content
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.titleFa,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = game.shortDescriptionFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.container.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = recordSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.content,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "ورود به بازی ${game.titleFa}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun gameIconFor(gameId: GameId): ImageVector = when (gameId) {
    GameId.CUBE -> Icons.Default.GridView
    GameId.NUMBER_SEE -> Icons.Default.Visibility
    GameId.FOLLOW -> Icons.Default.Bolt
    GameId.COLOR_SEQUENCE -> Icons.Default.Extension
    GameId.PAIRS -> Icons.Default.GridView
    GameId.COLOR_OR_WORD -> Icons.Default.Psychology
    GameId.NUMBER_MEMORY -> Icons.Default.Psychology
    GameId.WHATS_CHANGED -> Icons.Default.Visibility
    GameId.WHERE_ARE_OBJECTS -> Icons.Default.Psychology
    GameId.HIDDEN_PATH -> Icons.Default.Extension
    GameId.BALL_AND_CUPS -> Icons.Default.Bolt
    GameId.MIDDLE_ARROW -> Icons.Default.Visibility
    GameId.FIND_DIFFERENT -> Icons.Default.Visibility
    GameId.QUICK_MATH -> Icons.Default.Bolt
    GameId.NEXT_NUMBER -> Icons.Default.Extension
    GameId.WORD_MEMORY -> Icons.Default.Psychology
    GameId.SCRAMBLED_WORD -> Icons.Default.Extension
}
