package ru.recipe.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.json.JSONObject
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val Categories=listOf("Завтраки","Супы","Основные блюда","Салаты","Десерты","Напитки")
val Units=listOf("г","кг","мл","л","шт.","ч. л.","ст. л.")

class MainActivity: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val paper = EditorialPaper.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(paper, paper),
            navigationBarStyle = SystemBarStyle.light(paper, paper),
        )
        setContent {
            EditorialTheme { RecipeApp() }
        }
    }
}
private val russian = Locale.forLanguageTag("ru")
private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", russian)

fun dateText(raw: String): String = runCatching {
    OffsetDateTime.parse(raw).atZoneSameInstant(ZoneId.systemDefault()).format(dateFormat)
}.getOrDefault(raw)
fun ratingText(o: JSONObject): String = if (o.isNull("rating")) "Нет оценок" else "★ " + String.format(russian, "%.1f", o.optDouble("rating"))

@Composable
fun RecipeApp(vm: AppState = viewModel()) {
    val route = vm.route
    val snackbar = remember { SnackbarHostState() }
    var cancelForm by rememberSaveable { mutableStateOf(false) }
    val backAction: () -> Unit = {
        if (!vm.busy) {
            val draftIsDirty = route.kind == "form" && vm.draft?.dirty == true
            if (draftIsDirty || vm.transientDirty) cancelForm = true else vm.back()
        }
    }
    BackHandler(enabled = vm.stack.size > 1 || vm.busy, onBack = backAction)
    LaunchedEffect(route, vm.requestRevision) { vm.reload() }
    LaunchedEffect(vm.notice) {
        val message = vm.notice ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        if (vm.notice == message) vm.notice = null
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = EditorialPaper,
        topBar = { EditorialHeader(vm, backAction) },
        bottomBar = {
            val section = when (route.kind) {
                "catalog", "favorites", "groups", "profile" -> route.kind
                "recipe" -> when (vm.stack.dropLast(1).lastOrNull()?.kind) {
                    "favorites" -> "favorites"
                    "mine" -> "profile"
                    else -> "catalog"
                }
                "group" -> "groups"
                "mine" -> "profile"
                else -> null
            }
            if (section != null) EditorialNavigation(vm, section)
        },
    ) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            vm.error?.let { error ->
                FailureNotice(error, vm.busy, vm::retry)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (route.kind) {
                    "catalog", "favorites", "mine" -> CatalogScreen(vm)
                    "recipe" -> RecipeScreen(vm)
                    "reviews" -> ReviewsScreen(vm)
                    "groups" -> GroupsScreen(vm)
                    "group" -> GroupScreen(vm)
                    "members" -> MembersScreen(vm)
                    "dish" -> DishScreen(vm)
                    "attempt" -> AttemptScreen(vm)
                    "form" -> RecipeFormScreen(vm)
                    "login", "register" -> AuthScreen(vm, route.kind == "register")
                    "profile" -> ProfileScreen(vm)
                    "subscription" -> SubscriptionScreen(vm)
                    "invitations" -> InvitationsScreen(vm)
                    "connection" -> ConnectionScreen(vm)
                }
            }
            SnackbarHost(snackbar) { notice ->
                Snackbar(
                    snackbarData = notice,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(13.dp),
                    containerColor = EditorialPine,
                    contentColor = EditorialPaper,
                )
            }
        }
    }
    if (cancelForm) {
        ConfirmDialog(
            "Отменить заполнение?",
            "Несохранённые изменения будут потеряны.",
            confirm = {
                cancelForm = false
                vm.draft = null
                vm.transientDirty = false
                vm.back()
            },
            dismiss = { cancelForm = false },
            label = "Выйти без сохранения",
        )
    }
}

@Composable
private fun EditorialHeader(vm: AppState, onBack: () -> Unit) {
    val kind = vm.route.kind
    val title = when (kind) {
        "catalog" -> "Мои рецепты"
        "favorites" -> "Избранное"
        "mine" -> "Мои публикации"
        "reviews" -> "Оценки и отзывы"
        "groups" -> "Мои группы"
        "group" -> vm.data?.text("title") ?: "Группа"
        "members" -> "Участники"
        "dish" -> "История блюда"
        "attempt" -> vm.data?.optInt("number")?.let { "Попытка №$it" } ?: "Попытка"
        "form" -> when {
            (vm.draft?.dishId ?: 0) > 0 -> "Новая попытка"
            (vm.draft?.recipeId ?: 0) > 0 -> "Редактирование"
            else -> "Новый рецепт"
        }
        "profile" -> "Профиль"
        "subscription" -> "Подписка"
        "invitations" -> "Приглашения"
        "connection" -> "Подключение\nк серверу"
        else -> null
    }
    Column(Modifier.fillMaxWidth().background(EditorialPaper).statusBarsPadding()) {
        if (kind == "catalog") {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 77.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Мои рецепты", Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
                PublishRecipeButton(vm)
            }
        } else {
            if (kind !in setOf("favorites", "groups", "profile")) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (kind == "form") {
                        TextButton(onClick = onBack, enabled = !vm.busy) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Отмена")
                        }
                    } else {
                        IconButton(onClick = onBack, enabled = !vm.busy) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = EditorialPine)
                        }
                    }
                    if (kind == "recipe") RecipeFavoriteButton(vm)
                }
            }
            title?.let {
                Text(
                    it,
                    Modifier.padding(start = 18.dp, end = 18.dp, top = if (kind in setOf("favorites", "groups", "profile")) 18.dp else 2.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
        }
        if (vm.loading || vm.busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = EditorialPine, trackColor = EditorialField)
        }
    }
}

private data class EditorialTab(val kind: String, val label: String, val icon: ImageVector, val requiresLogin: Boolean = false)

private val editorialTabs = listOf(
    EditorialTab("catalog", "Каталог", Icons.Default.Menu),
    EditorialTab("favorites", "Избранное", Icons.Default.FavoriteBorder, true),
    EditorialTab("groups", "Группы", Icons.Default.Groups, true),
    EditorialTab("profile", "Профиль", Icons.Default.PersonOutline),
)

@Composable
private fun EditorialNavigation(vm: AppState, current: String) {
    Column(Modifier.fillMaxWidth().background(EditorialPaper).navigationBarsPadding()) {
        HorizontalDivider(color = EditorialRule)
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            for (tab in editorialTabs) {
                val active = current == tab.kind
                val color = if (active) EditorialRust else EditorialInk
                Column(
                    Modifier.weight(1f).heightIn(min = 64.dp).selectable(
                        selected = active,
                        enabled = !vm.busy,
                        role = Role.Tab,
                    ) {
                        val navigate = { vm.go(Route(tab.kind), true) }
                        if (tab.requiresLogin) vm.requireLogin(navigate) else navigate()
                    }.padding(horizontal = 2.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(tab.icon, null, Modifier.size(23.dp), tint = color)
                    Text(
                        tab.label,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Medium,
                        color = color,
                    )
                    if (active) {
                        Box(Modifier.width(42.dp).height(3.dp).background(EditorialRust, RoundedCornerShape(2.dp)))
                    }
                }
            }
        }
    }
}

@Composable
private fun FailureNotice(error: ApiFailure, busy: Boolean, retry: () -> Unit) {
    Surface(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth(),
        color = EditorialRedWash,
        shape = RoundedCornerShape(13.dp),
    ) {
        Row(
            Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Default.ErrorOutline, null, Modifier.size(20.dp), tint = EditorialRust)
            Column {
                Text(error.message, color = EditorialInk, style = MaterialTheme.typography.bodyMedium)
                if (error.status == 0 || error.status >= 500) {
                    TextButton(onClick = retry, enabled = !busy) { Text("Повторить") }
                }
            }
        }
    }
}
@Composable fun ContentList(modifier: Modifier = Modifier, content: LazyListScope.()->Unit) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}
@Composable fun ConfirmDialog(title:String,body:String,confirm:()->Unit,dismiss:()->Unit,label:String="Подтвердить") {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            FilledTonalButton(
                onClick = confirm,
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = EditorialRedWash, contentColor = EditorialRust),
            ) { Text(label) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Отмена") } },
        containerColor = EditorialPaper,
        shape = RoundedCornerShape(20.dp),
    )
}
@Composable fun Field(value:String,label:String,onChange:(String)->Unit,error:String?=null,enabled:Boolean=true,multiline:Boolean=false,numeric:Boolean=false,password:Boolean=false) {
    var showPassword by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = !multiline,
        minLines = if (multiline) 2 else 1,
        maxLines = if (multiline) 6 else 1,
        isError = error != null,
        supportingText = if (error != null) ({ Text(error) }) else null,
        visualTransformation = if (password && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (password) {
            {
                IconButton(onClick = { showPassword = !showPassword }, enabled = enabled) {
                    Icon(
                        if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        if (showPassword) "Скрыть пароль" else "Показать пароль",
                    )
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = when {
                password -> KeyboardType.Password
                numeric -> KeyboardType.Decimal
                else -> KeyboardType.Text
            },
        ),
        shape = RoundedCornerShape(11.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = EditorialRaised,
            unfocusedContainerColor = EditorialRaised,
            disabledContainerColor = EditorialField,
            errorContainerColor = EditorialRaised,
        ),
    )
}
