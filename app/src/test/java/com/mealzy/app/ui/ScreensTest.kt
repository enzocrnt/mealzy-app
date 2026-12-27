package com.mealzy.app.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.NumberPicker
import android.widget.TextView
import com.mealzy.app.FakeContainer
import com.mealzy.app.R
import com.mealzy.app.TestApp
import com.mealzy.app.meal
import com.mealzy.app.ui.auth.LoginActivity
import com.mealzy.app.ui.auth.RegisterActivity
import com.mealzy.app.ui.history.HistoryActivity
import com.mealzy.app.ui.home.HomeActivity
import com.mealzy.app.ui.onboarding.OnboardingActivity
import com.mealzy.app.ui.planner.PlannerActivity
import com.mealzy.app.ui.profile.EditProfileActivity
import com.mealzy.app.ui.profile.ProfileActivity
import com.mealzy.app.ui.splash.SplashActivity
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowDialog

/** Opens the real screens on a simulated phone, with fake data, and uses them like a person would. */
@RunWith(RobolectricTestRunner::class)
class ScreensTest {

    private val today = LocalDate.now()
    private val app: FakeContainer = (RuntimeEnvironment.getApplication() as TestApp).container

    private inline fun <reified A : Activity> open(intent: Intent? = null): ActivityController<A> =
        Robolectric.buildActivity(A::class.java, intent).setup().also { settle() }

    private fun settle(ms: Long = 1000) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    private fun Activity.text(id: Int) = findViewById<TextView>(id).text.toString()
    private fun Activity.click(id: Int) { findViewById<View>(id).performClick(); settle() }
    private fun Activity.next(): String? = shadowOf(this).nextStartedActivity?.component?.className

    private fun View.all(): Sequence<View> = sequence {
        yield(this@all)
        if (this@all is ViewGroup) for (i in 0 until childCount) yieldAll(getChildAt(i).all())
    }

    private fun Activity.shows(text: String) =
        window.decorView.all().any { it is TextView && it.isShown && text in it.text }

    private fun dialogView(id: Int): View = ShadowDialog.getLatestDialog().findViewById(id)

    private fun Activity.savePicture(name: String) {
        val view = window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val file = File("build/screenshots/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun addMeals() {
        app.meals.all.value = listOf(
            meal("a", today, 350, "Tapsilog", "Breakfast", consumed = true),
            meal("b", today, 420, "Chicken adobo with rice", "Lunch"),
            meal("c", today.minusDays(1), 1650, "Pancit canton", "Dinner", consumed = true),
            meal("d", today.minusDays(2), 2100, "Lechon", "Dinner", consumed = true)
        )
    }

    @Test
    fun splashOpensTheRightScreen() {
        assertEquals(HomeActivity::class.java.name, open<SplashActivity>().get().next())

        app.users.profile.value = app.users.profile.value.copy(completed = false)
        assertEquals(OnboardingActivity::class.java.name, open<SplashActivity>().get().next())

        app.auth.signOut()
        assertEquals(LoginActivity::class.java.name, open<SplashActivity>().get().next())
    }

    @Test
    fun splashOffersARetryWhenTheProfileCannotLoad() {
        app.users.readError = IOException("offline")
        val splash = open<SplashActivity>().get()
        assertNull(splash.next())

        app.users.readError = null
        dialogView(R.id.btnDialogConfirm).performClick()
        settle()
        assertEquals(HomeActivity::class.java.name, splash.next())
    }

    @Test
    fun closingTheSplashDoesNotReopenTheApp() {
        val splash = Robolectric.buildActivity(SplashActivity::class.java).setup()
        splash.pause().stop().destroy()
        settle()
        assertNull(splash.get().next())
    }

    @Test
    fun loginOpensHome() {
        app.auth.signOut()
        val login = open<LoginActivity>().get()
        login.savePicture("login")
        login.findViewById<EditText>(R.id.etEmail).setText("ana@example.com")
        login.findViewById<EditText>(R.id.etPassword).setText("secret1")
        login.click(R.id.btnLogin)
        assertEquals(HomeActivity::class.java.name, login.next())
    }

    @Test
    fun registerOpensOnboarding() {
        app.auth.signOut()
        val register = open<RegisterActivity>().get()
        register.savePicture("register")
        mapOf(
            R.id.etRegFullName to "Ana Reyes", R.id.etRegEmail to "ana@example.com",
            R.id.etRegUsername to "ana", R.id.etRegPassword to "secret1", R.id.etConfirmPassword to "secret1"
        ).forEach { (id, text) -> register.findViewById<EditText>(id).setText(text) }
        register.click(R.id.btnRegister)
        assertTrue(app.users.created.isEmpty()) // terms not accepted yet

        register.click(R.id.cbTerms)
        register.click(R.id.btnRegister)
        assertEquals(OnboardingActivity::class.java.name, register.next())
    }

    @Test
    fun onboardingKeepsAnswersThroughARotationAndSaves() {
        val controller = open<OnboardingActivity>()
        controller.get().click(R.id.cardFemale)
        controller.get().click(R.id.btnInfosNext)
        controller.get().findViewById<NumberPicker>(R.id.npAge).value = 30 // not a user scroll: age stays 20
        controller.recreate()
        settle()

        val screen = controller.get()
        assertEquals("2 / 6", screen.text(R.id.tvInfosStep))
        screen.click(R.id.btnInfosNext)
        screen.click(R.id.btnInfosNext)
        screen.findViewById<ViewGroup>(R.id.llActivityOptions).getChildAt(2).performClick()
        screen.click(R.id.btnInfosNext)
        screen.click(R.id.cardLose)
        assertTrue(screen.shows("This gives you about"))
        screen.savePicture("onboarding_goal")
        screen.click(R.id.btnInfosNext)
        screen.savePicture("onboarding_summary")
        assertEquals("Finish", screen.text(R.id.btnInfosNext))
        screen.click(R.id.btnInfosNext)

        assertEquals("Female", app.users.savedPlans.single().first.body.gender)
        assertEquals(SplashActivity::class.java.name, screen.next())
    }

    @Test
    fun homeShowsProgressAndConsumesAMeal() {
        addMeals()
        val home = open<HomeActivity>().get()
        assertEquals("Hi, Ana 👋", home.text(R.id.tvGreeting))
        assertEquals("350", home.text(R.id.txtTotalCalories))
        assertEquals("1,450", home.text(R.id.txtRemainingCalories))
        home.savePicture("home")

        home.window.decorView.all().first { it is Button && it.text == "Consume" }.performClick()
        settle()
        assertEquals("770", home.text(R.id.txtTotalCalories))
        assertEquals("2 of 2 consumed", home.text(R.id.tvMealCount))

        home.click(R.id.btnPrevDay)
        assertEquals("1,650", home.text(R.id.txtTotalCalories))
    }

    @Test
    fun plannerAddsEditsAndDeletes() {
        addMeals()
        val planner = open<PlannerActivity>().get()
        planner.savePicture("planner")
        planner.click(R.id.btnDinner)
        planner.window.decorView.all().first { it.id == R.id.btnItemAddFood && it.isShown }.performClick()
        settle()
        dialogView(R.id.chipQ4).performClick() // 2 servings
        dialogView(R.id.btnQtyAdd).performClick()
        settle()
        val added = app.meals.all.value.last()
        assertEquals("Dinner", added.mealType)
        assertTrue(added.name.endsWith("× 2"))
        assertTrue(planner.shows(added.name))

        planner.window.decorView.all().first { it.id == R.id.btnPlanEdit }.performClick()
        settle()
        (dialogView(R.id.etEditMealKcal) as EditText).setText("500")
        dialogView(R.id.btnEditSave).performClick()
        settle()
        assertEquals(500, app.meals.all.value.first { it.id == "a" }.kcal)
        assertTrue(!ShadowDialog.getLatestDialog().isShowing)

        planner.window.decorView.all().first { it.id == R.id.btnPlanDelete }.performClick()
        settle()
        dialogView(R.id.btnDialogConfirm).performClick()
        settle()
        assertTrue(app.meals.all.value.none { it.id == "a" })
    }

    @Test
    fun aFailedEditKeepsTheSheetOpen() {
        addMeals()
        val planner = open<PlannerActivity>().get()
        planner.window.decorView.all().first { it.id == R.id.btnPlanEdit }.performClick()
        settle()
        app.meals.writeError = IOException("denied")
        dialogView(R.id.btnEditSave).performClick()
        settle()
        assertTrue(ShadowDialog.getLatestDialog().isShowing)
        assertTrue(dialogView(R.id.btnEditSave).isEnabled)
    }

    @Test
    fun savingOneMealLeavesAnotherMealsSheetOpen() {
        addMeals()
        val planner = open<PlannerActivity>().get()
        val edits = planner.window.decorView.all().filter { it.id == R.id.btnPlanEdit }.toList()
        val pending = CompletableDeferred<Unit>()
        app.meals.beforeWrite = { pending.await() }
        edits[0].performClick()
        dialogView(R.id.btnEditSave).performClick()
        ShadowDialog.getLatestDialog().dismiss()
        edits[1].performClick()
        pending.complete(Unit)
        settle()
        assertTrue(ShadowDialog.getLatestDialog().isShowing)
    }

    @Test
    fun aFailedConsumeCanBeRetried() {
        addMeals()
        app.meals.writeError = IOException("denied")
        val home = open<HomeActivity>().get()
        fun consume() = home.window.decorView.all().first { it is Button && it.text == "Consume" }
        consume().performClick()
        settle()
        assertTrue(consume().isEnabled)
    }

    @Test
    fun historyListsDays() {
        addMeals()
        val history = open<HistoryActivity>().get()
        assertTrue(history.shows("1,650 / 1,800 kcal"))
        assertTrue(history.shows("2,100 / 1,800 kcal"))
        history.savePicture("history")
    }

    @Test
    fun profileShowsTheGoalAndLogsOut() {
        val profile = open<ProfileActivity>().get()
        assertEquals("Moderately Active · lose 0.25 kg/week", profile.text(R.id.tvProfilePlan))
        assertEquals("58.5", profile.text(R.id.tvStatWeight))
        profile.savePicture("profile")
        profile.click(R.id.btnLogout)
        assertEquals(LoginActivity::class.java.name, profile.next())
    }

    @Test
    fun editProfileKeepsTypedTextThroughARotationAndSaves() {
        val controller = open<EditProfileActivity>()
        controller.get().savePicture("edit_profile")
        assertEquals("58.5", controller.get().text(R.id.etEditWeight))
        controller.get().findViewById<EditText>(R.id.etEditWeight).setText("57")
        controller.recreate()
        settle()

        assertEquals("57", controller.get().text(R.id.etEditWeight))
        controller.get().click(R.id.btnSaveProfile)
        assertEquals(57.0, app.users.savedPlans.single().first.body.weightKg, 0.0)
        assertTrue(controller.get().isFinishing)
    }

    @Test
    fun signedOutUsersAreSentToLogin() {
        app.auth.signOut()
        assertEquals(LoginActivity::class.java.name, open<HomeActivity>().get().next())
        assertEquals(LoginActivity::class.java.name, open<HistoryActivity>().get().next())
    }
}
