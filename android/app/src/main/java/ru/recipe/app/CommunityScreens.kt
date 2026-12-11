package ru.recipe.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.util.UUID

class CreationKey {
    private var fingerprint = ""
    private var key = UUID.randomUUID().toString()

    fun forBody(body: JSONObject): String {
        val value = body.toString()
        if (fingerprint.isNotEmpty() && fingerprint != value) key = UUID.randomUUID().toString()
        fingerprint = value
        return key
    }
}

@Composable
private fun CommunityHeading(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier, color = EditorialInk, fontFamily = EditorialSerif,
        fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 29.sp)
}

@Composable
private fun CommunityLabel(text: String, modifier: Modifier = Modifier, color: Color = EditorialMuted) {
    Text(text, modifier, color = color, fontSize = 13.sp, lineHeight = 19.sp)
}

@Composable
private fun CommunityCopy(text: String, color: Color = EditorialInk) {
    Text(text, color = color, fontSize = 15.sp, lineHeight = 22.sp)
}

@Composable
private fun CommunityAction(
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier.fillMaxWidth(),
    icon: ImageVector? = null,
    outlined: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val actionModifier = modifier.heightIn(min = 48.dp)
    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) {
            Icon(icon, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label)
    }
    if (outlined) {
        OutlinedButton(onClick, actionModifier, enabled = enabled, shape = shape, content = content)
    } else {
        val colors = if (danger) ButtonDefaults.buttonColors(
            containerColor = EditorialRedWash, contentColor = EditorialRust
        ) else ButtonDefaults.buttonColors()
        Button(onClick, actionModifier, enabled = enabled, shape = shape, colors = colors, content = content)
    }
}

@Composable
private fun CommunityNotice(icon: ImageVector, title: String, detail: String? = null, soft: Boolean = false) {
    Surface(
        Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        color = if (soft) EditorialSoft else EditorialGreenWash
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, Modifier.size(23.dp), tint = EditorialPine)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = EditorialInk, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                if (!detail.isNullOrBlank()) CommunityLabel(detail)
            }
        }
    }
}

@Composable
private fun CommunityIconBadge(icon: ImageVector, tint: Color = EditorialPine, background: Color = EditorialSoft) {
    Surface(shape = RoundedCornerShape(11.dp), color = background) {
        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(22.dp), tint = tint)
        }
    }
}

@Composable
private fun CommunityRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: ImageVector = Icons.Default.ChevronRight,
    trailingDescription: String? = null,
    enabled: Boolean = true,
    avatar: String? = null,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (avatar != null) {
                Surface(shape = CircleShape, color = EditorialGreenWash) {
                    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                        Text(avatar, color = EditorialPine, fontFamily = EditorialSerif, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (icon != null) {
                CommunityIconBadge(icon)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = EditorialInk, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp)
                if (!subtitle.isNullOrBlank()) CommunityLabel(subtitle)
            }
            if (onClick != null) Icon(trailing, trailingDescription, Modifier.size(19.dp), tint = EditorialPine)
        }
    }
    Column {
        if (onClick == null) content()
        else Surface(onClick = onClick, color = Color.Transparent, enabled = enabled, content = content)
        HorizontalDivider(color = EditorialRule)
    }
}

private fun quantity(value: Int, one: String, few: String, many: String): String {
    val noun = when {
        value % 100 in 11..14 -> many
        value % 10 == 1 -> one
        value % 10 in 2..4 -> few
        else -> many
    }
    return "$value $noun"
}

@Composable
fun ReviewsScreen(vm: AppState) {
    val recipe = vm.data ?: return
    val recipeId = recipe.getLong("id")
    val currentUser = vm.user?.optLong("id")
    val isAuthor = currentUser == recipe.optLong("author_id")
    val reviews = recipe.objects("reviews")
    val ownReview = reviews.firstOrNull { it.optLong("author_id") == currentUser }
    val ownReviewId = ownReview?.getLong("id")
    val savedText = ownReview?.text("text").orEmpty()
    var reviewText by rememberSaveable(recipeId, savedText) { mutableStateOf(savedText) }
    var localError by remember(recipeId) { mutableStateOf<String?>(null) }
    var showDelete by remember(recipeId) { mutableStateOf(false) }
    val key = remember(recipeId) { CreationKey() }
    LaunchedEffect(reviewText, savedText) { vm.transientDirty = reviewText != savedText }

    ContentList {
        item {
            ReviewSummary(recipe)
        }
        if (isAuthor) {
            item {
                CommunityNotice(Icons.Outlined.Edit, "Это ваш рецепт", "Автор не оценивает свой рецепт и не пишет к нему отзывы.")
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CommunityHeading("Ваша оценка")
                    Row {
                        for (star in 1..5) {
                            IconButton(
                                enabled = !vm.busy,
                                onClick = {
                                    vm.requireLogin {
                                        vm.task {
                                            vm.api.call("/recipes/$recipeId/rating", "PUT", json("value" to star))
                                            vm.refresh()
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    if (star <= recipe.optInt("my_rating")) Icons.Default.Star else Icons.Default.StarBorder,
                                    "Оценить на $star", Modifier.size(27.dp), tint = EditorialRust
                                )
                            }
                        }
                    }
                    CommunityLabel("Оценка и отзыв сохраняются независимо.")
                }
            }
            if (currentUser == null) {
                item {
                    CommunityAction("Войти, чтобы написать отзыв", !vm.busy) { vm.go(Route("login")) }
                }
            } else {
                item {
                    Field(
                        reviewText, if (ownReviewId == null) "Ваш отзыв" else "Ваш отзыв · редактирование",
                        onChange = { reviewText = it; localError = null },
                        error = localError ?: vm.error?.fields?.get("text"),
                        enabled = !vm.busy, multiline = true
                    )
                }
                item {
                    CommunityAction("Сохранить отзыв", !vm.busy) {
                        val value = reviewText.trim()
                        localError = if (value.length !in 1..2000) "Отзыв: от 1 до 2000 символов" else null
                        if (localError == null) vm.task {
                            val body = json("text" to value)
                            if (ownReviewId == null) {
                                vm.api.call("/recipes/$recipeId/reviews", "POST", body, key.forBody(body))
                            } else vm.api.call("/reviews/$ownReviewId", "PUT", body)
                            vm.notice = "Отзыв сохранён"
                            vm.refresh()
                        }
                    }
                    if (ownReviewId != null) {
                        TextButton(onClick = { showDelete = true }, enabled = !vm.busy) {
                            Text("Удалить свой отзыв", color = EditorialRust)
                        }
                    }
                }
            }
        }
        item { CommunityHeading("Отзывы") }
        if (reviews.isEmpty()) {
            item { CommunityNotice(Icons.Outlined.ChatBubbleOutline, "Отзывов пока нет", "Поделитесь первым впечатлением о рецепте.") }
        }
        items(reviews, key = { it.getLong("id") }) { review ->
            ReviewCard(vm, review, currentUser)
        }
    }
    if (showDelete && ownReviewId != null) {
        ConfirmDialog("Удалить отзыв?", "Реакции на отзыв также будут удалены. Оценка рецепта сохранится.", {
            showDelete = false
            vm.task {
                vm.api.call("/reviews/$ownReviewId", "DELETE")
                reviewText = ""
                vm.notice = "Отзыв удалён"
                vm.refresh()
            }
        }, { showDelete = false }, "Удалить")
    }
}

@Composable
private fun ReviewSummary(recipe: JSONObject) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp), color = EditorialSoft) {
        Row(
            Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!recipe.isNull("rating")) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(ratingText(recipe).removePrefix("★ "), fontFamily = EditorialSerif,
                        fontWeight = FontWeight.Bold, fontSize = 31.sp, color = EditorialPine)
                    Icon(Icons.Default.Star, null, Modifier.size(19.dp), tint = EditorialRust)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(recipe.text("title"), fontFamily = EditorialSerif, fontWeight = FontWeight.Bold,
                    fontSize = 17.sp, lineHeight = 22.sp, color = EditorialInk)
                val count = recipe.optInt("rating_count")
                CommunityLabel(if (count > 0) quantity(count, "оценка", "оценки", "оценок") else "Пока нет оценок")
            }
        }
    }
}

@Composable
private fun ReviewCard(vm: AppState, review: JSONObject, currentUser: Long?) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        color = EditorialRaised, border = BorderStroke(1.dp, EditorialRule)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(review.text("author_name"), fontFamily = EditorialSerif, fontWeight = FontWeight.Bold,
                fontSize = 17.sp, color = EditorialInk)
            CommunityLabel(dateText(review.text("created_at")))
            CommunityCopy(review.text("text"))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(1 to Icons.Outlined.ThumbUp, -1 to Icons.Outlined.ThumbDown).forEach { (value, icon) ->
                    val like = value == 1
                    TextButton(
                        onClick = {
                            vm.requireLogin {
                                vm.task {
                                    vm.api.call("/reviews/" + review.getLong("id") + "/reaction", "POST", json("value" to value))
                                    vm.refresh()
                                }
                            }
                        },
                        enabled = !vm.busy && review.optLong("author_id") != currentUser
                    ) {
                        Icon(icon, if (like) "Лайк" else "Дизлайк", Modifier.size(18.dp),
                            tint = if (review.optInt("my_reaction") == value) EditorialRust else EditorialMuted)
                        Spacer(Modifier.width(6.dp))
                        Text(review.optInt(if (like) "likes" else "dislikes").toString())
                    }
                }
            }
        }
    }
}

@Composable
fun NameDialog(
    vm: AppState,
    title: String,
    withDescription: Boolean = false,
    dismiss: () -> Unit,
    save: (String, String, CreationKey) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmCancel by rememberSaveable { mutableStateOf(false) }
    val key = remember { CreationKey() }
    val leave = { if (name.isNotBlank() || description.isNotBlank()) confirmCancel = true else dismiss() }

    AlertDialog(
        onDismissRequest = { if (!vm.busy) leave() }, title = { CommunityHeading(title) },
        containerColor = EditorialPaper, shape = RoundedCornerShape(22.dp),
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(name, "Название", { name = it; error = null }, error, !vm.busy)
                if (withDescription) {
                    Field(description, "Описание · необязательно", { description = it; error = null },
                        enabled = !vm.busy, multiline = true)
                }
                vm.error?.let { Text(it.message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            CommunityAction("Создать", !vm.busy, Modifier) {
                val cleanName = name.trim()
                val cleanDescription = description.trim()
                error = when {
                    cleanName.length !in 3..100 -> "Название: от 3 до 100 символов"
                    cleanDescription.length > 1000 -> "Описание: не более 1000 символов"
                    else -> null
                }
                if (error == null) save(cleanName, cleanDescription, key)
            }
        },
        dismissButton = { CommunityAction("Отмена", !vm.busy, Modifier, outlined = true, onClick = leave) }
    )
    if (confirmCancel) {
        ConfirmDialog("Отменить заполнение?", "Введённые данные будут потеряны.",
            { confirmCancel = false; dismiss() }, { confirmCancel = false }, "Отменить заполнение")
    }
}

@Composable
fun GroupsScreen(vm: AppState) {
    var showCreate by rememberSaveable { mutableStateOf(false) }
    ContentList {
        item {
            CommunityAction("+ Создать группу", !vm.busy) {
                if (vm.user?.optBoolean("subscription_active") == true) showCreate = true
                else vm.go(Route("subscription"))
            }
        }
        item {
            CommunityRow("Входящие приглашения", icon = Icons.Outlined.Mail, enabled = !vm.busy) {
                vm.go(Route("invitations"))
            }
        }
        if (vm.entries.isEmpty() && !vm.loading && vm.error == null) {
            item { CommunityNotice(Icons.Outlined.Groups, "У вас пока нет групп", "Создайте группу или примите приглашение от друзей.") }
        }
        items(vm.entries, key = { it.getLong("id") }) { group ->
            GroupCard(group, !vm.busy) { vm.go(Route("group", group.getLong("id"))) }
        }
    }
    if (showCreate) {
        NameDialog(vm, "Новая группа", withDescription = true, dismiss = { showCreate = false }) { name, description, key ->
            vm.task {
                val body = json("title" to name, "description" to description)
                val groupId = JSONObject(vm.api.call("/groups", "POST", body, key.forBody(body))).getLong("id")
                showCreate = false
                vm.notice = "Группа создана"
                vm.complete(Route("group", groupId))
            }
        }
    }
}

@Composable
private fun GroupCard(group: JSONObject, enabled: Boolean, onClick: () -> Unit) {
    val writable = group.optBoolean("writable")
    val members = quantity(group.optInt("member_count"), "участник", "участника", "участников")
    val dishes = quantity(group.optInt("dish_count"), "блюдо", "блюда", "блюд")
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth(), enabled = enabled,
        shape = RoundedCornerShape(14.dp), color = EditorialRaised, border = BorderStroke(1.dp, EditorialRule)
    ) {
        Row(
            Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            CommunityIconBadge(
                if (writable) Icons.Outlined.Groups else Icons.Outlined.Lock,
                tint = if (writable) EditorialPine else EditorialRust, background = if (writable) EditorialGreenWash else EditorialField
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(group.text("title"), fontFamily = EditorialSerif, fontWeight = FontWeight.Bold,
                    fontSize = 17.sp, lineHeight = 23.sp, color = EditorialInk)
                CommunityLabel("$members · $dishes")
                CommunityLabel(
                    if (writable) "Подписка создателя активна" else "Только просмотр",
                    color = if (writable) EditorialPine else EditorialRust
                )
            }
            Icon(Icons.Default.ChevronRight, null, Modifier.size(18.dp).align(Alignment.CenterVertically), tint = EditorialPine)
        }
    }
}

@Composable
fun GroupScreen(vm: AppState) {
    val group = vm.data ?: return
    val groupId = group.getLong("id")
    val writable = group.optBoolean("writable")
    val dishes = group.objects("dishes")
    var showCreate by rememberSaveable(groupId) { mutableStateOf(false) }
    var showLeave by rememberSaveable(groupId) { mutableStateOf(false) }

    ContentList {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                CommunityLabel("Приватная группа · создатель: " + group.text("owner_name"))
                group.text("description").takeIf { it.isNotBlank() }?.let { CommunityCopy(it) }
            }
        }
        if (!writable) {
            item {
                CommunityNotice(
                    Icons.Outlined.Lock, "Доступен только просмотр",
                    "Подписка создателя закончилась. Сохранённые материалы доступны для просмотра."
                )
            }
        }
        item {
            CommunityAction("Участники и приглашения", !vm.busy, icon = Icons.Outlined.Groups, outlined = true) {
                vm.go(Route("members", groupId))
            }
        }
        item { CommunityHeading("Разработки блюд") }
        if (dishes.isEmpty()) {
            item { CommunityNotice(Icons.Outlined.Restaurant, "В группе пока нет блюд") }
        }
        items(dishes, key = { it.getLong("id") }) { dish ->
            CommunityRow(dish.text("title"), quantity(dish.optInt("attempt_count"), "попытка", "попытки", "попыток"),
                Icons.Outlined.History, enabled = !vm.busy) {
                vm.go(Route("dish", dish.getLong("id"), groupId))
            }
        }
        item { CommunityAction("+ Новая разработка блюда", !vm.busy && writable) { showCreate = true } }
        if (group.optLong("owner_id") != vm.user?.optLong("id")) {
            item { CommunityAction("Выйти из группы", !vm.busy, danger = true) { showLeave = true } }
        }
    }
    if (showCreate && writable) {
        NameDialog(vm, "Новая разработка блюда", dismiss = { showCreate = false }) { name, _, key ->
            vm.task {
                val body = json("title" to name)
                val dishId = JSONObject(vm.api.call("/groups/$groupId/dishes", "POST", body, key.forBody(body))).getLong("id")
                showCreate = false
                vm.complete(Route("dish", dishId, groupId))
                vm.notice = "Блюдо создано"
            }
        }
    }
    if (showLeave) {
        ConfirmDialog("Выйти из группы?", "Ваши попытки останутся в истории. Для возвращения потребуется новое приглашение.", {
            showLeave = false
            vm.task {
                vm.api.call("/groups/$groupId/leave", "POST")
                vm.complete(Route("groups"), true)
                vm.notice = "Вы вышли из группы"
            }
        }, { showLeave = false }, "Выйти")
    }
}

@Composable
fun MembersScreen(vm: AppState) {
    val group = vm.data ?: return
    val groupId = group.getLong("id")
    val groupOwnerId = group.optLong("owner_id")
    val isOwner = groupOwnerId == vm.user?.optLong("id")
    val members = group.objects("members")
    val invitations = group.objects("invitations")
    var login by rememberSaveable(groupId) { mutableStateOf("") }
    var memberToRemove by remember(groupId) { mutableStateOf<JSONObject?>(null) }

    ContentList {
        item {
            CommunityLabel(group.text("title") + " · " + quantity(members.size, "участник", "участника", "участников"))
        }
        items(members, key = { "member-" + it.getLong("id") }) { member ->
            val name = member.text("name")
            val owner = member.optLong("id") == groupOwnerId
            val remove: (() -> Unit)? = if (isOwner && !owner) ({ memberToRemove = member }) else null
            CommunityRow(
                name, "@" + member.text("login") + if (owner) " · Создатель" else " · Участник",
                trailing = Icons.Outlined.PersonRemove, trailingDescription = "Исключить из группы",
                avatar = name.trim().firstOrNull()?.uppercase().orEmpty(), enabled = !vm.busy, onClick = remove
            )
        }
        if (isOwner) {
            item { CommunityHeading("Пригласить участника") }
            item {
                Field(login, "Пригласить по логину", { login = it },
                    error = vm.error?.fields?.get("login"), enabled = !vm.busy)
            }
            item {
                CommunityAction("Отправить приглашение", !vm.busy && login.trim().length >= 3, icon = Icons.Outlined.Mail) {
                    val recipient = login.trim()
                    vm.task {
                        vm.api.call("/groups/$groupId/invitations", "POST", json("login" to recipient))
                        login = ""
                        vm.notice = "Приглашение отправлено"
                        vm.refresh()
                    }
                }
            }
            if (invitations.isNotEmpty()) {
                item { CommunityHeading("Отправленные приглашения") }
                items(invitations, key = { "invitation-" + it.getLong("id") }) { invitation ->
                    val status = when (invitation.text("status")) {
                        "pending" -> "Ожидает ответа"
                        "accepted" -> "Принято"
                        else -> "Отклонено"
                    }
                    CommunityRow("@" + invitation.text("login"), status, Icons.Outlined.Schedule)
                }
            }
        } else {
            item { CommunityLabel("Управлять участниками может только создатель группы.") }
        }
    }
    memberToRemove?.let { member ->
        ConfirmDialog(
            "Исключить участника?",
            member.text("name") + " потеряет доступ к группе. Его прошлые записи сохранятся.",
            {
                memberToRemove = null
                vm.task {
                    vm.api.call("/groups/$groupId/members/" + member.getLong("id"), "DELETE")
                    vm.notice = "Участник исключён"
                    vm.refresh()
                }
            },
            { memberToRemove = null }, "Исключить"
        )
    }
}

@Composable
private fun AttemptRow(attempt: JSONObject, latest: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val number = attempt.optInt("number")
    Surface(onClick = onClick, enabled = enabled, color = Color.Transparent) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = if (latest) EditorialPine else EditorialSoft) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Text(number.toString().padStart(2, '0'), color = if (latest) EditorialPaper else EditorialPine,
                        fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Попытка №$number", color = EditorialInk, fontFamily = EditorialSerif,
                    fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 23.sp)
                CommunityLabel(attempt.text("author_name") + " · " + dateText(attempt.text("created_at")))
                CommunityCopy(attempt.text("note"))
                if (!attempt.isNull("parent_id")) CommunityLabel("На основе предыдущей попытки", color = EditorialRust)
                HorizontalDivider(Modifier.padding(top = 6.dp), color = EditorialRule)
            }
            Icon(Icons.Default.ChevronRight, null, Modifier.size(18.dp).padding(top = 2.dp), tint = EditorialPine)
        }
    }
}

@Composable
fun DishScreen(vm: AppState) {
    val dish = vm.data ?: return
    val attempts = dish.objects("attempts")
    val writable = dish.optBoolean("writable")
    val dishId = dish.getLong("id")
    val groupId = dish.getLong("group_id")
    val latestId = attempts.lastOrNull()?.optLong("id")

    ContentList(Modifier.testTag("dish-history")) {
        item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = EditorialSoft) {
                Row(
                    Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CommunityIconBadge(Icons.Outlined.History, background = EditorialGreenWash)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CommunityHeading(dish.text("title"))
                        CommunityLabel(quantity(attempts.size, "сохранённая версия", "сохранённые версии", "сохранённых версий"))
                    }
                }
            }
        }
        if (!writable) {
            item {
                CommunityNotice(Icons.Outlined.Lock, "Доступен только просмотр", "Для новых попыток нужна активная подписка создателя.")
            }
        }
        item { CommunityHeading("Попытки приготовления") }
        if (attempts.isEmpty()) {
            item { CommunityNotice(Icons.Outlined.Restaurant, "Добавьте первую попытку") }
        }
        items(attempts, key = { it.getLong("id") }) { attempt ->
            val id = attempt.getLong("id")
            AttemptRow(attempt, latest = id == latestId, enabled = !vm.busy) {
                vm.go(Route("attempt", id, groupId))
            }
        }
        item {
            CommunityAction("+ Новая попытка", !vm.busy && writable) {
                vm.openForm(dishId = dishId, groupId = groupId)
            }
        }
    }
}

@Composable
fun AttemptScreen(vm: AppState) {
    val attempt = vm.data ?: return
    val snapshot = attempt.getJSONObject("snapshot")
    val writable = attempt.optBoolean("writable")
    val groupId = attempt.getLong("group_id")
    val imageId = snapshot.text("image_id")

    ContentList {
        item { CommunityLabel(attempt.text("author_name") + " · " + dateText(attempt.text("created_at"))) }
        if (imageId.isNotEmpty()) {
            item {
                RemotePhoto(vm, imageId, Modifier.fillMaxWidth().height(169.dp).clip(RoundedCornerShape(14.dp)))
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CommunityHeading(snapshot.text("title"))
                SnapshotFacts(snapshot)
                snapshot.text("description").takeIf { it.isNotBlank() }?.let { CommunityCopy(it) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CommunityHeading("Результат приготовления")
                CommunityCopy(attempt.text("note"))
            }
        }
        if (!attempt.isNull("parent_id")) {
            item {
                CommunityRow("Открыть исходную попытку", icon = Icons.Outlined.History, enabled = !vm.busy) {
                    vm.go(Route("attempt", attempt.getLong("parent_id"), groupId))
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                RecipeBody(vm, snapshot, showHeader = false)
            }
        }
        item {
            CommunityNotice(Icons.Outlined.Lock, "Сохранённая версия", "Изменения можно внести в новой попытке.")
        }
        if (!writable) {
            item { CommunityNotice(Icons.Outlined.Lock, "Подписка создателя закончилась", "Сохранённые материалы доступны для просмотра.") }
        }
        item {
            CommunityAction("Создать вариант на основе этой", !vm.busy && writable) {
                vm.openForm(snapshot, attempt.getLong("dish_id"), groupId, attempt.getLong("id"))
            }
        }
    }
}

@Composable
private fun SnapshotFacts(snapshot: JSONObject) {
    Row(
        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Schedule, null, Modifier.size(19.dp), tint = EditorialPine)
            CommunityLabel(snapshot.optInt("minutes").toString() + " мин", color = EditorialInk)
        }
        VerticalDivider(Modifier.height(19.dp), color = EditorialBorder)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Restaurant, null, Modifier.size(19.dp), tint = EditorialPine)
            CommunityLabel(quantity(snapshot.optInt("servings"), "порция", "порции", "порций"), color = EditorialInk)
        }
    }
}

@Composable
fun InvitationsScreen(vm: AppState) {
    ContentList {
        if (vm.entries.isEmpty() && !vm.loading && vm.error == null) {
            item {
                CommunityNotice(Icons.Outlined.Mail, "Новых приглашений нет", "Когда вас пригласят в группу, приглашение появится здесь.")
            }
        }
        items(vm.entries, key = { it.getLong("id") }) { invitation ->
            val id = invitation.getLong("id")
            val respond: (Boolean) -> Unit = { accept ->
                vm.task {
                    vm.api.call("/invitations/$id/answer", "POST", json("accept" to accept))
                    vm.notice = if (accept) "Приглашение принято" else "Приглашение отклонено"
                    vm.refresh()
                }
            }
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp),
                color = EditorialRaised, border = BorderStroke(1.dp, EditorialRule)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Mail, null, Modifier.size(22.dp), tint = EditorialPine)
                        Text(invitation.text("group_title"), fontFamily = EditorialSerif, fontWeight = FontWeight.Bold,
                            fontSize = 17.sp, color = EditorialInk)
                    }
                    CommunityCopy(invitation.text("sender_name") + " приглашает вас в приватную группу.")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CommunityAction("Принять", !vm.busy, Modifier.weight(1f)) { respond(true) }
                        CommunityAction("Отклонить", !vm.busy, Modifier.weight(1f), outlined = true) { respond(false) }
                    }
                }
            }
        }
    }
}

@Composable
fun SubscriptionScreen(vm: AppState) {
    val user = vm.data ?: vm.user ?: return
    val active = user.optBoolean("subscription_active")
    var showExpire by rememberSaveable { mutableStateOf(false) }

    ContentList {
        item {
            if (active) {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = EditorialPine) {
                    Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Check, null, Modifier.size(19.dp), tint = EditorialPaper)
                            CommunityLabel("Подписка активна", color = EditorialPaper)
                        }
                        Text("Создавайте группы\nи новые попытки", color = EditorialPaper, fontFamily = EditorialSerif,
                            fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 29.sp)
                        user.text("subscription_until").takeIf { it.isNotBlank() }?.let {
                            CommunityLabel("Действует до " + dateText(it), color = EditorialPaper)
                        }
                    }
                }
            } else {
                CommunityNotice(Icons.Outlined.Lock, "Подписка неактивна", "Ранее сохранённые материалы доступны для просмотра.", soft = true)
            }
        }
        if (active) item { CommunityCopy("Приглашённым участникам своя подписка не нужна.") }
        item {
            CommunityAction(if (active) "Продлить на 30 дней" else "Активировать на 30 дней", !vm.busy) {
                vm.task {
                    vm.api.call("/subscription/activate", "POST")
                    vm.refreshUser()
                    vm.notice = if (active) "Подписка продлена на 30 дней" else "Подписка активирована на 30 дней"
                    vm.refresh()
                }
            }
        }
        item { CommunityLabel("Демонстрационная подписка. Деньги не списываются.") }
        if (active) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    CommunityHeading("После окончания")
                    CommunityCopy("История и управление участниками останутся доступны. Новые блюда и попытки можно добавить после продления.")
                }
            }
            item { CommunityAction("Завершить подписку сейчас", !vm.busy, danger = true) { showExpire = true } }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    CommunityHeading("Что даёт подписка")
                    CommunityCopy("Можно создавать приватные группы и сохранять новые попытки приготовления.")
                    CommunityLabel("Приглашённым участникам своя подписка не нужна.")
                }
            }
        }
    }
    if (showExpire && active) {
        ConfirmDialog("Завершить подписку?", "В ваших группах станет доступен только просмотр. Подписку можно снова активировать.", {
            showExpire = false
            vm.task {
                vm.api.call("/subscription/expire", "POST")
                vm.refreshUser()
                vm.notice = "Подписка завершена"
                vm.refresh()
            }
        }, { showExpire = false }, "Завершить")
    }
}
