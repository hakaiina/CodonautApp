package ru.codonaut.app.features.progress

import ru.codonaut.app.core.ui.theme.scaledAppTextSize

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.codonaut.app.R
import ru.codonaut.app.core.ui.theme.CodonautColors
import ru.codonaut.app.core.ui.theme.CodonautTheme
import ru.codonaut.app.core.ui.theme.Rubik
import ru.codonaut.app.domain.model.ProgrammingLanguage

// ProgressScreen показывает уровень, XP, статистику, полосы по языкам и кнопку перехода к обучению

@Composable
fun ProgressScreen(
    onOpenCourseMap: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory)
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    ProgressScreenContent(state, onOpenCourseMap, modifier)
}

@Composable
private fun ProgressScreenContent(
    state: ProgressUiState,
    onOpenCourseMap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        state.isLoading -> Box(
            modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = CodonautColors.DeepTeal)
        }
        state.error != null -> Box(
            modifier.fillMaxSize().padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = state.error,
                color = CodonautColors.MochaGray,
                fontFamily = Rubik,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        else -> Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ProgressHeader()
            OverallLevelCard(state)
            OverallStats(state)
            Text(
                text = "По языкам",
                fontFamily = Rubik,
                fontSize = 15.sp.scaledAppTextSize(),
                lineHeight = 19.sp.scaledAppTextSize(),
                fontWeight = FontWeight.Bold,
                color = CodonautColors.EspressoBlack
            )
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                state.languages.forEach { language -> LanguageProgressRow(language) }
            }
            LearningTipCard(
                hasProgress = state.hasProgress,
                allLessonsCompleted = state.allLessonsCompleted,
                nextAvailableLanguage = state.nextAvailableLanguage,
                onOpenCourseMap = onOpenCourseMap
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun ProgressHeader() {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 117.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(top = 8.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = "Твой прогресс",
                fontFamily = Rubik,
                fontSize = 21.sp.scaledAppTextSize(),
                lineHeight = 25.sp.scaledAppTextSize(),
                fontWeight = FontWeight.Bold,
                color = CodonautColors.EspressoBlack,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Растёшь с каждым решением.\nПродолжай учиться, чтобы становиться лучше — курс на новые языки и орбиты!",
                fontFamily = Rubik,
                fontSize = 11.sp.scaledAppTextSize(),
                lineHeight = 14.sp.scaledAppTextSize(),
                color = CodonautColors.MochaGray
            )
        }
        Image(
            painter = painterResource(R.drawable.progress_astronaut),
            contentDescription = "Космонавт",
            modifier = Modifier.size(117.dp),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun OverallLevelCard(state: ProgressUiState) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CodonautColors.DarkCocoa)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "ОБЩИЙ УРОВЕНЬ",
                modifier = Modifier.weight(1f),
                fontFamily = Rubik,
                fontSize = 8.sp.scaledAppTextSize(),
                lineHeight = 10.sp.scaledAppTextSize(),
                fontWeight = FontWeight.Bold,
                color = CodonautColors.WarmStone
            )
            Text(
                text = "${state.totalXp} XP",
                modifier = Modifier.clip(CircleShape)
                    .background(CodonautColors.Amber)
                    .padding(horizontal = 15.dp, vertical = 5.dp),
                fontFamily = Rubik,
                fontSize = 9.sp.scaledAppTextSize(),
                lineHeight = 11.sp.scaledAppTextSize(),
                fontWeight = FontWeight.Bold,
                color = CodonautColors.OnAmber
            )
        }
        Text(
            text = "Уровень ${state.level.toString().padStart(2, '0')}",
            fontFamily = Rubik,
            fontSize = 16.sp.scaledAppTextSize(),
            lineHeight = 19.sp.scaledAppTextSize(),
            fontWeight = FontWeight.Bold,
            color = CodonautColors.SoftCream
        )
        Box(
            modifier = Modifier.fillMaxWidth().height(5.dp)
                .clip(CircleShape).background(CodonautColors.MochaGray)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(state.levelProgress.coerceIn(0f, 1f))
                    .height(5.dp).clip(CircleShape).background(CodonautColors.Amber)
            )
            if (state.levelProgress <= 0f) {
                Box(
                    modifier = Modifier.align(Alignment.CenterStart).size(5.dp)
                        .background(CodonautColors.Amber, CircleShape)
                )
            }
        }
        Text(
            text = if (state.totalXp == 0L) "Начни первый урок, чтобы открыть прогресс"
            else "До следующего уровня — ${150 - state.xpIntoLevel} XP",
            fontFamily = Rubik,
            fontSize = 8.sp.scaledAppTextSize(),
            lineHeight = 10.sp.scaledAppTextSize(),
            color = CodonautColors.WarmStone
        )
    }
}

@Composable
private fun OverallStats(state: ProgressUiState) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard(
            value = state.completedLessons.toString(),
            label = "уроков пройдено",
            valueColor = CodonautColors.DeepTeal,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            value = state.solvedTasks.toString(),
            label = "задач решено",
            valueColor = CodonautColors.Amber,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCard(value: String, label: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.height(60.dp).clip(RoundedCornerShape(14.dp))
            .background(CodonautColors.CardSurface).padding(horizontal = 15.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(value, fontFamily = Rubik, fontSize = 18.sp.scaledAppTextSize(), lineHeight = 20.sp.scaledAppTextSize(),
            fontWeight = FontWeight.Bold, color = valueColor)
        Text(label, fontFamily = Rubik, fontSize = 8.sp.scaledAppTextSize(), lineHeight = 10.sp.scaledAppTextSize(),
            color = CodonautColors.MochaGray)
    }
}

@Composable
private fun LanguageProgressRow(progress: LanguageProgressUiModel) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
            .clip(RoundedCornerShape(13.dp)).background(CodonautColors.CardSurface)
            .padding(horizontal = 5.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(languageIcon(progress.language)),
            contentDescription = progress.language.displayName,
            modifier = Modifier.size(40.dp),
            contentScale = ContentScale.Fit
        )
        Column(
            modifier = Modifier.weight(1f).padding(start = 7.dp, end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = progress.language.displayName,
                fontFamily = Rubik,
                fontSize = 11.sp.scaledAppTextSize(),
                lineHeight = 13.sp.scaledAppTextSize(),
                fontWeight = FontWeight.Bold,
                color = CodonautColors.EspressoBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${progress.completedLessons} ${russianLessonWord(progress.completedLessons)} · ${progress.xp} XP",
                fontFamily = Rubik,
                fontSize = 8.sp.scaledAppTextSize(),
                lineHeight = 10.sp.scaledAppTextSize(),
                color = CodonautColors.MochaGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier.width(76.dp).height(5.dp)
                .clip(CircleShape).background(CodonautColors.WarmMist)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(progress.fraction.coerceIn(0f, 1f))
                    .height(5.dp).clip(CircleShape).background(CodonautColors.DeepTeal)
            )
            if (progress.completedLessons == 0) {
                Box(
                    modifier = Modifier.align(Alignment.CenterStart).size(5.dp)
                        .background(CodonautColors.DeepTeal, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun LearningTipCard(
    hasProgress: Boolean,
    allLessonsCompleted: Boolean,
    nextAvailableLanguage: ProgrammingLanguage?,
    onOpenCourseMap: (String) -> Unit
) {
    val enabled = !allLessonsCompleted && nextAvailableLanguage != null
    val titleColor = if (enabled) CodonautColors.OnTeal else CodonautColors.EspressoBlack
    val detailColor = if (enabled) CodonautColors.OnTealSecondary else CodonautColors.MochaGray
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) CodonautColors.DeepTeal else CodonautColors.CardSurface)
            .then(if (!enabled) Modifier.border(1.dp, CodonautColors.Outline, RoundedCornerShape(14.dp)) else Modifier)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = { nextAvailableLanguage?.let { onOpenCourseMap(it.id) } }
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(29.dp).clip(CircleShape)
                .background(if (enabled) CodonautColors.WarmMist else CodonautColors.WarmMist),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "→",
                fontFamily = Rubik,
                fontSize = 16.sp.scaledAppTextSize(),
                lineHeight = 17.sp.scaledAppTextSize(),
                fontWeight = FontWeight.Bold,
                color = if (enabled) CodonautColors.EspressoBlack else CodonautColors.MochaGray,
                modifier = Modifier.offset(y = (-3).dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = 10.dp, end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = when {
                    allLessonsCompleted -> "Все уроки пройдены"
                    hasProgress -> "Пройди следующий урок"
                    else -> "Начни первый урок"
                },
                fontFamily = Rubik,
                fontSize = 11.sp.scaledAppTextSize(),
                lineHeight = 14.sp.scaledAppTextSize(),
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    allLessonsCompleted -> "Ты завершил все доступные курсы."
                    hasProgress -> "Новые уроки помогут повысить уровень."
                    else -> "Выбери курс и начни обучение."
                },
                fontFamily = Rubik,
                fontSize = 9.sp.scaledAppTextSize(),
                lineHeight = 12.sp.scaledAppTextSize(),
                color = detailColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (enabled) {
            Text(
                text = "›",
                fontFamily = Rubik,
                fontSize = 25.sp.scaledAppTextSize(),
                lineHeight = 25.sp.scaledAppTextSize(),
                fontWeight = FontWeight.Medium,
                color = CodonautColors.OnTeal
            )
        }
    }
}

private fun languageIcon(language: ProgrammingLanguage): Int = when (language) {
    ProgrammingLanguage.PYTHON -> R.drawable.python_ic
    ProgrammingLanguage.JAVASCRIPT -> R.drawable.javascript_ic
    ProgrammingLanguage.JAVA -> R.drawable.java_ic
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ProgressScreenPreview() {
    CodonautTheme {
        ProgressScreenContent(
            state = ProgressUiState(
                isLoading = false,
                languages = ProgrammingLanguage.entries.map {
                    LanguageProgressUiModel(it, 0, 6, 0)
                },
                totalLessons = 18
            ),
            onOpenCourseMap = {}
        )
    }
}
