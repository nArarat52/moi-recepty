package ru.recipe.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private val formFieldShape = RoundedCornerShape(11.dp)
private val formButtonShape = RoundedCornerShape(16.dp)
private val photoShape = RoundedCornerShape(12.dp)

private fun preview(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) sample *= 2
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply {
        inSampleSize = sample
    })
}

@Composable
fun RemotePhoto(
    vm: AppState,
    id: String,
    modifier: Modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 240.dp),
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String? = "Фотография блюда"
) {
    val baseUrl = vm.store.baseUrl
    val userId = vm.user?.optLong("id")
    var retry by remember(id, baseUrl, userId) { mutableIntStateOf(0) }
    key(id, baseUrl, userId, retry) {
        var failed by remember { mutableStateOf(false) }
        val image by produceState<Bitmap?>(null) {
            try {
                val bytes = vm.api.image(id)
                value = withContext(Dispatchers.Default) { preview(bytes) }
                failed = value == null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            }
        }
        val bitmap = image
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription, modifier, contentScale = contentScale)
        } else {
            Box(modifier.background(EditorialSoft), contentAlignment = Alignment.Center) {
                if (failed) {
                    TextButton(onClick = { retry++ }) { Text("Фото недоступно · Повторить") }
                } else {
                    LinearProgressIndicator(Modifier.fillMaxWidth(0.65f), color = EditorialPine)
                }
            }
        }
    }
}

@Composable
fun RecipeFormScreen(vm: AppState) {
    val draft = vm.draft ?: return
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()
    var localErrors by remember(draft) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var invalidSubmit by remember(draft) { mutableIntStateOf(0) }
    val serverErrors = vm.error?.fields.orEmpty()
    val errors = localErrors + serverErrors
    val enabled = !vm.busy
    LaunchedEffect(invalidSubmit, serverErrors) {
        if (errors.isNotEmpty()) {
            focus.clearFocus()
            listState.scrollToItem(0)
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && vm.draft === draft) vm.task {
            val (bytes, mime) = withContext(Dispatchers.IO) {
                val mime = context.contentResolver.getType(uri)
                if (mime != "image/jpeg" && mime != "image/png") {
                    throw ApiFailure(422, "image_format", "Выберите JPEG или PNG")
                }
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        out.write(buffer, 0, count)
                        if (out.size() > 5242880) {
                            throw ApiFailure(422, "image_size", "Размер фото превышает 5 МиБ")
                        }
                    }
                    out.toByteArray()
                } ?: throw ApiFailure(422, "image_read", "Не удалось прочитать фото")
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
                    bounds.outWidth.toLong() * bounds.outHeight > 25000000
                ) {
                    throw ApiFailure(422, "image_format", "Изображение повреждено или слишком большое")
                }
                bytes to mime
            }
            draft.photoBytes = bytes
            draft.photoMime = mime
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (errors.isNotEmpty()) item {
            FormNotice(
                title = "Проверьте поля формы:",
                body = errors.values.distinct().joinToString(". "),
                icon = Icons.Default.ErrorOutline,
                critical = true
            )
        }
        if (draft.parentId > 0) item {
            FormNotice(
                title = "На основе предыдущей попытки",
                body = "Рецепт скопирован в новую версию. Исходная запись сохранится.",
                icon = Icons.Default.History
            )
        }
        item {
            DraftField("Название", draft.title, "Например, чечевичный суп", enabled, errors["title"]) {
                draft.title = it
            }
        }
        item {
            DraftField(
                "Описание · необязательно", draft.description, "Коротко о блюде", enabled,
                errors["description"], multiline = true
            ) { draft.description = it }
        }
        item {
            DraftChoice("Категория", draft.category, Categories, enabled) { draft.category = it }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DraftField(
                    "Время, мин", draft.minutes, "15", enabled, errors["minutes"],
                    modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number
                ) { draft.minutes = it }
                DraftField(
                    "Порции", draft.servings, "2", enabled, errors["servings"],
                    modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number
                ) { draft.servings = it }
            }
        }
        item { FormSection("Ингредиенты") }
        itemsIndexed(draft.ingredients) { index, ingredient ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DraftField(
                    "Ингредиент ${index + 1}", ingredient.name, "Название ингредиента", enabled,
                    errors["ingredients.$index.name"]
                ) { ingredient.name = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DraftField(
                        "Количество", ingredient.amount, "0", enabled, errors["ingredients.$index.amount"],
                        modifier = Modifier.weight(1.08f), keyboardType = KeyboardType.Decimal
                    ) { ingredient.amount = it }
                    DraftChoice(
                        "Единица", ingredient.unit, Units, enabled, modifier = Modifier.weight(1f)
                    ) { ingredient.unit = it }
                    FormIconButton(
                        Icons.Default.DeleteOutline, "Удалить ингредиент ${index + 1}",
                        enabled && draft.ingredients.size > 1, modifier = Modifier.padding(top = 4.dp),
                        critical = true
                    ) {
                        draft.ingredients.removeAt(index)
                        localErrors = localErrors.filterKeys { !it.startsWith("ingredients.") }
                    }
                }
            }
        }
        item {
            FormOutlineButton("Добавить ингредиент", Icons.Default.Add, enabled && draft.ingredients.size < 50) {
                draft.ingredients.add(IngredientDraft())
            }
        }
        item { FormSection("Приготовление") }
        itemsIndexed(draft.steps) { index, step ->
            Column {
                DraftField(
                    "Шаг ${index + 1}", step, "Опишите действие", enabled, errors["steps.$index"],
                    multiline = true
                ) { draft.steps[index] = it }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    FormIconButton(Icons.Default.ArrowUpward, "Переместить шаг вверх", enabled && index > 0) {
                        moveStep(draft, index, index - 1)
                        localErrors = localErrors.filterKeys { !it.startsWith("steps.") }
                    }
                    FormIconButton(Icons.Default.ArrowDownward, "Переместить шаг вниз", enabled && index < draft.steps.lastIndex) {
                        moveStep(draft, index, index + 1)
                        localErrors = localErrors.filterKeys { !it.startsWith("steps.") }
                    }
                    FormIconButton(Icons.Default.DeleteOutline, "Удалить шаг ${index + 1}", enabled && draft.steps.size > 1, critical = true) {
                        draft.steps.removeAt(index)
                        localErrors = localErrors.filterKeys { !it.startsWith("steps.") }
                    }
                }
            }
        }
        item {
            FormOutlineButton("Добавить шаг", Icons.Default.Add, enabled && draft.steps.size < 30) {
                draft.steps.add("")
            }
        }
        item { FormSection("Фото блюда") }
        item {
            FormPhoto(draft, vm, enabled, choose = { picker.launch("image/*") })
        }
        if (draft.dishId > 0) item {
            DraftField(
                "Результат приготовления", draft.note, "Что получилось в этот раз?", enabled, errors["note"],
                multiline = true, minLines = 3
            ) { draft.note = it }
        }
        item {
            val label = when {
                draft.dishId > 0 -> "Сохранить новую версию"
                draft.recipeId > 0 -> "Сохранить изменения"
                else -> "Опубликовать"
            }
            Button(
                onClick = {
                    localErrors = draft.validate()
                    if (localErrors.isNotEmpty()) {
                        invalidSubmit++
                    } else {
                        focus.clearFocus()
                        saveRecipeDraft(vm, draft)
                    }
                },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = formButtonShape,
                colors = ButtonDefaults.buttonColors(containerColor = EditorialPine, contentColor = EditorialPaper)
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun saveRecipeDraft(vm: AppState, draft: RecipeDraft) = vm.task {
    draft.photoBytes?.let { bytes ->
        draft.imageId = vm.api.upload(bytes, draft.photoMime, draft.groupId.takeIf { it > 0 })
        draft.photoBytes = null
    }
    val payload = draft.payload()
    val path = when {
        draft.dishId > 0 -> "/dishes/${draft.dishId}/attempts"
        draft.recipeId > 0 -> "/recipes/${draft.recipeId}"
        else -> "/recipes"
    }
    val updating = draft.recipeId > 0
    val verb = if (updating) "PUT" else "POST"
    val key = if (updating) null else draft.operationKey(payload)
    val result = JSONObject(vm.api.call(path, verb, payload, key))

    vm.notice = if (draft.dishId > 0) "Новая версия сохранена" else "Рецепт сохранён"
    vm.draft = null
    vm.completeBack()
    if (draft.dishId == 0L && vm.route.kind != "recipe") {
        vm.complete(Route("recipe", result.getLong("id")))
    }
}

private fun moveStep(draft: RecipeDraft, index: Int, destination: Int) =
    Snapshot.withMutableSnapshot {
        val previous = draft.steps[destination]
        draft.steps[destination] = draft.steps[index]
        draft.steps[index] = previous
    }

@Composable
private fun DraftField(
    label: String,
    value: String,
    hint: String,
    enabled: Boolean,
    issue: String?,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    multiline: Boolean = false,
    minLines: Int = if (multiline) 2 else 1,
    onChange: (String) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val border = when {
        issue != null -> EditorialRust
        focused -> EditorialPine
        else -> EditorialBorder
    }
    val body = MaterialTheme.typography.bodyMedium.copy(
        color = if (enabled) EditorialInk else EditorialMuted,
        fontSize = 15.sp,
        lineHeight = 21.sp
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics(mergeDescendants = true) { issue?.let { error(it) } },
            enabled = enabled,
            singleLine = !multiline,
            minLines = minLines,
            maxLines = if (multiline) 6 else 1,
            textStyle = body,
            cursorBrush = SolidColor(EditorialPine),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            decorationBox = { input ->
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .background(EditorialRaised, formFieldShape)
                        .border(if (focused) 2.dp else 1.dp, border, formFieldShape)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = if (issue != null) EditorialRust else EditorialMuted)
                    Box {
                        if (value.isEmpty()) Text(hint, style = body.copy(color = EditorialMuted))
                        input()
                    }
                }
            }
        )
        if (issue != null) {
            Text(issue, color = EditorialRust, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DraftChoice(
    label: String,
    value: String,
    choices: List<String>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        Surface(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = formFieldShape,
            color = EditorialRaised,
            border = BorderStroke(1.dp, EditorialBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = EditorialMuted)
                    Text(value, style = MaterialTheme.typography.bodyMedium, color = if (enabled) EditorialInk else EditorialMuted)
                }
                Icon(Icons.Default.ExpandMore, null, Modifier.size(18.dp), tint = EditorialMuted)
            }
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            choices.forEach { choice ->
                DropdownMenuItem(text = { Text(choice) }, onClick = {
                    expanded = false
                    onChange(choice)
                })
            }
        }
    }
}

@Composable
private fun FormNotice(title: String, body: String, icon: ImageVector, critical: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(if (critical) EditorialRedWash else EditorialGreenWash, RoundedCornerShape(13.dp))
            .padding(13.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = if (critical) EditorialRust else EditorialPine)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = EditorialInk)
            Text(body, style = MaterialTheme.typography.bodySmall, color = EditorialMuted)
        }
    }
}

@Composable
private fun FormSection(title: String) {
    Text(
        title, modifier = Modifier.padding(top = 6.dp), color = EditorialInk,
        fontFamily = EditorialSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 29.sp
    )
}

@Composable
private fun FormOutlineButton(label: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = formButtonShape, border = BorderStroke(1.dp, EditorialBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = EditorialPine),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Box(Modifier.fillMaxWidth()) {
            Icon(icon, null, Modifier.size(18.dp).align(Alignment.CenterStart))
            Text(label, Modifier.align(Alignment.Center).padding(horizontal = 23.dp))
        }
    }
}

@Composable
private fun FormIconButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    critical: Boolean = false,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick, enabled = enabled, modifier = modifier.size(48.dp),
        colors = IconButtonDefaults.iconButtonColors(contentColor = if (critical) EditorialRust else EditorialPine)
    ) {
        Icon(icon, label, Modifier.size(20.dp))
    }
}

@Composable
private fun FormPhoto(draft: RecipeDraft, vm: AppState, enabled: Boolean, choose: () -> Unit) {
    val bytes = draft.photoBytes
    val hasPhoto = bytes != null || draft.imageId.isNotEmpty()
    val slot = Modifier.fillMaxWidth().height(136.dp).clip(photoShape)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (bytes != null) {
            key(bytes) {
                val bitmap by produceState<Bitmap?>(null) {
                    value = withContext(Dispatchers.Default) { preview(bytes) }
                }
                bitmap?.let { Image(it.asImageBitmap(), "Выбранное фото", slot, contentScale = ContentScale.Crop) }
            }
        } else if (draft.imageId.isNotEmpty()) {
            RemotePhoto(vm, draft.imageId, modifier = slot)
        }
        FormOutlineButton(if (hasPhoto) "Заменить фото" else "Добавить фото", Icons.Default.PhotoCamera, enabled, choose)
        if (hasPhoto) {
            TextButton(onClick = { draft.photoBytes = null; draft.imageId = "" }, enabled = enabled) {
                Text("Убрать", color = if (enabled) EditorialRust else EditorialMuted)
            }
        }
        Text("JPEG или PNG · до 5 МиБ · необязательно", style = MaterialTheme.typography.bodySmall, color = EditorialMuted)
    }
}
