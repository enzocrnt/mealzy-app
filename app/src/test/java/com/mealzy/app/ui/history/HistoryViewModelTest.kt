package com.mealzy.app.ui.history

import com.mealzy.app.FakeMeals
import com.mealzy.app.FakeUsers
import com.mealzy.app.MainDispatcherRule
import com.mealzy.app.collected
import com.mealzy.app.meal
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HistoryViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val today = LocalDate.of(2026, 3, 10)
    private val meals = FakeMeals()
    private val viewModel by lazy { HistoryViewModel(meals, FakeUsers()) { today } }

    @Test
    fun addsUpConsumedMealsPerDayNewestFirst() = runTest(main.dispatcher) {
        meals.all.value = listOf(
            meal("a", today.minusDays(1), 300, consumed = true),
            meal("b", today, 500, consumed = true),
            meal("c", today, 250, consumed = true),
            meal("d", today, 999) // only planned
        )
        viewModel.refresh()

        val state = viewModel.state.value
        assertEquals(
            listOf(DayTotal("2026-03-10", 750, 2), DayTotal("2026-03-09", 300, 1)), state.days
        )
        assertEquals(1800, state.goal)
        assertFalse(state.hasOlder)
        assertFalse(state.loading)
    }

    @Test
    fun loadsOlderDaysOnRequest() = runTest(main.dispatcher) {
        meals.all.value = listOf(meal("old", today.minusDays(30), 400, consumed = true))
        viewModel.refresh()
        assertEquals(emptyList<DayTotal>(), viewModel.state.value.days)
        assertTrue(viewModel.state.value.hasOlder)

        viewModel.showOlder()
        assertEquals(1, viewModel.state.value.days!!.size)
        assertFalse(viewModel.state.value.hasOlder)
    }

    @Test
    fun aFailedRefreshKeepsWhatWasLoaded() = runTest(main.dispatcher) {
        meals.all.value = listOf(meal("a", today, 500, consumed = true))
        viewModel.refresh()
        meals.readError = IOException("offline")
        viewModel.refresh()

        assertEquals(1, viewModel.state.value.days!!.size)
        assertFalse(viewModel.state.value.loading)
        assertEquals(1, collected(viewModel.loadErrors).size)
    }
}
