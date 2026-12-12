package com.example.commonsneedsphoto.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.view.MotionEvent
import android.view.animation.DecelerateInterpolator
import org.osmdroid.views.MapView
import kotlin.math.abs
import kotlin.math.atan2

/**
 * [MapView] can already draw a rotated map, but osmdroid has no gesture for it:
 * its multi-touch controller only pans and zooms. This subclass reads the angle
 * between two pointers and feeds it to [setMapOrientation], while letting the
 * event continue to the stock view so pinch-zoom and pan keep working.
 *
 * The rotation is around the screen centre, because that is where osmdroid
 * rotates the canvas; the compass button always points north relative to the
 * current orientation.
 */
internal class RotatingMapView(context: Context) : MapView(context) {

    /** Called on every orientation change, including north-up animation frames. */
    var onOrientationChanged: ((Float) -> Unit)? = null

    /** Called when a rotation gesture or the north-up animation has finished. */
    var onOrientationSettled: (() -> Unit)? = null

    private var orientationAnimator: ValueAnimator? = null
    private var firstPointerId = INVALID_POINTER
    private var secondPointerId = INVALID_POINTER
    private var gestureStartAngle = 0f
    private var gestureStartOrientation = 0f
    private var rotating = false

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> cancelOrientationAnimation()
            MotionEvent.ACTION_POINTER_DOWN -> beginRotationIfPossible(event)
            MotionEvent.ACTION_MOVE -> updateRotation(event)
            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                finishRotation()
            else -> Unit
        }
        return super.dispatchTouchEvent(event)
    }

    override fun setMapOrientation(degrees: Float) {
        setMapOrientation(degrees, true)
    }

    override fun setMapOrientation(degrees: Float, forceRedraw: Boolean) {
        super.setMapOrientation(normalizeOrientation(degrees), forceRedraw)
        onOrientationChanged?.invoke(mapOrientation)
    }

    /** Animates the map back to north-up along the shortest way. */
    fun animateToNorthUp() {
        cancelOrientationAnimation()
        val start = mapOrientation
        val delta = shortestAngleDelta(start, 0f)
        if (abs(delta) <= NORTH_SNAP_DEGREES) {
            setMapOrientation(0f)
            onOrientationSettled?.invoke()
            return
        }

        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ORIENTATION_ANIMATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                setMapOrientation(start + delta * animation.animatedFraction)
            }
            addListener(
                object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        if (animation !== orientationAnimator) return
                        orientationAnimator = null
                        if (mapOrientation != 0f) setMapOrientation(0f)
                        onOrientationSettled?.invoke()
                    }
                },
            )
        }
        orientationAnimator = animator
        animator.start()
    }

    override fun onDetachedFromWindow() {
        cancelOrientationAnimation()
        super.onDetachedFromWindow()
    }

    private fun beginRotationIfPossible(event: MotionEvent) {
        if (event.pointerCount != 2) {
            // A third finger turns this into a pan/zoom gesture, not a twist.
            finishRotation()
            return
        }
        firstPointerId = event.getPointerId(0)
        secondPointerId = event.getPointerId(1)
        gestureStartAngle = angleBetweenPointers(event) ?: return
        gestureStartOrientation = mapOrientation
        rotating = false
    }

    private fun updateRotation(event: MotionEvent) {
        if (firstPointerId == INVALID_POINTER || secondPointerId == INVALID_POINTER) return
        val currentAngle = angleBetweenPointers(event) ?: return
        if (!rotating) {
            if (abs(shortestAngleDelta(gestureStartAngle, currentAngle)) <
                ROTATION_START_DEGREES
            ) {
                return
            }
            // Drop the pre-threshold part of the twist so the map starts moving
            // smoothly instead of jumping by the threshold angle.
            rotating = true
            gestureStartAngle = currentAngle
            gestureStartOrientation = mapOrientation
        }
        val delta = shortestAngleDelta(gestureStartAngle, currentAngle)
        setMapOrientation(gestureStartOrientation + delta)
    }

    private fun finishRotation() {
        if (firstPointerId == INVALID_POINTER) return
        val wasRotating = rotating
        firstPointerId = INVALID_POINTER
        secondPointerId = INVALID_POINTER
        rotating = false
        if (!wasRotating) return

        // A tiny leftover angle looks like a mistake; make it exactly north-up.
        if (abs(shortestAngleDelta(mapOrientation, 0f)) <= NORTH_SNAP_DEGREES) {
            setMapOrientation(0f)
        }
        onOrientationSettled?.invoke()
    }

    private fun angleBetweenPointers(event: MotionEvent): Float? {
        val first = event.findPointerIndex(firstPointerId)
        val second = event.findPointerIndex(secondPointerId)
        if (first < 0 || second < 0) return null
        val dx = event.getX(second) - event.getX(first)
        val dy = event.getY(second) - event.getY(first)
        if (dx == 0f && dy == 0f) return null
        return Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    }

    private fun cancelOrientationAnimation() {
        val animator = orientationAnimator ?: return
        // Remove the listener first: cancel() would otherwise report "settled"
        // for an animation the user interrupted by touching the map.
        animator.removeAllListeners()
        animator.cancel()
        orientationAnimator = null
    }
}

private const val INVALID_POINTER = -1
private const val ROTATION_START_DEGREES = 8f
private const val NORTH_SNAP_DEGREES = 2f
private const val ORIENTATION_ANIMATION_MS = 350L
