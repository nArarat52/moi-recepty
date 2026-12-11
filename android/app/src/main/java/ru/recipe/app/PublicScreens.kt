package ru.recipe.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONObject

private val RecipeCardShape = RoundedCornerShape(14.dp)
private val PublicButtonShape = RoundedCornerShape(16.dp)
private const val SearchLengthError = "Не более 100 символов"

private fun searchError(value: String): String? {
    val normalized = value.trim()
    return SearchLengthError.takeIf { normalized.codePointCount(0, normalized.length) > 100 }
}

@Composable
fun PublishRecipeButton(vm: AppState) {
    Button(
        onClick = { vm.requireLogin { vm.openForm() } },
        enabled = !vm.busy,
        shape = PublicButtonShape,
        contentPadding = PaddingValues(horizontal = 12.dp),
        modifier = Modifier.heightIn(min = 48.dp).semantics {
            text = AnnotatedString("+ Опубликовать рецепт")
        },
    ) {
        Icon(Icons.Default.Add, null, Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text("Рецепт", maxLines = 1)
    }
}

@Composable
fun RecipeFavoriteButton(vm: AppState) {
    val recipe = vm.data ?: return
    val favorite = recipe.optBoolean("favorite")
    IconButton(
        onClick = {
            vm.requireLogin {
                vm.task {
                    val path = "/recipes/" + recipe.getLong("id") + "/favorite"
                    vm.api.call(path, if (favorite) "DELETE" else "PUT")
                    vm.refresh()
                }
            }
        },
        enabled = !vm.busy && !vm.loading,
        modifier = Modifier.semantics {
            stateDescription = if (favorite) "В избранном" else "Не добавлен в избранное"
        },
    ) {
        Icon(
            if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = "Сохранить в избранное",
            tint = if (favorite) EditorialRust else EditorialPine,
        )
    }
}

@Composable
fun CatalogScreen(vm: AppState) {
    val catalog = vm.route.kind == "catalog"
    val mine = vm.route.kind == "mine"
    val favorites = vm.route.kind == "favorites"
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable(vm.route.kind) { mutableStateOf(vm.query) }
    var ingredient by rememberSaveable(vm.route.kind) { mutableStateOf(vm.ingredient) }
    LaunchedEffect(catalog, search, ingredient) {
        val name = search.trim()
        val ingredientName = ingredient.trim()
        if (catalog && searchError(name) == null && searchError(ingredientName) == null &&
            (name != vm.query || ingredientName != vm.ingredient)) {
            delay(350)
            vm.query = name
            vm.ingredient = ingredientName
            vm.refresh()
        }
    }
    val resetFilters = {
        search = ""
        ingredient = ""
        vm.resetFilters()
    }
    val first = vm.entries.firstOrNull()
    val lead = first?.takeIf { !mine && hasRecipePhoto(it) && (!catalog || vm.maxMinutes != 15) }
    val remaining = if (lead == null) vm.entries else vm.entries.drop(1)
    val pair = remaining.take(2)
    val showPair = catalog && lead != null && vm.maxMinutes == 0 &&
        vm.query.isBlank() && vm.ingredient.isBlank() && vm.category.isBlank() && pair.size == 2 && pair.all(::hasRecipePhoto)
    val filtered = vm.maxMinutes > 0 || search.isNotBlank() || ingredient.isNotBlank() || vm.category.isNotBlank()
    val empty = vm.entries.isEmpty() && vm.data != null && !vm.loading && vm.error == null

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("catalog-results"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (catalog) {
            item { CatalogControls(vm, search, { search = it }, ingredient, { ingredient = it }) { showFilters = true } }
            if (filtered && !empty) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (vm.maxMinutes > 0) {
                            EditorialFilterChip("До " + vm.maxMinutes + " мин", true, !vm.busy) { showFilters = true }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        TextButton(onClick = resetFilters, enabled = !vm.busy) { Text("Сбросить фильтры") }
                    }
                }
            }
        }
        if (favorites && vm.entries.isNotEmpty()) {
            item { Text(recipeCountLabel(vm.total), color = EditorialMuted, style = MaterialTheme.typography.bodySmall) }
        }
        if (mine) {
            item { PublicAction("Новый рецепт", !vm.busy) { vm.openForm() } }
        }
        if (empty) {
            item {
                when {
                    favorites -> PublicEmpty(
                        Icons.Default.FavoriteBorder, "В избранном пока нет рецептов",
                        "Нажмите сердце на странице рецепта, чтобы сохранить его здесь.",
                        "Перейти в каталог",
                    ) { vm.go(Route("catalog"), true) }
                    mine -> PublicEmpty(
                        Icons.Default.MenuBook, "У вас пока нет публикаций",
                        "Опубликуйте рецепт, чтобы он появился в каталоге.",
                    )
                    else -> PublicEmpty(
                        Icons.Default.Search, "Рецепты не найдены. Измените запрос или фильтры",
                        null,
                        if (filtered) "Сбросить фильтры" else null,
                        resetFilters,
                    )
                }
            }
        }
        if (lead != null) item(key = lead.getLong("id")) { LeadRecipe(vm, lead) }
        if (showPair) {
            item(key = "recipe-photo-pair") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { recipe -> CompactRecipe(vm, recipe, Modifier.weight(1f)) }
                }
            }
        }
        items(if (showPair) remaining.drop(2) else remaining, key = { it.getLong("id") }) { recipe ->
            RecipeListRow(vm, recipe, editable = mine)
        }
        if (vm.hasMore && vm.entries.isNotEmpty()) {
            item {
                PublicAction("Загрузить ещё", !vm.loading && !vm.busy, outlined = true) {
                    vm.reload(true)
                }
            }
        }
    }
    if (showFilters) TimeFilterSheet(vm.maxMinutes, { showFilters = false }) { selected ->
        if (vm.maxMinutes != selected) {
            vm.maxMinutes = selected
            vm.refresh()
        }
        showFilters = false
    }
}

private fun recipeCountLabel(count: Int): String {
    val unit = when {
        count % 100 in 11..14 -> "сохранённых рецептов"
        count % 10 == 1 -> "сохранённый рецепт"
        count % 10 in 2..4 -> "сохранённых рецепта"
        else -> "сохранённых рецептов"
    }
    return "$count $unit"
}

@Composable
private fun CatalogControls(
    vm: AppState,
    search: String,
    onSearch: (String) -> Unit,
    ingredient: String,
    onIngredient: (String) -> Unit,
    openFilters: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = onSearch,
                isError = searchError(search) != null,
                supportingText = searchError(search)?.let { message -> { Text(message) } },
                modifier = Modifier.weight(1f).semantics { text = AnnotatedString("Поиск по названию") },
                placeholder = { Text("Поиск по названию", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(20.dp), tint = EditorialMuted) },
                trailingIcon = if (search.isBlank()) null else {
                    { IconButton(onClick = { onSearch("") }) { Icon(Icons.Default.Close, "Очистить поиск") } }
                },
                singleLine = true,
                shape = RoundedCornerShape(11.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = EditorialField,
                    unfocusedContainerColor = EditorialField,
                    unfocusedBorderColor = EditorialBorder,
                ),
            )
            FilledTonalIconButton(
                onClick = openFilters,
                enabled = !vm.busy,
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(11.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (vm.maxMinutes > 0) EditorialPine else EditorialSoft,
                    contentColor = if (vm.maxMinutes > 0) EditorialPaper else EditorialPine,
                ),
            ) { Icon(Icons.Default.FilterAlt, "Фильтр по времени", Modifier.size(22.dp)) }
        }
        Field(ingredient, "Поиск по ингредиенту", onIngredient, error = searchError(ingredient), enabled = !vm.busy)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            (listOf("" to "Все") + Categories.map { it to it }).forEach { (category, name) ->
                EditorialFilterChip(name, vm.category == category, !vm.busy) {
                    if (vm.category != category) {
                        vm.category = category
                        vm.refresh()
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialFilterChip(text: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, enabled = enabled,
        label = { Text(text, maxLines = 1) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            labelColor = EditorialInk, selectedContainerColor = EditorialPine, selectedLabelColor = EditorialPaper,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled, selected = selected, borderColor = EditorialBorder,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeFilterSheet(current: Int, dismiss: () -> Unit, apply: (Int) -> Unit) {
    var selection by rememberSaveable(current) { mutableIntStateOf(current) }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = EditorialPaper) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
        ) {
            PublicHeading("Время приготовления")
            Column(Modifier.selectableGroup()) {
                listOf(0, 15, 30, 60).forEach { minutes ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                            selected = selection == minutes,
                            onClick = { selection = minutes },
                            role = Role.RadioButton,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selection == minutes, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(if (minutes == 0) "Любое время" else "До $minutes минут")
                    }
                    HorizontalDivider(color = EditorialRule)
                }
            }
            Spacer(Modifier.height(16.dp))
            PublicAction("Применить", true) { apply(selection) }
        }
    }
}

private fun demoPhoto(recipe: JSONObject, detail: Boolean = false): Int? {
    if (!BuildConfig.DEBUG) return null
    // The clean demo seed inserts these three fixtures first. A user's uploaded image always wins.
    return when (recipe.optLong("id")) {
        1L -> if (recipe.text("title") == "Чечевичный суп" && recipe.text("author_name") == "Анна") {
            if (detail) R.drawable.editorial_lentil_soup_detail else R.drawable.editorial_lentil_soup_catalog
        } else null
        2L -> R.drawable.editorial_vegetable_salad.takeIf {
            recipe.text("title") == "Овощной салат" && recipe.text("author_name") == "Михаил"
        }
        3L -> R.drawable.editorial_syrniki.takeIf {
            recipe.text("title") == "Сырники" && recipe.text("author_name") == "Ольга"
        }
        else -> null
    }
}

private fun hasRecipePhoto(recipe: JSONObject): Boolean =
    recipe.text("image_id").isNotEmpty() || demoPhoto(recipe) != null

@Composable
private fun RecipePhoto(vm: AppState, recipe: JSONObject, modifier: Modifier, detail: Boolean = false) {
    val imageId = recipe.text("image_id")
    val fallback = demoPhoto(recipe, detail)
    when {
        imageId.isNotEmpty() -> RemotePhoto(vm, imageId, modifier = modifier, contentDescription = null)
        fallback != null -> Image(painterResource(fallback), null, modifier, contentScale = ContentScale.Crop)
    }
}

@Composable
private fun LeadRecipe(vm: AppState, recipe: JSONObject) {
    Surface(
        onClick = { vm.go(Route("recipe", recipe.getLong("id"))) }, enabled = !vm.busy,
        modifier = Modifier.fillMaxWidth(), shape = RecipeCardShape,
        border = BorderStroke(1.dp, EditorialRule), color = EditorialPaper,
    ) {
        Column {
            RecipePhoto(vm, recipe, Modifier.fillMaxWidth().aspectRatio(1.55f))
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                PublicHeading(recipe.text("title"))
                Row(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        recipe.optInt("minutes").toString() + " мин · " + recipe.text("category"),
                        Modifier.weight(1f).padding(end = 8.dp),
                        color = EditorialMuted, style = MaterialTheme.typography.bodySmall,
                    )
                    Rating(recipe)
                }
            }
        }
    }
}

@Composable
private fun CompactRecipe(vm: AppState, recipe: JSONObject, modifier: Modifier) {
    Surface(
        onClick = { vm.go(Route("recipe", recipe.getLong("id"))) }, enabled = !vm.busy,
        modifier = modifier, shape = RecipeCardShape,
        border = BorderStroke(1.dp, EditorialRule), color = EditorialPaper,
    ) {
        Column {
            RecipePhoto(vm, recipe, Modifier.fillMaxWidth().aspectRatio(1.42f))
            Column(Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
                Text(
                    recipe.text("title"), fontSize = 16.sp, lineHeight = 21.sp,
                    fontFamily = EditorialSerif, fontWeight = FontWeight.Bold,
                )
                Text(recipe.optInt("minutes").toString() + " мин", color = EditorialMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun RecipeListRow(vm: AppState, recipe: JSONObject, editable: Boolean) {
    val recipeId = recipe.getLong("id")
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 82.dp)
                .clickable(enabled = !vm.busy) { vm.go(Route("recipe", recipeId)) }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasRecipePhoto(recipe)) RecipePhoto(vm, recipe, Modifier.size(78.dp, 68.dp).clip(RoundedCornerShape(9.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(recipe.text("title"), fontFamily = EditorialSerif, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp)
                Text(
                    recipe.optInt("minutes").toString() + " мин · " + recipe.text("category") + " · " + ratingText(recipe),
                    color = EditorialMuted, style = MaterialTheme.typography.bodySmall,
                )
                Text("Автор: " + recipe.text("author_name"), color = EditorialMuted, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp), tint = EditorialPine)
        }
        if (editable) TextButton(
            onClick = {
                vm.task {
                    val fullRecipe = JSONObject(vm.api.call("/recipes/$recipeId"))
                    vm.draft = RecipeDraft(fullRecipe)
                    vm.complete(Route("form"))
                }
            },
            enabled = !vm.busy,
        ) { Text("Редактировать") }
        HorizontalDivider(color = EditorialRule)
    }
}

@Composable
private fun Rating(recipe: JSONObject) {
    if (recipe.isNull("rating")) {
        Text("Нет оценок", color = EditorialMuted, style = MaterialTheme.typography.bodySmall)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Star, null, Modifier.size(16.dp), tint = EditorialRust)
            Text(ratingText(recipe).removePrefix("★ "), color = EditorialMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}
@Composable
fun RecipeBody(vm: AppState, r: JSONObject, showHeader: Boolean = true) {
    if (showHeader) {
        if (hasRecipePhoto(r)) RecipePhoto(vm, r, Modifier.fillMaxWidth().height(164.dp), detail = true)
        RecipeFacts(r, showRating = false)
        r.text("description").takeIf(String::isNotEmpty)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PublicHeading("Ингредиенты")
        r.objects("ingredients").forEach { ingredient ->
            val number = ingredient.optDouble("amount")
            val amount = if (number % 1 == 0.0) number.toInt().toString() else number.toString().replace('.', ',')
            val name = ingredient.text("name")
            val qty = "$amount " + ingredient.text("unit")
            Row(
                Modifier.fillMaxWidth().heightIn(min = 33.dp)
                    .clearAndSetSemantics { text = AnnotatedString("$name — $qty") },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(name, Modifier.weight(1f), lineHeight = 21.sp)
                Text(qty, color = EditorialMuted, textAlign = TextAlign.End)
            }
            HorizontalDivider(color = EditorialRule)
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PublicHeading("Приготовление")
        r.strings("steps").forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    (index + 1).toString() + ".", Modifier.widthIn(min = 20.dp), color = EditorialRust,
                    fontWeight = FontWeight.Bold, lineHeight = 22.sp,
                )
                Text(step, Modifier.weight(1f), fontSize = 15.sp, lineHeight = 22.sp)
            }
        }
    }
}

@Composable
private fun RecipeFacts(recipe: JSONObject, showRating: Boolean) {
    val servings = recipe.optInt("servings")
    val servingWord = when {
        servings % 100 in 11..14 -> "порций"
        servings % 10 == 1 -> "порция"
        servings % 10 in 2..4 -> "порции"
        else -> "порций"
    }
    Row(
        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Fact(Icons.Default.Schedule, recipe.optInt("minutes").toString() + " мин")
        FactDivider()
        Fact(Icons.Default.Restaurant, "$servings $servingWord")
        if (showRating) {
            FactDivider()
            Rating(recipe)
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = EditorialPine)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun FactDivider() {
    Box(Modifier.width(1.dp).height(18.dp).background(EditorialBorder))
}

@Composable
fun RecipeScreen(vm: AppState) {
    val recipe = vm.data ?: return
    LazyColumn(
        Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        if (hasRecipePhoto(recipe)) item {
            RecipePhoto(vm, recipe, Modifier.fillMaxWidth().aspectRatio(1.72f), detail = true)
        }
        item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    recipe.text("title"), Modifier.fillMaxWidth(0.94f), color = EditorialInk,
                    fontFamily = EditorialSerif, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp,
                )
                Text(
                    "Автор: " + recipe.text("author_name") + " · " + recipe.text("category"),
                    color = EditorialMuted, fontSize = 14.sp,
                )
                RecipeFacts(recipe, showRating = true)
                recipe.text("description").takeIf(String::isNotEmpty)?.let {
                    Text(it, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                RecipeBody(vm, recipe, showHeader = false)
            }
        }
        item {
            Box(Modifier.padding(horizontal = 18.dp)) {
                PublicAction("Оценки и отзывы", !vm.busy) { vm.go(Route("reviews", recipe.getLong("id"))) }
            }
        }
        if (vm.user?.optLong("id") == recipe.optLong("author_id")) item {
            Box(Modifier.padding(horizontal = 18.dp)) {
                PublicAction("Редактировать рецепт", !vm.busy, outlined = true) { vm.openForm(recipe) }
            }
        }
    }
}

@Composable
private fun PublicHeading(label: String) {
    Text(
        label, color = EditorialInk, fontFamily = EditorialSerif, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 29.sp,
    )
}

@Composable
private fun PublicAction(label: String, enabled: Boolean, outlined: Boolean = false, onClick: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    if (outlined) {
        OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier, shape = PublicButtonShape) {
            Text(label, textAlign = TextAlign.Center)
        }
    } else {
        Button(onClick = onClick, enabled = enabled, modifier = modifier, shape = PublicButtonShape) {
            Text(label, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PublicEmpty(
    icon: ImageVector,
    title: String,
    message: String?,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 56.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PublicBadge(icon)
        Text(
            title, textAlign = TextAlign.Center, fontFamily = EditorialSerif,
            fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp,
        )
        if (message != null) {
            Text(message, color = EditorialMuted, textAlign = TextAlign.Center, fontSize = 15.sp, lineHeight = 22.sp)
        }
        if (actionLabel != null) PublicAction(actionLabel, true, onClick = onAction)
    }
}

@Composable
private fun PublicBadge(icon: ImageVector, danger: Boolean = false) {
    Surface(
        color = if (danger) EditorialRedWash else EditorialGreenWash,
        shape = RoundedCornerShape(11.dp), modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = if (danger) EditorialRust else EditorialPine)
        }
    }
}
@Composable fun AuthScreen(vm:AppState,register:Boolean) {
    var login by rememberSaveable(register) { mutableStateOf("") }
    var name by rememberSaveable(register) { mutableStateOf("") }
    var password by remember(register) { mutableStateOf("") }
    var fields by remember { mutableStateOf<Map<String,String>>(emptyMap()) }
    val errors=fields+(vm.error?.fields ?: emptyMap())
    LaunchedEffect(login,name,password) { vm.transientDirty=login.isNotEmpty()||name.isNotEmpty()||password.isNotEmpty() }
    ContentList {
        item {
            AccountPhoto(3f)
            Spacer(Modifier.height(14.dp))
            Text(
                if (register) "Регистрация" else "Вход",
                color = EditorialInk, fontFamily = EditorialSerif, fontWeight = FontWeight.Bold,
                fontSize = 29.sp, lineHeight = 36.sp,
            )
        }
        item { Field(login,"Логин",{login=it},errors["login"],!vm.busy) }
        if(register)item { Field(name,"Имя",{name=it},errors["name"],!vm.busy) }
        item { Field(password,"Пароль",{password=it},errors["password"],!vm.busy,password=true) }
        item {
            PublicAction(if(register)"Зарегистрироваться" else "Войти",!vm.busy) {
                val f=mutableMapOf<String,String>()
                if(register&&!Regex("^[a-zA-Z0-9_]{3,30}$").matches(login.trim()))f["login"]="3–30 латинских букв, цифр или _"
                if(!register&&login.isBlank())f["login"]="Введите логин"
                if(register&&name.trim().length !in 2..50)f["name"]="Имя: от 2 до 50 символов"
                if(register&&password.length !in 8..64)f["password"]="Пароль: от 8 до 64 символов"
                if(!register&&password.isEmpty())f["password"]="Введите пароль"
                fields=f
                if(f.isEmpty())vm.task {
                    val body=json("login" to login.trim(),"password" to password)
                    if(register)body.put("name",name.trim())
                    val result=JSONObject(vm.api.call(if(register)"/auth/register" else "/auth/login","POST",body))
                    password="";vm.authenticated(result)
                }
            }
        }
        item {
            PublicAction(if (register) "У меня уже есть аккаунт" else "Создать аккаунт", !vm.busy, outlined = true) {
                vm.go(Route(if (register) "login" else "register"))
            }
        }
        item {
            AccountRow("Продолжить как гость", Icons.Default.PersonOutline, !vm.busy) {
                vm.go(Route("catalog"), true)
            }
            AccountRow("Настроить подключение", Icons.Default.Wifi, !vm.busy) { vm.go(Route("connection")) }
        }
    }
}

@Composable
private fun AccountPhoto(ratio: Float) {
    Image(
        painter = painterResource(R.drawable.editorial_lentil_soup_detail),
        contentDescription = null,
        modifier = Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(13.dp)),
        contentScale = ContentScale.Crop,
    )
}

@Composable
private fun AccountRow(
    title: String,
    icon: ImageVector,
    enabled: Boolean,
    supporting: String? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 63.dp).clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PublicBadge(icon, danger)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title, fontWeight = FontWeight.Medium,
                color = if (danger) EditorialRust else EditorialInk, fontSize = 14.sp,
            )
            supporting?.let { Text(it, color = EditorialMuted, fontSize = 13.sp, lineHeight = 19.sp) }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp),
            tint = if (danger) EditorialRust else EditorialPine,
        )
    }
    HorizontalDivider(color = EditorialRule)
}

@Composable
fun ProfileScreen(vm: AppState) {
    val user = vm.user
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    ContentList {
        if (user == null) {
            item {
                AccountPhoto(2f)
                Spacer(Modifier.height(16.dp))
                PublicHeading("Войдите в аккаунт")
                Spacer(Modifier.height(5.dp))
                Text(
                    "Сохраняйте рецепты, публикуйте свои блюда и участвуйте в приватных группах.",
                    fontSize = 15.sp, lineHeight = 22.sp,
                )
            }
            item { PublicAction("Войти", !vm.busy) { vm.go(Route("login")) } }
            item { PublicAction("Создать аккаунт", !vm.busy, outlined = true) { vm.go(Route("register")) } }
            item { AccountRow("Подключение к серверу", Icons.Default.Wifi, !vm.busy) { vm.go(Route("connection")) } }
        } else {
            item {
                Surface(color = EditorialSoft, modifier = Modifier.fillMaxWidth(), shape = RecipeCardShape) {
                    Row(
                        Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(Modifier.size(64.dp).background(EditorialPine, CircleShape), contentAlignment = Alignment.Center) {
                            Text(
                                user.text("name").trim().take(1).uppercase().ifEmpty { "?" },
                                color = EditorialPaper, fontFamily = EditorialSerif,
                                fontWeight = FontWeight.Bold, fontSize = 26.sp,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            PublicHeading(user.text("name"))
                            Text("@" + user.text("login"), color = EditorialMuted, fontSize = 13.sp)
                        }
                    }
                }
            }
            item {
                AccountRow("Мои публикации", Icons.Default.ListAlt, !vm.busy) { vm.go(Route("mine")) }
                AccountRow("Приглашения", Icons.Default.MailOutline, !vm.busy, "Входящие приглашения в группы") {
                    vm.go(Route("invitations"))
                }
                AccountRow(
                    "Подписка", Icons.Default.CheckCircleOutline, !vm.busy,
                    if (user.optBoolean("subscription_active")) "Активна" else "Неактивна",
                ) { vm.go(Route("subscription")) }
                AccountRow("Подключение к серверу", Icons.Default.Wifi, !vm.busy) { vm.go(Route("connection")) }
                AccountRow("Выйти из аккаунта", Icons.Default.PowerSettingsNew, !vm.busy, danger = true) { confirmLogout = true }
            }
        }
        item { Text("Версия приложения " + BuildConfig.VERSION_NAME, fontSize = 12.sp, color = EditorialMuted) }
    }
    if (confirmLogout) {
        ConfirmDialog(
            "Выйти из аккаунта?", "Приватные данные будут очищены с устройства.",
            { confirmLogout = false; vm.logout() },
            { confirmLogout = false },
            "Выйти",
        )
    }
}

@Composable
fun ConnectionScreen(vm: AppState) {
    var url by rememberSaveable { mutableStateOf(vm.store.baseUrl) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    ContentList {
        item {
            Surface(color = EditorialGreenWash, shape = RecipeCardShape, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Default.Wifi, null, Modifier.size(20.dp), tint = EditorialPine)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Адрес учебной среды", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(
                            "Для Android-эмулятора используйте http://10.0.2.2:8000.",
                            fontSize = 13.sp, lineHeight = 19.sp, color = EditorialMuted,
                        )
                    }
                }
            }
        }
        item { Field(url, "Адрес сервера", { url = it; localError = null }, localError, !vm.busy) }
        item {
            PublicAction("Проверить и сохранить", !vm.busy) {
                val value = url.trim()
                val parsed = runCatching { java.net.URI(value) }.getOrNull()
                val old = vm.store.baseUrl
                when {
                    parsed?.scheme !in listOf("http", "https") || parsed?.host.isNullOrBlank() -> {
                        localError = "Введите адрес http:// или https://"
                    }
                    old != value.trimEnd('/') && vm.user != null -> {
                        localError = "Сначала выйдите из аккаунта, чтобы сменить сервер"
                    }
                    else -> {
                        localError = null
                        vm.task {
                            vm.store.baseUrl = value
                            try {
                                vm.api.call("/health")
                                vm.notice = "Подключение работает"
                            } catch (error: Exception) {
                                vm.store.baseUrl = old
                                throw error
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("Адрес должен начинаться с http:// или https://.", fontSize = 13.sp, lineHeight = 19.sp, color = EditorialMuted)
        }
    }
}
