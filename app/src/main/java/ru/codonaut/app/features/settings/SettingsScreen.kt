package ru.codonaut.app.features.settings

import ru.codonaut.app.core.ui.theme.scaledAppTextSize

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collect
import ru.codonaut.app.R
import ru.codonaut.app.core.ui.theme.CodonautColors
import ru.codonaut.app.core.ui.theme.Rubik
import ru.codonaut.app.data.local.preferences.AppThemeMode
import ru.codonaut.app.data.local.preferences.LessonTextSize
import ru.codonaut.app.domain.model.ProgrammingLanguage

// SettingsScreen показывает настройки темы, размера текста, языков и аккаунта

private enum class SettingsDialog { LANGUAGES, TEXT_SIZE, THEME, ABOUT, ACCOUNT, LOCAL_DATA, SIGN_OUT }
private const val REGISTER_ANNOTATION = "register"

@Composable
fun SettingsScreen(
    onCreateAccount: () -> Unit,
    onSignIn: () -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    var draftLanguages by remember { mutableStateOf(emptySet<String>()) }
    var draftTextSize by remember { mutableStateOf(LessonTextSize.MEDIUM) }
    val context = LocalContext.current

    LaunchedEffect(viewModel) { viewModel.events.collect { if (it is SettingsEvent.SignedOut) onSignedOut() } }

    Column(
        modifier = modifier.fillMaxSize().background(CodonautColors.WarmMist)
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Настройки", fontFamily = Rubik, fontSize = 27.sp.scaledAppTextSize(), lineHeight = 32.sp.scaledAppTextSize(),
            fontWeight = FontWeight.Bold, color = CodonautColors.EspressoBlack,
            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp))

        SettingsGroup("Обучение") {
            SettingsCard("Изучаемые языки", state.selectedLanguages.toLanguageNames(), icon = "python") { draftLanguages = state.selectedLanguages; dialog = SettingsDialog.LANGUAGES }
        }
        SettingsGroup("Интерфейс") {
            SettingsCard("Размер текста", state.textSize.label, icon = "Aa") { draftTextSize = state.textSize; dialog = SettingsDialog.TEXT_SIZE }
            SettingsCard("Тема оформления", state.themeMode.label, icon = "◐") { dialog = SettingsDialog.THEME }
            SettingsCard("Подтверждение выхода", "Спрашивать при выходе из урока", icon = "logout", trailing = {
                Switch(checked = state.confirmLessonExit, onCheckedChange = viewModel::setConfirmLessonExit,
                    colors = SwitchDefaults.colors(checkedThumbColor = CodonautColors.OnTeal, checkedTrackColor = CodonautColors.DeepTeal))
            }, onClick = { viewModel.setConfirmLessonExit(!state.confirmLessonExit) })
        }
        SettingsGroup("О приложении") {
            SettingsCard("Codonaut", "Версия и лицензии", icon = "i") { dialog = SettingsDialog.ABOUT }
        }
        SettingsGroup("Аккаунт") {
            SettingsCard(
                if (state.isGuest == true) "Гостевой режим" else "Мой аккаунт",
                if (state.isGuest == true) "Данные хранятся на этом устройстве" else state.email ?: "Учётная запись Codonaut",
                icon = null
            ) { dialog = SettingsDialog.ACCOUNT }
            SettingsCard("Локальные данные", "Управление прогрессом на устройстве", icon = null, outlined = true) { dialog = SettingsDialog.LOCAL_DATA }
        }

        if (state.isGuest == false) {
            OutlinedButton(
                onClick = { dialog = SettingsDialog.SIGN_OUT }, enabled = !state.isSigningOut,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, CodonautColors.Error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CodonautColors.Error)
            ) { Text(if (state.isSigningOut) "Выходим…" else "Выйти из аккаунта", fontFamily = Rubik, fontWeight = FontWeight.SemiBold) }
        } else if (state.isGuest == true) {
            GuestRegistrationHint(onCreateAccount, Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 20.dp))
        }
        state.errorMessage?.let { Text(it, fontFamily = Rubik, color = CodonautColors.Error, fontSize = 12.sp.scaledAppTextSize()) }
        Spacer(Modifier.height(8.dp))
    }

    when (dialog) {
        SettingsDialog.LANGUAGES -> SettingsDialogFrame("Изучаемые языки", onDismiss = { dialog = null }, confirmLabel = "Сохранить", confirmEnabled = draftLanguages.isNotEmpty(), onConfirm = { viewModel.saveLanguages(draftLanguages); dialog = null }) {
            ProgrammingLanguage.entries.forEach { language ->
                Row(Modifier.fillMaxWidth().clickable { draftLanguages = draftLanguages.toMutableSet().also { if (!it.add(language.id)) it.remove(language.id) } }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = language.id in draftLanguages, onCheckedChange = { checked -> draftLanguages = draftLanguages.toMutableSet().also { if (checked) it.add(language.id) else it.remove(language.id) } }, colors = CheckboxDefaults.colors(checkedColor = CodonautColors.DeepTeal))
                    Text(language.displayName, fontFamily = Rubik, color = CodonautColors.CardText)
                }
            }
            if (draftLanguages.isEmpty()) Text("Выбери хотя бы один язык", fontFamily = Rubik, fontSize = 12.sp.scaledAppTextSize(), color = CodonautColors.Error)
        }
        SettingsDialog.TEXT_SIZE -> SettingsDialogFrame("Размер текста", onDismiss = { dialog = null }, confirmLabel = "Применить", onConfirm = { viewModel.setTextSize(draftTextSize); dialog = null }) {
            LessonTextSize.entries.forEach { size ->
                Row(Modifier.fillMaxWidth().clickable { draftTextSize = size }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = draftTextSize == size, onClick = { draftTextSize = size }, colors = RadioButtonDefaults.colors(selectedColor = CodonautColors.DeepTeal))
                    Text(size.label, fontFamily = Rubik, color = CodonautColors.CardText)
                }
            }
        }
        SettingsDialog.THEME -> SettingsDialogFrame("Тема оформления", onDismiss = { dialog = null }, confirmLabel = "Готово", onConfirm = { dialog = null }) {
            AppThemeMode.entries.forEach { mode ->
                Row(
                    Modifier.fillMaxWidth().clickable { viewModel.setThemeMode(mode) }.padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = state.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        colors = RadioButtonDefaults.colors(selectedColor = CodonautColors.DeepTeal)
                    )
                    Text(mode.label, fontFamily = Rubik, color = CodonautColors.CardText)
                }
            }
        }
        SettingsDialog.ABOUT -> SettingsDialogFrame("Codonaut", onDismiss = { dialog = null }, confirmLabel = "Закрыть", onConfirm = { dialog = null }) {
            val version = remember(context) { installedVersion(context) }
            Text("Codonaut помогает изучать программирование и сохраняет учебные результаты на устройстве.", fontFamily = Rubik, color = CodonautColors.CardText, fontSize = 13.sp.scaledAppTextSize())
            Text("Версия $version", fontFamily = Rubik, color = CodonautColors.MochaGray, fontSize = 12.sp.scaledAppTextSize())
            Text("Список сторонних лицензий ещё не подготовлен.", fontFamily = Rubik, color = CodonautColors.MochaGray, fontSize = 12.sp.scaledAppTextSize())
        }
        SettingsDialog.ACCOUNT -> SettingsDialogFrame(if (state.isGuest == true) "Гостевой режим" else "Мой аккаунт", onDismiss = { dialog = null }, confirmLabel = if (state.isGuest == true) "Создать аккаунт" else "Закрыть", cancelLabel = if (state.isGuest == true) null else "Отмена", onConfirm = { dialog = null; if (state.isGuest == true) onCreateAccount() }) {
            Text(if (state.isGuest == true) "Данные и результаты обучения сохраняются локально на этом устройстве. Создай аккаунт, чтобы привязать к нему текущий профиль." else "Аккаунт подключён к Codonaut.${state.email?.let { "\n$it" } ?: ""}", fontFamily = Rubik, fontSize = 13.sp.scaledAppTextSize(), color = CodonautColors.CardText)
            if (state.isGuest == true) Text("Уже есть аккаунт? Войти", fontFamily = Rubik, fontSize = 12.sp.scaledAppTextSize(), fontWeight = FontWeight.SemiBold, color = CodonautColors.DeepTeal,
                modifier = Modifier.fillMaxWidth().clickable { dialog = null; onSignIn() }.padding(vertical = 8.dp), textAlign = TextAlign.Center)
        }
        SettingsDialog.LOCAL_DATA -> SettingsDialogFrame("Локальные данные", onDismiss = { dialog = null }, confirmLabel = "Понятно", onConfirm = { dialog = null }) {
            Text("Учебный прогресс сохраняется локально и относится к текущему профилю. Обучение доступно без постоянного подключения к интернету.", fontFamily = Rubik, fontSize = 13.sp.scaledAppTextSize(), color = CodonautColors.CardText)
        }
        SettingsDialog.SIGN_OUT -> SettingsDialogFrame("Выйти из аккаунта?", onDismiss = { dialog = null }, confirmLabel = "Выйти", onConfirm = { dialog = null; viewModel.signOut() }, cancelLabel = "Отмена") {
            Text("Ты сможешь войти снова. Локальные данные не будут удалены.", fontFamily = Rubik, fontSize = 13.sp.scaledAppTextSize(), color = CodonautColors.CardText)
        }
        null -> Unit
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, fontFamily = Rubik, fontSize = 12.sp.scaledAppTextSize(), fontWeight = FontWeight.Bold, color = CodonautColors.MochaGray, modifier = Modifier.padding(top = 7.dp, bottom = 2.dp))
        content()
    }
}

@Composable
private fun SettingsCard(title: String, subtitle: String, icon: String?, outlined: Boolean = false, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
            .then(if (outlined) Modifier.border(1.dp, CodonautColors.Outline, RoundedCornerShape(17.dp)) else Modifier.background(CodonautColors.CardSurface))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon == "python") {
            Image(painter = androidx.compose.ui.res.painterResource(R.drawable.python_ic), contentDescription = null, modifier = Modifier.size(34.dp))
            Spacer(Modifier.width(12.dp))
        } else if (icon != null) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(if (icon == "i") CodonautColors.DarkCocoa else CodonautColors.WarmMist), contentAlignment = Alignment.Center) {
                if (icon == "logout") Image(
                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_door_open),
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(CodonautColors.CardText),
                    modifier = Modifier.size(20.dp)
                )
                else Text(icon, fontFamily = Rubik, fontWeight = FontWeight.Bold, fontSize = if (icon.length > 1) 12.sp else 17.sp, color = if (icon == "i") CodonautColors.SoftCream else CodonautColors.CardText)
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontFamily = Rubik, fontWeight = FontWeight.SemiBold, fontSize = 13.sp.scaledAppTextSize(), color = CodonautColors.EspressoBlack)
            Text(subtitle, fontFamily = Rubik, fontWeight = FontWeight.Medium, fontSize = 10.sp.scaledAppTextSize(), lineHeight = 14.sp.scaledAppTextSize(), color = CodonautColors.MochaGray)
        }
        if (trailing != null) trailing() else Text("›", fontSize = 24.sp, lineHeight = 24.sp, color = CodonautColors.MochaGray, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun GuestRegistrationHint(onCreateAccount: () -> Unit, modifier: Modifier = Modifier) {
    val text = buildAnnotatedString {
        append("Для гостя: ")
        pushStringAnnotation(REGISTER_ANNOTATION, "register")
        withStyle(SpanStyle(color = CodonautColors.DeepTeal, fontWeight = FontWeight.SemiBold)) { append("создать аккаунт") }
        pop()
        append(" • сохранить прогресс")
    }
    androidx.compose.foundation.text.ClickableText(
        text = text,
        style = androidx.compose.ui.text.TextStyle(fontFamily = Rubik, fontSize = 11.sp.scaledAppTextSize(), lineHeight = 16.sp.scaledAppTextSize(), color = CodonautColors.MochaGray, textAlign = TextAlign.Center),
        modifier = modifier,
        onClick = { offset -> if (text.getStringAnnotations(REGISTER_ANNOTATION, offset, offset).isNotEmpty()) onCreateAccount() }
    )
}

@Composable
private fun SettingsDialogFrame(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit,
    cancelLabel: String? = "Отмена",
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CodonautColors.CardSurface,
        shape = RoundedCornerShape(20.dp),
        title = { Text(title, fontFamily = Rubik, fontWeight = FontWeight.Bold, fontSize = 18.sp.scaledAppTextSize(), color = CodonautColors.EspressoBlack) },
        text = {
            Column(
                Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content
            )
        },
        confirmButton = { TextButton(onClick = onConfirm, enabled = confirmEnabled) { Text(confirmLabel, fontFamily = Rubik, color = CodonautColors.DeepTeal) } },
        dismissButton = { if (cancelLabel != null) TextButton(onClick = onDismiss) { Text(cancelLabel, fontFamily = Rubik, color = CodonautColors.MochaGray) } }
    )
}

private fun Set<String>.toLanguageNames(): String = ProgrammingLanguage.entries.filter { it.id in this }.joinToString(", ") { it.displayName }.ifBlank { "Выбери язык" }

@Suppress("DEPRECATION")
private fun installedVersion(context: android.content.Context): String = runCatching {
    val info = if (Build.VERSION.SDK_INT >= 33) {
        context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
    } else {
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    info.versionName ?: "не указана"
}.getOrDefault("не удалось определить")
