package com.mealzy.app.ui.profile

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.annotation.ArrayRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.mealzy.app.R
import com.mealzy.app.data.UserProfile
import com.mealzy.app.domain.CalorieCalculator
import com.mealzy.app.domain.GoalPlanner
import com.mealzy.app.domain.ProfileLimits
import com.mealzy.app.ui.Router
import com.mealzy.app.ui.common.AppDialog
import com.mealzy.app.ui.common.AppToast
import com.mealzy.app.ui.common.WeightLossWarning
import com.mealzy.app.ui.common.collectWhileStarted
import com.mealzy.app.ui.common.formatInt
import com.mealzy.app.ui.common.formatNumber
import com.mealzy.app.ui.common.paceRangeMessage
import com.mealzy.app.ui.common.padForSystemBars
import com.mealzy.app.ui.common.screenViewModel
import com.mealzy.app.ui.common.showPaceFeedback
import com.mealzy.app.ui.common.showPaceRangeError
import kotlin.math.abs

class EditProfileActivity : AppCompatActivity() {

    private val viewModel by screenViewModel { EditProfileViewModel(it.users) }

    // Same order as the first four items of @array/speed_options; the fifth item is "Custom pace".
    private val speedValues = doubleArrayOf(0.25, 0.5, 0.75, 1.0)
    private val customIndex = speedValues.size

    private lateinit var etName: EditText
    private lateinit var etAge: EditText
    private lateinit var spGender: Spinner
    private lateinit var etWeight: EditText
    private lateinit var etHeight: EditText
    private lateinit var spGoal: Spinner
    private lateinit var llPace: View
    private lateinit var spSpeed: Spinner
    private lateinit var etCustomPace: EditText
    private lateinit var tvPaceInfo: TextView
    private lateinit var spActivity: Spinner
    private lateinit var btnSave: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_edit_profile)
        padForSystemBars()

        etName = findViewById(R.id.etEditName)
        etAge = findViewById(R.id.etEditAge)
        spGender = findViewById(R.id.spEditGender)
        etWeight = findViewById(R.id.etEditWeight)
        etHeight = findViewById(R.id.etEditHeight)
        spGoal = findViewById(R.id.spEditGoal)
        llPace = findViewById(R.id.llEditPace)
        spSpeed = findViewById(R.id.spEditSpeed)
        etCustomPace = findViewById(R.id.etEditCustomPace)
        tvPaceInfo = findViewById(R.id.tvEditPaceInfo)
        spActivity = findViewById(R.id.spEditActivity)
        btnSave = findViewById(R.id.btnSaveProfile)

        findViewById<ImageButton>(R.id.btnEditBack).setOnClickListener { finish() }
        btnSave.setOnClickListener { viewModel.save(readForm()) }

        // Anything that changes the maintenance calories or the pace refreshes the live message.
        etAge.doAfterTextChanged { refreshPace() }
        etWeight.doAfterTextChanged { refreshPace() }
        etHeight.doAfterTextChanged { refreshPace() }
        etCustomPace.doAfterTextChanged { refreshPace() }
        spGender.onPick { refreshPace() }
        spGoal.onPick { refreshPace() }
        spSpeed.onPick { refreshPace() }
        spActivity.onPick { refreshPace() }

        collectWhileStarted(viewModel.state) { state ->
            if (state.profile != null && !viewModel.prefilled) {
                viewModel.prefilled = true
                prefill(state.profile)
            }
            btnSave.isEnabled = state.canSave
            refreshPace()
        }
        collectWhileStarted(viewModel.events, ::onEvent)
    }

    override fun onStart() {
        super.onStart()
        Router.requireSignIn(this)
    }

    private fun Spinner.onPick(action: () -> Unit) {
        onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) =
                action()

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    // ---------- Form ----------

    private fun prefill(profile: UserProfile) {
        etName.setText(profile.fullName)
        profile.age?.let { etAge.setText(it.toString()) }
        profile.weightKg?.let { etWeight.setText(formatNumber(it)) }
        profile.heightCm?.let { etHeight.setText(formatNumber(it)) }

        spGender.setSelection(indexInArray(R.array.gender_options, profile.gender))
        spActivity.setSelection(indexInArray(R.array.activity_options, profile.activityLevel))
        spGoal.setSelection(
            indexInArray(R.array.goal_options, profile.goalType ?: CalorieCalculator.GOAL_MAINTAIN)
        )

        val pace = profile.weeklySpeed?.takeIf { it > 0 } ?: DEFAULT_PACE
        val preset = speedValues.indexOfFirst { abs(it - pace) < 0.001 }
        spSpeed.setSelection(if (preset >= 0) preset else customIndex)
        if (preset < 0) etCustomPace.setText(formatNumber(pace))
    }

    private fun indexInArray(@ArrayRes arrayId: Int, value: String?): Int =
        resources.getStringArray(arrayId).indexOf(value).coerceAtLeast(0)

    private fun readForm() = ProfileForm(
        name = etName.text.toString(),
        gender = spGender.selectedItem.toString(),
        age = etAge.text.toString().trim().toIntOrNull(),
        heightCm = etHeight.text.toString().trim().toDoubleOrNull(),
        weightKg = etWeight.text.toString().trim().toDoubleOrNull(),
        activityLevel = spActivity.selectedItem.toString(),
        goalType = spGoal.selectedItem.toString(),
        pace = speedValues.getOrNull(spSpeed.selectedItemPosition)
            ?: GoalPlanner.parsePace(etCustomPace.text.toString())
    )

    /** Live message under the pace: what it gives, or why it is risky or not allowed. */
    private fun refreshPace() {
        val form = readForm()
        llPace.visibility = if (form.hasPace) View.VISIBLE else View.GONE
        etCustomPace.visibility =
            if (spSpeed.selectedItemPosition == customIndex) View.VISIBLE else View.GONE

        val plan = form.plan()
        when {
            !form.hasPace -> tvPaceInfo.visibility = View.GONE
            form.pace == null -> tvPaceInfo.showPaceRangeError()
            plan == null -> tvPaceInfo.visibility = View.GONE
            else -> tvPaceInfo.showPaceFeedback(plan)
        }
    }

    // ---------- Results ----------

    private fun onEvent(event: EditProfileEvent) = when (event) {
        is EditProfileEvent.Invalid -> AppToast.warning(this, messageFor(event.problem))
        is EditProfileEvent.Blocked -> AppDialog.notice(
            this, "⚠️", "This goal isn't available",
            getString(event.block.message, event.block.limit)
        )
        is EditProfileEvent.ConfirmLowTarget ->
            WeightLossWarning.show(this, event.plan.targetKcal, event.plan.floorKcal) {
                viewModel.save(event.form, confirmed = true)
            }
        is EditProfileEvent.Saved -> {
            AppToast.postNext("Profile updated. New daily goal: ${formatInt(event.targetKcal)} kcal")
            finish()
        }
        is EditProfileEvent.SaveFailed ->
            AppToast.error(this, "Unable to save: ${event.cause.message}")
        is EditProfileEvent.LoadFailed ->
            AppToast.error(this, "Unable to load profile: ${event.cause.message}")
    }

    private fun messageFor(problem: ProfileProblem): String = when (problem) {
        ProfileProblem.NAME -> "Please enter your name"
        ProfileProblem.MISSING_FIELDS -> "Please complete all fields"
        ProfileProblem.AGE ->
            "Please enter an age between ${ProfileLimits.AGE_MIN} and ${ProfileLimits.AGE_MAX}"
        ProfileProblem.WEIGHT ->
            "Please enter a weight between ${formatNumber(ProfileLimits.WEIGHT_MIN)} and " +
                "${formatNumber(ProfileLimits.WEIGHT_MAX)} kg"
        ProfileProblem.HEIGHT ->
            "Please enter a height between ${ProfileLimits.HEIGHT_MIN} and ${ProfileLimits.HEIGHT_MAX} cm"
        ProfileProblem.PACE -> paceRangeMessage()
    }

    private companion object {
        const val DEFAULT_PACE = 0.5
    }
}
