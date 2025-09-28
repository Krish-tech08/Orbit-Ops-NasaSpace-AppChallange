package com.example.orbitops


import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import kotlin.math.*
import kotlin.random.Random

class StarfieldView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class Star(
        var x: Float,
        var y: Float,
        var z: Float,
        var prevX: Float,
        var prevY: Float,
        var speed: Float,
        var brightness: Float,
        var color: Int
    )

    private val stars = mutableListOf<Star>()
    private val starCount = 200
    private val maxZ = 1000f
    private val starSpeed = 2f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var centerX = 0f
    private var centerY = 0f
    private var isAnimating = false

    private var animationJob: Job? = null
    private val animationScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // Colors from OrbitOps theme
    private val neonCyan = ContextCompat.getColor(context, R.color.neon_cyan)
    private val neonPurple = ContextCompat.getColor(context, R.color.neon_purple)
    private val neonOrange = ContextCompat.getColor(context, R.color.neon_orange)
    private val white = Color.WHITE

    private val starColors = listOf(white, neonCyan, neonPurple, neonOrange)

    init {
        paint.style = Paint.Style.FILL
        trailPaint.style = Paint.Style.STROKE
        trailPaint.strokeWidth = 1f

        initializeStars()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        centerX = w / 2f
        centerY = h / 2f

        // Reinitialize stars with new dimensions
        initializeStars()
    }

    private fun initializeStars() {
        stars.clear()

        repeat(starCount) {
            val star = Star(
                x = Random.nextFloat() * width - centerX,
                y = Random.nextFloat() * height - centerY,
                z = Random.nextFloat() * maxZ,
                prevX = 0f,
                prevY = 0f,
                speed = starSpeed * (0.5f + Random.nextFloat()),
                brightness = Random.nextFloat(),
                color = starColors[Random.nextInt(starColors.size)]
            )

            // Calculate screen position
            if (star.z > 0) {
                star.prevX = (star.x / star.z) * width + centerX
                star.prevY = (star.y / star.z) * height + centerY
            }

            stars.add(star)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (width == 0 || height == 0) return

        // Draw stars
        stars.forEach { star ->
            if (star.z <= 0) return@forEach

            // Calculate screen position
            val screenX = (star.x / star.z) * width + centerX
            val screenY = (star.y / star.z) * height + centerY

            // Only draw stars within screen bounds (with some margin)
            if (screenX < -50 || screenX > width + 50 ||
                screenY < -50 || screenY > height + 50) {
                return@forEach
            }

            // Calculate star size based on distance (closer = bigger)
            val size = (1f - star.z / maxZ) * 4f + 1f
            val alpha = (star.brightness * (1f - star.z / maxZ) * 255).toInt().coerceIn(0, 255)

            // Set color with alpha
            paint.color = Color.argb(alpha,
                Color.red(star.color),
                Color.green(star.color),
                Color.blue(star.color))

            // Draw star
            canvas.drawCircle(screenX, screenY, size, paint)

            // Draw motion trail for fast-moving stars
            if (star.speed > 1.5f && star.z < maxZ * 0.7f) {
                trailPaint.color = Color.argb((alpha * 0.3f).toInt(),
                    Color.red(star.color),
                    Color.green(star.color),
                    Color.blue(star.color))

                canvas.drawLine(star.prevX, star.prevY, screenX, screenY, trailPaint)
            }

            // Store current position for next frame trail
            star.prevX = screenX
            star.prevY = screenY
        }
    }

    fun startAnimation() {
        if (isAnimating) return

        isAnimating = true
        animationJob = animationScope.launch {
            while (isAnimating) {
                updateStars()
                invalidate()
                delay(16) // ~60 FPS
            }
        }
    }

    fun pauseAnimation() {
        isAnimating = false
    }

    fun resumeAnimation() {
        if (!isAnimating) {
            startAnimation()
        }
    }

    fun stopAnimation() {
        isAnimating = false
        animationJob?.cancel()
    }

    private fun updateStars() {
        if (width == 0 || height == 0) return

        stars.forEach { star ->
            // Move star towards camera
            star.z -= star.speed

            // Reset star if it goes behind camera or off screen
            if (star.z <= 0) {
                resetStar(star)
            }
        }
    }

    private fun resetStar(star: Star) {
        // Place star at random position far away
        star.x = (Random.nextFloat() - 0.5f) * width * 2
        star.y = (Random.nextFloat() - 0.5f) * height * 2
        star.z = maxZ

        // Random properties for variety
        star.speed = starSpeed * (0.5f + Random.nextFloat() * 1.5f)
        star.brightness = 0.3f + Random.nextFloat() * 0.7f
        star.color = starColors[Random.nextInt(starColors.size)]

        // Calculate initial screen position
        if (star.z > 0) {
            star.prevX = (star.x / star.z) * width + centerX
            star.prevY = (star.y / star.z) * height + centerY
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopAnimation()
        animationScope.cancel()
    }
}