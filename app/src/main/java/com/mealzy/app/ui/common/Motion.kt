package com.mealzy.app.ui.common

import android.animation.ValueAnimator
import android.transition.ChangeBounds
import android.transition.Fade
import android.transition.TransitionManager
import android.transition.TransitionSet
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.ProgressBar
import android.widget.TextView
import com.mealzy.app.R
import java.time.LocalDate

/**
 * The app's animations. They are short, never delay a tap, and only run when something changed.
 * Android skips them by itself when the person turned animations off.
 */
object Motion {

    private const val QUICK_MS = 220L
    private const val COUNT_MS = 600L
    private const val SLIDE_DP = 32

    /** Counts from the number on screen, or from [start] when there is none yet, to [value]. */
    fun countTo(view: TextView, value: Int, start: Int = 0, animate: Boolean = true) =
        run(view, value, view.text.toString().replace(",", "").toIntOrNull() ?: start, animate) {
            view.text = formatInt(it)
        }

    /** Fills or empties a progress ring in step with [countTo]. */
    fun fillTo(ring: ProgressBar, value: Int, animate: Boolean = true) =
        run(ring, value, ring.progress, animate) { ring.progress = it }

    private fun run(view: View, value: Int, from: Int, animate: Boolean, show: (Int) -> Unit) {
        val shown = view.getTag(R.id.motion_value) as? Int
        if (shown == value) return
        (view.getTag(R.id.motion_animator) as? ValueAnimator)?.cancel()
        view.setTag(R.id.motion_value, value)
        if (!animate) {
            show(value)
            return
        }
        val animator = ValueAnimator.ofInt(from, value).apply {
            duration = COUNT_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { show(it.animatedValue as Int) }
        }
        view.setTag(R.id.motion_animator, animator)
        animator.start()
    }

    /** Slides [view] in from the side the person is moving toward: [direction] 1 is forward, -1 is back. */
    fun slideIn(view: View, direction: Int) {
        view.animate().cancel()
        view.alpha = 0f
        view.translationX = SLIDE_DP * view.resources.displayMetrics.density * direction
        view.animate().alpha(1f).translationX(0f)
            .setDuration(QUICK_MS).setInterpolator(DecelerateInterpolator()).start()
    }

    /** Slides [view] when it changes to another [date]. Not the first time. */
    fun slideToDay(view: View, date: LocalDate) {
        val shown = view.getTag(R.id.motion_value) as? LocalDate
        view.setTag(R.id.motion_value, date)
        if (shown != null && shown != date) slideIn(view, date.compareTo(shown).coerceIn(-1, 1))
    }

    /** Grows [view] into its normal size. It never gets bigger than that, so nothing is cut off. */
    fun growIn(view: View, from: Float) {
        view.animate().cancel()
        view.scaleX = from
        view.scaleY = from
        view.animate().scaleX(1f).scaleY(1f)
            .setDuration(QUICK_MS).setInterpolator(DecelerateInterpolator()).start()
    }

    /** Call right before adding, removing or moving views in [scene]: they glide to their new places. */
    fun animateChanges(scene: ViewGroup) {
        TransitionManager.beginDelayedTransition(scene, TransitionSet().apply {
            addTransition(Fade(Fade.OUT))
            addTransition(ChangeBounds())
            addTransition(Fade(Fade.IN))
            duration = QUICK_MS
            interpolator = DecelerateInterpolator()
        })
    }
}
