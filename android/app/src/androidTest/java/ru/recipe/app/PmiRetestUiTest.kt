package ru.recipe.app

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import java.util.Locale
import java.util.TimeZone

class PmiRetestUiTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val cleanSession = object : ExternalResource() {
        override fun before() {
            val settings = instrumentation.targetContext.getSharedPreferences("recipe_session", 0).edit().clear()
            InstrumentationRegistry.getArguments().getString("base_url")?.let { settings.putString("base_url", it) }
            settings.commit()
        }
    }

    @get:Rule val rules: RuleChain = RuleChain.outerRule(cleanSession).around(compose)

    private fun waitText(value: String) {
        compose.waitUntil(25000) { compose.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun evidence(name: String) {
        compose.waitForIdle()
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        instrumentation.targetContext.openFileOutput("pmi-$name.png", 0).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }

    @Test fun searchLengths() {
        waitText("Чечевичный суп")
        val vm = ViewModelProvider(compose.activity)[AppState::class.java]
        val empty = "Рецепты не найдены. Измените запрос или фильтры"
        val name = compose.onNodeWithText("Поиск по названию")
        val ingredient = compose.onNodeWithText("Поиск по ингредиенту")
        for (field in listOf(name, ingredient)) {
            for (size in listOf(99, 100)) {
                val query = "я".repeat(size)
                field.performTextReplacement(query)
                compose.waitUntil(20000) { (if (field === name) vm.query else vm.ingredient) == query }
                waitText(empty)
                compose.onNodeWithText("Не более 100 символов").assertDoesNotExist()
            }
            field.performTextReplacement("я".repeat(101))
            waitText("Не более 100 символов")
            evidence(if (field === name) "F05-name" else "F05-ingredient")
            field.performTextClearance()
            waitText("Чечевичный суп")
        }
    }

    @Test fun ingredientFiltersAndReset() {
        waitText("Чечевичный суп")
        val vm = ViewModelProvider(compose.activity)[AppState::class.java]
        val empty = "Рецепты не найдены. Измените запрос или фильтры"
        val name = compose.onNodeWithText("Поиск по названию")
        val ingredient = compose.onNodeWithText("Поиск по ингредиенту")
        ingredient.performTextReplacement("  ЧЕЧЕВ  ")
        compose.waitUntil(20000) { compose.onAllNodesWithText("Овощной салат").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Чечевичный суп").assertExists()
        name.performTextReplacement("СУП")
        compose.onNodeWithText("Супы").performClick()
        compose.onNodeWithContentDescription("Фильтр по времени").performClick()
        compose.onNodeWithText("До 30 минут").performClick()
        compose.onNodeWithText("Применить").performClick()
        compose.waitUntil(20000) {
            vm.maxMinutes == 30 && vm.category == "Супы" && vm.query == "СУП" && !vm.loading
        }
        waitText("Чечевичный суп")
        evidence("F08-match")
        compose.onNodeWithContentDescription("Фильтр по времени").performClick()
        compose.onNodeWithText("До 15 минут").performClick()
        compose.onNodeWithText("Применить").performClick()
        compose.runOnIdle {
            ViewCompat.getWindowInsetsController(compose.activity.window.decorView)
                ?.hide(WindowInsetsCompat.Type.ime())
        }
        waitText(empty)
        compose.onNodeWithTag("catalog-results").performScrollToNode(hasText(empty))
        compose.onNodeWithText(empty).assertIsDisplayed()
        evidence("F08-empty")
        compose.onNodeWithTag("catalog-results").performScrollToNode(hasText("Поиск по ингредиенту"))
        ingredient.performTextClearance()
        compose.waitUntil(20000) { vm.ingredient.isEmpty() && !vm.loading }
        assertEquals("СУП", vm.query)
        assertEquals("Супы", vm.category)
        assertEquals(15, vm.maxMinutes)
        val results = compose.onNodeWithTag("catalog-results")
        results.performScrollToNode(hasText("Сбросить фильтры"))
        compose.onNodeWithText("Сбросить фильтры").assertIsDisplayed().performTouchInput { click() }
        try {
            compose.waitUntil(20000) {
                !vm.loading && vm.query.isEmpty() && vm.ingredient.isEmpty() &&
                    vm.category.isEmpty() && vm.maxMinutes == 0 &&
                    vm.entries.any { it.optString("title") == "Овощной салат" }
            }
        } catch (failure: ComposeTimeoutException) {
            val state = compose.runOnIdle {
                "query=${vm.query}, ingredient=${vm.ingredient}, category=${vm.category}, " +
                    "minutes=${vm.maxMinutes}, loading=${vm.loading}, count=${vm.total}, error=${vm.error}"
            }
            throw AssertionError(state, failure)
        }
        results.performScrollToNode(hasText("Овощной салат"))
        compose.onNodeWithText("Овощной салат").assertIsDisplayed()
        evidence("F08-reset")
    }

    @Test fun catalogReloadLatencyAndFirstBatch() {
        waitText("Чечевичный суп")
        val vm = ViewModelProvider(compose.activity)[AppState::class.java]
        val times = mutableListOf<Double>()
        repeat(10) {
            val start = compose.runOnIdle {
                vm.entries = emptyList()
                SystemClock.elapsedRealtimeNanos().also { vm.reload() }
            }
            compose.waitUntil(15000) {
                vm.entries.size == 20 && !vm.loading &&
                    compose.onAllNodesWithText("Чечевичный суп").fetchSemanticsNodes().isNotEmpty()
            }
            times += (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000_000.0
            compose.runOnIdle {
                assertEquals(20, vm.entries.size)
                assertEquals(200, vm.total)
            }
        }
        val lines = times.map { String.format(Locale.US, "%.3f", it) }
        instrumentation.targetContext.openFileOutput("pmi-K09.txt", 0).use {
            it.write(lines.joinToString("\n").toByteArray())
        }
        evidence("K09-first")
        compose.onNodeWithTag("catalog-results").performScrollToNode(hasText("Томатный суп"))
        compose.onNodeWithText("Томатный суп").assertIsDisplayed()
        evidence("K09-last")
        assertTrue("Reload end-to-end above 3 s: $lines", times.all { it <= 3 })
    }

    @Test fun sameInstantInTwoZones() {
        val saved = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val utc = dateText("2026-12-11T12:15:00Z")
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Moscow"))
            val moscow = dateText("2026-12-11T12:15:00Z")
            assertTrue(utc.endsWith("12:15"))
            assertTrue(moscow.endsWith("15:15"))
            instrumentation.targetContext.openFileOutput("pmi-K06-time.txt", 0).use {
                it.write("UTC: $utc\nEurope/Moscow: $moscow".toByteArray())
            }
        } finally {
            TimeZone.setDefault(saved)
        }
    }
}
