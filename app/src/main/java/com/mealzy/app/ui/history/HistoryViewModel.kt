package com.mealzy.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mealzy.app.data.Meal
import com.mealzy.app.data.MealRepository
import com.mealzy.app.data.UserProfile
import com.mealzy.app.data.UserRepository
import com.mealzy.app.data.consumedTotal
import com.mealzy.app.ui.common.attempt
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DayTotal(
    val date: String,      // "yyyy-MM-dd"
    val kcal: Int,
    val mealCount: Int
)

data class HistoryUiState(
    /** Days with consumed meals, newest first. Null until loaded. */
    val days: List<DayTotal>? = null,
    val goal: Int = UserProfile.DEFAULT_CALORIE_GOAL,
    val windowDays: Long = HistoryViewModel.WINDOW_DAYS,
    val loading: Boolean = false,
    val hasOlder: Boolean = false
)

/** History is read in windows of days, so opening it never downloads every meal ever logged. */
class HistoryViewModel(
    private val meals: MealRepository,
    private val users: UserRepository,
    private val now: () -> LocalDate = LocalDate::now
) : ViewModel() {

    private val _state = MutableStateFlow(HistoryUiState())
    val state = _state.asStateFlow()

    private val _loadErrors = Channel<Throwable>(Channel.BUFFERED)
    val loadErrors = _loadErrors.receiveAsFlow()

    private var job: Job? = null

    fun showOlder() = load(_state.value.windowDays + WINDOW_DAYS)

    fun refresh() = load(_state.value.windowDays)

    private fun load(windowDays: Long) {
        job?.cancel() // a newer load replaces this one
        _state.update { it.copy(windowDays = windowDays, loading = true) }
        job = viewModelScope.launch {
            val from = now().minusDays(windowDays - 1)
            attempt {
                coroutineScope {
                    val older = async { attempt { meals.hasMealsBefore(from) } }
                    val profile = async { users.profile() }
                    val totals = dayTotals(meals.mealsSince(from))
                    val goal = profile.await().calorieGoal
                    val hasOlder = older.await()
                    _state.update {
                        it.copy(
                            days = totals,
                            goal = goal,
                            hasOlder = hasOlder.getOrDefault(it.hasOlder)
                        )
                    }
                }
            }.onFailure { _loadErrors.send(it) }
            _state.update { it.copy(loading = false) }
        }
    }

    companion object {
        const val WINDOW_DAYS = 30L

        fun dayTotals(meals: List<Meal>): List<DayTotal> = meals
            .groupBy { it.date }
            .mapValues { (_, day) -> day.consumedTotal() }
            .filterValues { it.mealCount > 0 }
            .map { (date, total) -> DayTotal(date, total.kcal, total.mealCount) }
            .sortedByDescending { it.date } // yyyy-MM-dd sorts correctly as text
    }
}
