package com.mealzy.app.ui.planner

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.mealzy.app.R
import com.mealzy.app.data.FoodItem
import com.mealzy.app.data.Meal
import com.mealzy.app.data.MealTypes
import com.mealzy.app.domain.Portion
import com.mealzy.app.ui.Router
import com.mealzy.app.ui.common.AppDialog
import com.mealzy.app.ui.common.AppToast
import com.mealzy.app.ui.common.BottomNav
import com.mealzy.app.ui.common.DayPicker
import com.mealzy.app.ui.common.MealListView
import com.mealzy.app.ui.common.collectWhileStarted
import com.mealzy.app.ui.common.dayLabel
import com.mealzy.app.ui.common.formatFullDate
import com.mealzy.app.ui.common.screenViewModel
import java.time.LocalDate
import kotlin.math.roundToInt

/** Meal PLANNING page: choose a date, then add / edit / delete meals for it. */
class PlannerActivity : AppCompatActivity() {

    private class TypeTile(
        val circle: TextView,
        val label: TextView,
        val tintRes: Int,
        val accentRes: Int
    )

    private val viewModel by screenViewModel {
        val date = intent.getStringExtra("date")
            ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
        PlannerViewModel(
            it.meals, it.onlineFoods, it.isOnline, date, intent.getStringExtra("mealType")
        )
    }

    /** Set when arriving from Home: that meal's card is scrolled into view and outlined once. */
    private var highlightMealId: String? = null

    private lateinit var typeTiles: Map<String, TypeTile>
    private lateinit var foodAdapter: FoodAdapter
    private lateinit var suggestionAdapter: SuggestionAdapter
    private lateinit var mealList: MealListView
    private lateinit var svLog: ScrollView
    private lateinit var etSearchFood: EditText
    private lateinit var rvSuggestions: RecyclerView

    /** The open bottom sheet, if any. */
    private var sheet: BottomSheetDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_planner)
        padForHeader()

        svLog = findViewById(R.id.svLog)
        etSearchFood = findViewById(R.id.etSearchFood)
        rvSuggestions = findViewById(R.id.rvSuggestions)

        setupCategories()
        setupFoods()
        setupSearch()
        setupDateNavigator()
        mealList = MealListView(
            container = findViewById(R.id.llPlanned),
            manage = true,
            onEdit = ::showEditSheet,
            onDelete = ::confirmDelete
        )
        findViewById<Button>(R.id.btnAddFood).setOnClickListener { showCustomFoodDialog() }
        BottomNav.setup(this, BottomNav.Tab.LOG_MEAL)

        // Only when arriving, not again after a rotation.
        if (savedInstanceState == null) {
            highlightMealId = intent.getStringExtra("mealId")
            if (intent.getBooleanExtra("focusSearch", false)) focusSearchBar()
        }

        collectWhileStarted(viewModel.state, ::render)
        collectWhileStarted(viewModel.dayMeals) { meals -> meals?.let(::renderMeals) }
        collectWhileStarted(viewModel.events, ::onEvent)
    }

    override fun onStart() {
        super.onStart()
        Router.requireSignIn(this)
        viewModel.refreshToday()
    }

    override fun onDestroy() {
        sheet?.dismiss()
        super.onDestroy()
    }

    /** The green header runs under the status bar, so the top inset goes on it, not on the root. */
    private fun padForHeader() {
        val header = findViewById<View>(R.id.flLogHeader)
        val headerTop = header.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, 0, bars.right, bars.bottom)
            header.setPadding(
                header.paddingLeft, headerTop + bars.top, header.paddingRight, header.paddingBottom
            )
            insets
        }
        // White status bar icons stay readable on the green.
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    /** Puts the cursor in the search bar and opens the keyboard. */
    private fun focusSearchBar() {
        etSearchFood.post {
            etSearchFood.requestFocus()
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(etSearchFood, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    // ---------- Setup ----------

    private fun setupDateNavigator() {
        val dayPicker = DayPicker(this, viewModel::selectDate)
        findViewById<View>(R.id.btnLogPrevDay).setOnClickListener { viewModel.moveDays(-1) }
        findViewById<View>(R.id.btnLogNextDay).setOnClickListener { viewModel.moveDays(1) }
        findViewById<View>(R.id.btnLogPickDate).setOnClickListener {
            dayPicker.show(viewModel.state.value.date)
        }
    }

    private fun setupFoods() {
        foodAdapter = FoodAdapter { food -> showQuantitySheet(food, Portion.Unit.SERVINGS) }
        val rvFoods = findViewById<RecyclerView>(R.id.rvFoods)
        rvFoods.layoutManager = LinearLayoutManager(this)
        rvFoods.adapter = foodAdapter
        findViewById<Button>(R.id.btnLoadMoreFoods).setOnClickListener { viewModel.showMoreFoods() }
    }

    private fun setupSearch() {
        suggestionAdapter = SuggestionAdapter { suggestion ->
            viewModel.hideSuggestions()
            hideKeyboard()
            showQuantitySheet(
                suggestion.food,
                if (suggestion.online) Portion.Unit.GRAMS else Portion.Unit.SERVINGS
            )
        }
        rvSuggestions.layoutManager = LinearLayoutManager(this)
        rvSuggestions.adapter = suggestionAdapter

        etSearchFood.doAfterTextChanged { viewModel.search(it.toString()) }
        etSearchFood.setOnEditorActionListener { _, actionId, _ ->
            val search = actionId == EditorInfo.IME_ACTION_SEARCH
            if (search) hideKeyboard()
            search
        }
    }

    private fun setupCategories() {
        typeTiles = mapOf(
            MealTypes.BREAKFAST to TypeTile(
                findViewById(R.id.circleBreakfast), findViewById(R.id.labelBreakfast),
                R.color.mealzy_amber_tint, R.color.mealzy_amber
            ),
            MealTypes.LUNCH to TypeTile(
                findViewById(R.id.circleLunch), findViewById(R.id.labelLunch),
                R.color.mealzy_mint, R.color.mealzy_green
            ),
            MealTypes.DINNER to TypeTile(
                findViewById(R.id.circleDinner), findViewById(R.id.labelDinner),
                R.color.mealzy_teal_tint, R.color.mealzy_teal
            ),
            MealTypes.SNACKS to TypeTile(
                findViewById(R.id.circleSnacks), findViewById(R.id.labelSnacks),
                R.color.mealzy_coral_tint, R.color.mealzy_coral
            )
        )

        mapOf(
            MealTypes.BREAKFAST to R.id.btnBreakfast,
            MealTypes.LUNCH to R.id.btnLunch,
            MealTypes.DINNER to R.id.btnDinner,
            MealTypes.SNACKS to R.id.btnSnacks
        ).forEach { (type, id) ->
            findViewById<View>(id).setOnClickListener { viewModel.selectType(type) }
        }
    }

    /**
     * Selected type gets a ring in its accent colour drawn INSIDE the circle (as a foreground),
     * so nothing grows past the view bounds and the border can't be clipped. No scaling.
     */
    private fun highlightCategory(selectedType: String) {
        typeTiles.forEach { (type, tile) ->
            val selected = type == selectedType
            val accent = ContextCompat.getColor(this, tile.accentRes)

            tile.circle.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(this, tile.tintRes))
            tile.circle.scaleX = 1f
            tile.circle.scaleY = 1f
            tile.circle.foreground = if (selected) {
                GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setStroke(dp(3), accent)
                }
            } else {
                null
            }

            tile.label.setTextColor(
                ContextCompat.getColor(this, if (selected) R.color.mealzy_text else R.color.mealzy_muted)
            )
            tile.label.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    // ---------- Rendering ----------

    private fun render(state: PlannerUiState) {
        val fullDate = formatFullDate(state.date)
        findViewById<TextView>(R.id.tvLogDayLabel).text = dayLabel(state.date, state.today)
        findViewById<TextView>(R.id.tvLogDate).text = fullDate
        findViewById<TextView>(R.id.tvRecentTitle).text = "Meals for $fullDate"
        highlightCategory(state.mealType)

        foodAdapter.submit(state.foods)
        findViewById<View>(R.id.btnLoadMoreFoods).visibility =
            if (state.hasMoreFoods) View.VISIBLE else View.GONE

        suggestionAdapter.submit(state.suggestions)
        rvSuggestions.visibility = if (state.suggestions.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun renderMeals(meals: List<Meal>) {
        mealList.highlightId = highlightMealId
        mealList.submit(meals)
        findViewById<View>(R.id.tvRecentEmpty).visibility =
            if (meals.isEmpty()) View.VISIBLE else View.GONE
        scrollToHighlighted()
    }

    /** Scrolls the card opened from Home into view once; later changes draw it normally. */
    private fun scrollToHighlighted() {
        val row = highlightMealId?.let(mealList::viewFor) ?: return
        highlightMealId = null

        row.post {
            val rect = Rect()
            row.getDrawingRect(rect)
            svLog.offsetDescendantRectToMyCoords(row, rect)
            svLog.smoothScrollTo(0, (rect.top - dp(140)).coerceAtLeast(0))
        }
    }

    private fun onEvent(event: PlannerEvent) = when (event) {
        is PlannerEvent.Planned -> AppToast.success(this, "Planned ${event.name} for ${event.mealType}")
        PlannerEvent.Deleted -> AppToast.success(this, "Meal deleted")
        is PlannerEvent.Updated -> {
            editSheetOf(event.mealId)?.dismiss()
            AppToast.success(this, "Meal updated")
        }
        is PlannerEvent.UpdateFailed -> {
            editSheetOf(event.mealId)?.onSaveFailed()
            AppToast.error(this, "Update failed: ${event.cause.message}")
        }
        is PlannerEvent.PlanFailed ->
            AppToast.error(this, "Unable to plan meal: ${event.cause.message}")
        is PlannerEvent.DeleteFailed ->
            AppToast.error(this, "Delete failed: ${event.cause.message}")
        is PlannerEvent.LoadFailed ->
            AppToast.error(this, "Unable to load meals: ${event.cause.message}")
    }

    // ---------- Sheets and dialogs ----------

    private fun open(newSheet: BottomSheetDialog) {
        sheet?.dismiss()
        sheet = newSheet
        newSheet.show()
    }

    /** The open edit sheet, if it is the one of this meal. */
    private fun editSheetOf(mealId: String): EditMealSheet? =
        (sheet as? EditMealSheet)?.takeIf { it.meal.id == mealId }

    private fun showQuantitySheet(food: FoodItem, unit: Portion.Unit) =
        open(QuantitySheet(this, food, unit, viewModel.state.value.mealType, viewModel::plan))

    private fun showEditSheet(meal: Meal) = open(
        EditMealSheet(
            this, meal,
            onSave = { name, kcal, type -> viewModel.update(meal, name, kcal, type) },
            onDelete = { confirmDelete(meal) }
        )
    )

    private fun confirmDelete(meal: Meal) = AppDialog.confirmDelete(
        this, "Delete meal?", "\"${meal.name}\" will be removed from your plan."
    ) { viewModel.delete(meal) }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(etSearchFood.windowToken, 0)
    }

    private fun showCustomFoodDialog() {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 20, 50, 0)

        val etName = EditText(this)
        etName.hint = "Food name"
        etName.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        etName.setSingleLine()

        val etKcal = EditText(this)
        etKcal.hint = "Calories (kcal)"
        etKcal.inputType = InputType.TYPE_CLASS_NUMBER
        etKcal.setSingleLine()

        layout.addView(etName)
        layout.addView(etKcal)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Add custom meal")
            .setView(layout)
            .setPositiveButton("Add", null) // overridden below so invalid input keeps it open
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = etName.text.toString().trim()
                val kcal = etKcal.kcalOrNull()

                when {
                    name.isEmpty() ->
                        Toast.makeText(this, "Please enter a food name", Toast.LENGTH_SHORT).show()
                    kcal == null ->
                        Toast.makeText(this, kcalRangeMessage(), Toast.LENGTH_SHORT).show()
                    else -> {
                        viewModel.plan(name, kcal)
                        dialog.dismiss()
                    }
                }
            }
        }
        dialog.show()
    }
}
