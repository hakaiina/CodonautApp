package ru.codonaut.app.features.profile

import ru.codonaut.app.core.ui.theme.scaledAppTextSize

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.codonaut.app.R
import ru.codonaut.app.core.ui.theme.CodonautColors
import ru.codonaut.app.core.ui.theme.Rubik

// ProfileScreen показывает аватар, данные профиля, статистику и достижения

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onCreateAccount: () -> Unit,
    onManageLanguages: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var avatarDialog by remember { mutableStateOf(false) }
    var showAllAchievements by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(viewModel::selectAvatar)
    }

    if (avatarDialog) {
        AlertDialog(
            onDismissRequest = { avatarDialog = false },
            title = { Text("Аватар", fontFamily = Rubik, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    TextButton(onClick = {
                        avatarDialog = false
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Выбрать фото") }
                    if (state.avatarPath != null) {
                        TextButton(onClick = {
                            avatarDialog = false
                            viewModel.resetAvatar()
                        }) { Text("Сбросить аватар", color = CodonautColors.Error) }
                    }
                    TextButton(onClick = { avatarDialog = false }) { Text("Отмена") }
                }
            },
            confirmButton = {}
        )
    }

    if (showAllAchievements) {
        ModalBottomSheet(
            onDismissRequest = { showAllAchievements = false },
            containerColor = CodonautColors.WarmMist
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Достижения", fontFamily = Rubik, fontSize = 20.sp.scaledAppTextSize(), fontWeight = FontWeight.Bold, color = CodonautColors.EspressoBlack)
                state.achievements.forEach { achievement ->
                    AchievementDetail(achievement)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (state.isLoading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = CodonautColors.DeepTeal)
        }
        return
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Профиль", fontFamily = Rubik, fontSize = 25.sp.scaledAppTextSize(), lineHeight = 30.sp.scaledAppTextSize(), fontWeight = FontWeight.Bold, color = CodonautColors.EspressoBlack)
            Text(
                text = if (state.isGuest) {
                    "Персональный профиль\nПродолжайте учиться, чтобы становиться лучше\nСоздайте аккаунт для сохранения данных"
                } else {
                    "Ваш личный профиль\nПродолжайте последовательно изучать программирование и открывать новые достижения"
                },
                fontFamily = Rubik,
                fontSize = 11.sp.scaledAppTextSize(),
                lineHeight = 14.sp.scaledAppTextSize(),
                color = CodonautColors.MochaGray
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp))
                .background(CodonautColors.DarkCocoa).padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ProfileAvatar(
                path = state.avatarPath,
                modifier = Modifier.size(72.dp).clickable(role = Role.Button) { avatarDialog = true },
                onMissingFile = { viewModel.resetAvatar() }
            )
            Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                Text(state.displayName, fontFamily = Rubik, fontSize = 19.sp.scaledAppTextSize(), lineHeight = 23.sp.scaledAppTextSize(), fontWeight = FontWeight.Bold, color = CodonautColors.SoftCream, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Уровень ${state.level.toString().padStart(2, '0')} · ${state.totalXp} XP", fontFamily = Rubik, fontSize = 10.sp.scaledAppTextSize(), color = CodonautColors.WarmStone)
                if (state.isGuest) {
                    Text(
                        "Гостевой режим",
                        fontFamily = Rubik,
                        fontSize = 9.sp.scaledAppTextSize(),
                        color = CodonautColors.OnAmber,
                        modifier = Modifier.clip(CircleShape).background(CodonautColors.Amber)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("✦", fontFamily = Rubik, fontSize = 11.sp, color = CodonautColors.Amber)
                        Text(
                            "Каждый урок — шаг к звёздам",
                            fontFamily = Rubik,
                            fontSize = 9.sp.scaledAppTextSize(),
                            color = CodonautColors.WarmStone,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (state.isGuest) {
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                    .background(CodonautColors.DeepTeal).clickable(onClick = onCreateAccount, role = Role.Button),
                contentAlignment = Alignment.Center
            ) {
                Text("Создать аккаунт", fontFamily = Rubik, fontSize = 14.sp.scaledAppTextSize(), fontWeight = FontWeight.Bold, color = CodonautColors.OnTeal)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Достижения", modifier = Modifier.weight(1f), fontFamily = Rubik, fontSize = 16.sp.scaledAppTextSize(), fontWeight = FontWeight.Bold, color = CodonautColors.EspressoBlack)
                Text(
                    "Все", fontFamily = Rubik, fontSize = 10.sp.scaledAppTextSize(), color = CodonautColors.DeepTeal,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, CodonautColors.DeepTeal, RoundedCornerShape(12.dp))
                        .clickable(onClick = { showAllAchievements = true }, role = Role.Button)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                state.achievements.forEach { achievement ->
                    AchievementCard(achievement, Modifier.weight(1f))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Параметры", fontFamily = Rubik, fontSize = 16.sp.scaledAppTextSize(), fontWeight = FontWeight.Bold, color = CodonautColors.EspressoBlack)
            ProfileSettingRow("Изучаемые языки", R.drawable.star_profile_lang_ic, onManageLanguages)
            ProfileSettingRow("Настройки", R.drawable.settings_ic, onOpenSettings)
        }
        state.message?.let { message ->
            Text(message, fontFamily = Rubik, fontSize = 11.sp.scaledAppTextSize(), color = CodonautColors.Error, modifier = Modifier.clickable { viewModel.dismissMessage() })
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun ProfileAvatar(path: String?, modifier: Modifier = Modifier, onMissingFile: () -> Unit) {
    val context = LocalContext.current
    var failed by remember(path) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(initialValue = null, path, context.filesDir) {
        value = if (path.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val file = java.io.File(context.filesDir, path)
                if (file.isFile) BitmapFactory.decodeFile(file.absolutePath) else null
            }.getOrNull()
        }
        if (path != null && value == null) failed = true
    }
    LaunchedEffect(failed, path) { if (failed && path != null) onMissingFile() }
    Box(
        modifier = modifier.clip(CircleShape).background(CodonautColors.WarmMist)
            .border(2.dp, CodonautColors.Amber.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(bitmap!!.asImageBitmap(), contentDescription = "Изменить аватар", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
        } else {
            Image(painterResource(R.drawable.default_avatar_ic), contentDescription = "Изменить аватар", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
        }
    }
}

@Composable
private fun AchievementCard(achievement: ProfileAchievement, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(CodonautColors.CardSurface)
            .border(0.7.dp, CodonautColors.Outline.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Image(
            painter = painterResource(achievement.iconRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(52.dp).alpha(if (achievement.isEarned) 1f else 0.4f)
        )
        Text(achievement.title, fontFamily = Rubik, fontSize = 9.sp.scaledAppTextSize(), lineHeight = 11.sp.scaledAppTextSize(), fontWeight = FontWeight.Bold, color = CodonautColors.EspressoBlack, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            if (achievement.isEarned) achievement.description else "Не получено",
            fontFamily = Rubik, fontSize = 7.sp.scaledAppTextSize(), lineHeight = 9.sp.scaledAppTextSize(),
            color = if (achievement.isEarned) CodonautColors.MochaGray else CodonautColors.Outline,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AchievementDetail(achievement: ProfileAchievement) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(CodonautColors.CardSurface).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(painterResource(achievement.iconRes), null, modifier = Modifier.size(54.dp), contentScale = ContentScale.Fit)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(achievement.title, fontFamily = Rubik, fontSize = 14.sp.scaledAppTextSize(), fontWeight = FontWeight.Bold, color = CodonautColors.EspressoBlack)
            Text(achievement.description, fontFamily = Rubik, fontSize = 11.sp.scaledAppTextSize(), color = CodonautColors.MochaGray)
            Text(achievement.condition, fontFamily = Rubik, fontSize = 10.sp.scaledAppTextSize(), color = CodonautColors.MochaGray)
            Text(if (achievement.isEarned) "Получено" else "Не получено", fontFamily = Rubik, fontSize = 10.sp.scaledAppTextSize(), fontWeight = FontWeight.SemiBold, color = if (achievement.isEarned) CodonautColors.DeepTeal else CodonautColors.Outline)
        }
    }
}

@Composable
private fun ProfileSettingRow(title: String, iconRes: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(CodonautColors.CardSurface)
            .clickable(onClick = onClick, role = Role.Button).padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(27.dp).clip(CircleShape).background(CodonautColors.WarmMist), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(CodonautColors.MochaGray)
            )
        }
        Text(title, modifier = Modifier.weight(1f).padding(start = 11.dp), fontFamily = Rubik, fontSize = 11.sp.scaledAppTextSize(), fontWeight = FontWeight.SemiBold, color = CodonautColors.EspressoBlack)
        Text("›", fontFamily = Rubik, fontSize = 23.sp, lineHeight = 23.sp, color = CodonautColors.MochaGray)
    }
}
