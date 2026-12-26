package com.hesamsharifi.think.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.domain.model.TutorialExampleType
import com.hesamsharifi.think.ui.theme.BoardBlue
import com.hesamsharifi.think.ui.theme.BoardGreen
import com.hesamsharifi.think.ui.theme.BoardOrange
import com.hesamsharifi.think.ui.theme.BoardPurple
import com.hesamsharifi.think.ui.theme.BoardRed
import com.hesamsharifi.think.ui.theme.BoardYellow
import com.hesamsharifi.think.ui.theme.FollowCanvasBg
import com.hesamsharifi.think.ui.theme.FollowDiagonalLine
import com.hesamsharifi.think.ui.theme.FollowDotRed
import com.hesamsharifi.think.ui.theme.FollowPolygonOutline
import com.hesamsharifi.think.ui.theme.ThinkThemeExtras

@Composable
fun TutorialExampleView(
    exampleType: TutorialExampleType,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            when (exampleType) {
                TutorialExampleType.CUBE_GRID -> CubeExample()
                TutorialExampleType.NUMBER_SEE_GRID -> NumberSeeExample()
                TutorialExampleType.FOLLOW_PATH -> FollowExample()
                TutorialExampleType.COLOR_SEQUENCE_BARS -> ColorSequenceExample()
                TutorialExampleType.PAIRS_CARDS -> PairsExample()
                TutorialExampleType.COLOR_OR_WORD_SAMPLE -> ColorOrWordExample()
                TutorialExampleType.NUMBER_MEMORY_SAMPLE -> NumberMemoryExample()
                TutorialExampleType.WHATS_CHANGED_COMPARE -> WhatsChangedExample()
                TutorialExampleType.WHERE_OBJECTS_GRID -> WhereObjectsExample()
                TutorialExampleType.HIDDEN_PATH_GRID -> HiddenPathExample()
                TutorialExampleType.BALL_AND_CUPS_ROW -> BallCupsExample()
                TutorialExampleType.MIDDLE_ARROW_ROW -> MiddleArrowExample()
                TutorialExampleType.FIND_DIFFERENT_GRID -> FindDifferentExample()
                TutorialExampleType.QUICK_MATH_SAMPLE -> QuickMathExample()
                TutorialExampleType.NEXT_NUMBER_SAMPLE -> NextNumberExample()
                TutorialExampleType.WORD_MEMORY_CHIPS -> WordMemoryExample()
                TutorialExampleType.SCRAMBLED_WORD_TILES -> ScrambledWordExample()
            }
        }
    }
}

@Composable
private fun CubeExample() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MiniGrid(rows = 3, cols = 3) { r, c ->
            val color = when {
                r == 0 && c == 1 -> BoardRed
                r == 2 && c == 0 -> BoardRed
                r == 1 && c == 2 -> BoardRed
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Box(Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).background(color))
        }
        Text("←", style = MaterialTheme.typography.titleMedium)
        MiniGrid(rows = 3, cols = 3) { r, c ->
            val color = when {
                r == 0 && c == 1 -> BoardBlue
                r == 2 && c == 0 -> BoardBlue
                r == 1 && c == 2 -> BoardGreen
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Box(
                Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
                    .then(
                        if (r == 1 && c == 2) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(4.dp))
                        else Modifier
                    )
            )
        }
    }
}

@Composable
private fun NumberSeeExample() {
    val vals = listOf(3, 1, 4, 2)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        vals.forEach { num ->
            val isDone = num == 1
            val bg = if (isDone) ThinkThemeExtras.colors.successContainer else MaterialTheme.colorScheme.surface
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(1.dp, if (isDone) ThinkThemeExtras.colors.success else MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(PersianUtils.toPersianDigits(num), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FollowExample() {
    Box(
        modifier = Modifier
            .size(width = 160.dp, height = 96.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(FollowCanvasBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(width = 136.dp, height = 74.dp)) {
            val tl = Offset(20f, 10f)
            val tr = Offset(size.width - 20f, 10f)
            val br = Offset(size.width - 20f, size.height - 10f)
            val bl = Offset(20f, size.height - 10f)
            drawLine(FollowDiagonalLine, tl, br, strokeWidth = 2f)
            drawLine(FollowDiagonalLine, tr, bl, strokeWidth = 2f)
            drawLine(FollowPolygonOutline, tl, tr, strokeWidth = 4f)
            drawLine(FollowPolygonOutline, tr, br, strokeWidth = 4f)
            drawLine(FollowPolygonOutline, br, bl, strokeWidth = 4f)
            drawLine(FollowPolygonOutline, bl, tl, strokeWidth = 4f)
            drawCircle(FollowDotRed, radius = 9f, center = Offset((tl.x + br.x) * 0.42f, (tl.y + br.y) * 0.42f))
        }
    }
}

@Composable
private fun ColorSequenceExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(BoardRed to "۱", BoardBlue to "۳", BoardGreen to "۲", BoardYellow to "۴").forEach { (c, label) ->
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(c),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PairsExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(ThinkThemeExtras.colors.successContainer)
                .border(1.5.dp, ThinkThemeExtras.colors.success, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Star, contentDescription = null, tint = ThinkThemeExtras.colors.success)
        }
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text("؟", fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(ThinkThemeExtras.colors.successContainer)
                .border(1.5.dp, ThinkThemeExtras.colors.success, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Star, contentDescription = null, tint = ThinkThemeExtras.colors.success)
        }
    }
}

@Composable
private fun ColorOrWordExample() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
            Text(
                text = "قرمز",
                color = BoardBlue,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        Text("←", style = MaterialTheme.typography.titleMedium)
        Surface(shape = RoundedCornerShape(12.dp), color = BoardBlue) {
            Text(
                text = "پاسخ: آبی",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun NumberMemoryExample() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ChipBox(PersianUtils.toPersianDigits("472"), MaterialTheme.colorScheme.primaryContainer)
        Text("سخت ←")
        ChipBox(PersianUtils.toPersianDigits("274"), ThinkThemeExtras.colors.successContainer)
    }
}

@Composable
private fun WhatsChangedExample() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(BoardBlue))
            Box(Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)).background(BoardOrange))
        }
        Text("←")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(BoardBlue))
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)).background(BoardPurple)
                    .border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(6.dp))
            )
        }
    }
}

@Composable
private fun WhereObjectsExample() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MiniGrid(rows = 2, cols = 2) { r, c ->
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                if (r == 0 && c == 1) Icon(Icons.Default.Key, null, modifier = Modifier.size(16.dp), tint = BoardOrange)
                if (r == 1 && c == 0) Icon(Icons.Default.Lightbulb, null, modifier = Modifier.size(16.dp), tint = BoardYellow)
            }
        }
        Text("کلید کجا بود؟", style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun HiddenPathExample() {
    val order = mapOf((0 to 0) to "۱", (0 to 1) to "۲", (1 to 1) to "۳", (1 to 2) to "۴")
    MiniGrid(rows = 2, cols = 3) { r, c ->
        val lbl = order[r to c]
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (lbl != null) BoardBlue else MaterialTheme.colorScheme.outlineVariant),
            contentAlignment = Alignment.Center
        ) {
            if (lbl != null) Text(lbl, color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun BallCupsExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
        repeat(3) { i ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(width = 36.dp, height = 34.dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(if (i == 1) BoardPurple else MaterialTheme.colorScheme.outline)
                )
                if (i == 1) {
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.size(12.dp).clip(CircleShape).background(BoardRed))
                }
            }
        }
    }
}

@Composable
private fun MiddleArrowExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.Default.ArrowDownward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
            Icon(Icons.Default.ArrowUpward, null, modifier = Modifier.padding(6.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FindDifferentExample() {
    MiniGrid(rows = 2, cols = 4) { r, c ->
        val isDiff = r == 1 && c == 2
        Box(
            Modifier
                .size(24.dp)
                .rotate(if (isDiff) 45f else 0f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isDiff) BoardOrange else BoardBlue)
        )
    }
}

@Composable
private fun QuickMathExample() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ChipBox(PersianUtils.toPersianDigits("7 + 5 = ؟"), MaterialTheme.colorScheme.surface)
        ChipBox(PersianUtils.toPersianDigits("12"), ThinkThemeExtras.colors.successContainer)
    }
}

@Composable
private fun NextNumberExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf("2", "4", "6", "8").forEach { n ->
            ChipBox(PersianUtils.toPersianDigits(n), MaterialTheme.colorScheme.surface)
        }
        ChipBox("۱۰", ThinkThemeExtras.colors.successContainer)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordMemoryExample() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ChipBox("دریا", MaterialTheme.colorScheme.primaryContainer)
        ChipBox("کتاب", MaterialTheme.colorScheme.primaryContainer)
        ChipBox("باران", MaterialTheme.colorScheme.surface)
    }
}

@Composable
private fun ScrambledWordExample() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("ت", "ا", "ک", "ب").forEach { ch ->
            ChipBox(ch, MaterialTheme.colorScheme.surface)
        }
        Text("←")
        ChipBox("کتاب", ThinkThemeExtras.colors.successContainer)
    }
}

@Composable
private fun ChipBox(text: String, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MiniGrid(
    rows: Int,
    cols: Int,
    cell: @Composable (row: Int, col: Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in 0 until cols) {
                    cell(r, c)
                }
            }
        }
    }
}
