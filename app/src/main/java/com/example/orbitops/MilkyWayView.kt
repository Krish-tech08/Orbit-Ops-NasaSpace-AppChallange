package com.example.orbitops


import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import com.example.orbitops.R
import kotlin.math.*
import kotlin.random.Random


class MilkyWayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class Star(
        val x: Float,
        val y: Float,
        val baseSize: Float,
        val brightness: Float,
        val starClass: StarClass,
        val name: String,
        val magnitude: Float,
        val temperature: Int,
        val distance: Float,
        var currentAlpha: Float = 1f,
        val twinkleSpeed: Float,
        var pulsePhase: Float = 0f,
        var isSelected: Boolean = false,
        val baseBrightness: Float
    )

    private data class Planet(
        val centerX: Float,
        val centerY: Float,
        val orbitRadius: Float,
        val baseSize: Float,
        val color: Int,
        val orbitSpeed: Float,
        val name: String,
        val type: PlanetType,
        var currentAngle: Float = 0f,
        var glowIntensity: Float = 1f,
        var isSelected: Boolean = false
    )

    private data class StarPlate(
        val star: Star,
        val plateRect: RectF = RectF(),
        var isVisible: Boolean = false,
        var fadeAlpha: Float = 0f
    )

    enum class StarClass(val color: Int, val displayName: String, val brightnessMultiplier: Float) {
        O_CLASS(Color.parseColor("#E6F0FF"), "O-Type Giant", 2.5f), // Much brighter blue-white
        B_CLASS(Color.parseColor("#D4E4FF"), "B-Type", 2.2f), // Brighter blue-white
        A_CLASS(Color.parseColor("#F0F4FF"), "A-Type", 2.0f), // Bright white
        F_CLASS(Color.parseColor("#FFFEF8"), "F-Type", 1.8f), // Bright yellow-white
        G_CLASS(Color.parseColor("#FFFCE0"), "G-Type (Sun-like)", 1.6f), // Bright yellow
        K_CLASS(Color.parseColor("#FFE4B5"), "K-Type", 1.4f), // Bright orange
        M_CLASS(Color.parseColor("#FFCC80"), "M-Type Red Dwarf", 1.2f) // Bright red-orange
    }

    enum class PlanetType(val displayName: String) {
        TERRESTRIAL("Terrestrial"),
        GAS_GIANT("Gas Giant"),
        ICE_GIANT("Ice Giant"),
        DWARF_PLANET("Dwarf Planet")
    }

    private var scaleFactor = 1f
    private var panX = 0f
    private var panY = 0f

    private val minScale = 0.05f
    private val maxScale = 20f

    private val galaxyWidth = 20000f
    private val galaxyHeight = 20000f

    private val stars = mutableListOf<Star>()
    private val planets = mutableListOf<Planet>()
    private val starPlates = mutableListOf<StarPlate>()
    private var selectedObject: Any? = null

    // Matrix for efficient transformations
    private val transformMatrix = Matrix()
    private val inverseMatrix = Matrix()

    // Enhanced paint objects with bloom effects
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val starBloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val starCoronaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val planetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val planetGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.neon_cyan)
        style = Paint.Style.FILL
        alpha = 180
    }

    private val plateStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.neon_cyan)
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private val plateTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 24f
        typeface = Typeface.DEFAULT_BOLD
    }

    // Enhanced background with subtle nebula effect
    private val backgroundPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.space_black)
    }

    private val nebulaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    // Particle effect for selections
    private val selectionParticles = mutableListOf<Particle>()

    private data class Particle(
        var x: Float,
        var y: Float,
        val vx: Float,
        val vy: Float,
        var life: Float,
        val maxLife: Float,
        val color: Int
    )

    // Gesture detectors
    private val scaleDetector = ScaleGestureDetector(context, ScaleListener())
    private val gestureDetector = GestureDetector(context, GestureListener())

    // Animation properties
    private var lastFrameTime = System.currentTimeMillis()
    private val animationTime = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = Long.MAX_VALUE
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            updateCelestialObjects()
            updateParticles()
            updateStarPlates()
            postInvalidateOnAnimation()
        }
    }

    // Real star names for variety
    private val starNames = arrayOf(
        "Sirius", "Canopus", "Rigel", "Arcturus", "Vega", "Capella", "Rigel", "Procyon",
        "Achernar", "Betelgeuse", "Hadar", "Altair", "Acrux", "Aldebaran", "Antares",
        "Spica", "Pollux", "Fomalhaut", "Deneb", "Mimosa", "Regulus", "Adhara",
        "Castor", "Gacrux", "Bellatrix", "Elnath", "Miaplacidus", "Alnilam",
        "Gamma Vel", "Alnair", "Alioth", "Alnitak", "Dubhe", "Mirfak", "Wezen",
        "Sargas", "Kaus Australis", "Avior", "Alkaid", "Menkalinan", "Atria",
        "Alhena", "Peacock", "Alsephina", "Mirzam", "Polaris", "Alphard",
        "Mintaka", "Scheat", "Almaak", "Rasalgethi", "Tau Ceti", "Wolf 359"
    )

    private val planetNames = arrayOf(
        "Kepler-442b", "TRAPPIST-1d", "Proxima Centauri b", "Gliese 667Cc",
        "Kepler-186f", "HD 40307g", "Tau Ceti e", "Gliese 163c", "HD 85512b",
        "Kepler-62f", "Gliese 581d", "Kepler-438b"
    )

    init {
        generateEnhancedGalaxy()
        animationTime.start()
    }

    private fun generateEnhancedGalaxy() {
        stars.clear()
        planets.clear()
        starPlates.clear()

        val numStars = 12000
        for (i in 0 until numStars) {
            val x = Random.nextFloat() * galaxyWidth
            val y = Random.nextFloat() * galaxyHeight

            // Realistic star class distribution
            val starClass = when {
                Random.nextFloat() < 0.00003f -> StarClass.O_CLASS
                Random.nextFloat() < 0.0013f -> StarClass.B_CLASS
                Random.nextFloat() < 0.006f -> StarClass.A_CLASS
                Random.nextFloat() < 0.03f -> StarClass.F_CLASS
                Random.nextFloat() < 0.076f -> StarClass.G_CLASS
                Random.nextFloat() < 0.121f -> StarClass.K_CLASS
                else -> StarClass.M_CLASS
            }

            // Enhanced base sizes - made larger and more prominent
            val baseSize = when(starClass) {
                StarClass.O_CLASS -> Random.nextFloat() * 12f + 8f // Much larger
                StarClass.B_CLASS -> Random.nextFloat() * 10f + 6f
                StarClass.A_CLASS -> Random.nextFloat() * 8f + 4f
                StarClass.F_CLASS -> Random.nextFloat() * 6f + 3f
                StarClass.G_CLASS -> Random.nextFloat() * 5f + 2.5f
                StarClass.K_CLASS -> Random.nextFloat() * 4f + 2f
                StarClass.M_CLASS -> Random.nextFloat() * 3f + 1.5f // Even red dwarfs are more visible
            }

            // Enhanced brightness - much brighter base values
            val brightness = Random.nextFloat() * 0.4f + 0.8f // Range: 0.8-1.2 instead of 0.3-1.0
            val baseBrightness = starClass.brightnessMultiplier * (Random.nextFloat() * 0.5f + 1.0f)

            val twinkleSpeed = Random.nextFloat() * 1.5f + 0.8f // Slightly more active twinkling
            val name = if (Random.nextFloat() < 0.15f) starNames[Random.nextInt(starNames.size)] else "Star-${i + 1}"
            val magnitude = Random.nextFloat() * 12f - 3f // Brighter magnitude range

            val temperature = when(starClass) {
                StarClass.O_CLASS -> Random.nextInt(10000) + 30000
                StarClass.B_CLASS -> Random.nextInt(10000) + 10000
                StarClass.A_CLASS -> Random.nextInt(2500) + 7500
                StarClass.F_CLASS -> Random.nextInt(1500) + 6000
                StarClass.G_CLASS -> Random.nextInt(800) + 5200
                StarClass.K_CLASS -> Random.nextInt(1700) + 3700
                StarClass.M_CLASS -> Random.nextInt(1200) + 2400
            }
            val distance = Random.nextFloat() * 1000f + 1f

            val star = Star(x, y, baseSize, brightness, starClass, name, magnitude, temperature, distance, brightness, twinkleSpeed, baseBrightness = baseBrightness)
            stars.add(star)
            starPlates.add(StarPlate(star))
        }

        // Generate enhanced planets
        val numPlanets = 25 // Increased from 20
        for (i in 0 until numPlanets) {
            val centerX = Random.nextFloat() * galaxyWidth
            val centerY = Random.nextFloat() * galaxyHeight
            val orbitRadius = Random.nextFloat() * 300f + 100f
            val baseSize = Random.nextFloat() * 30f + 20f // Slightly larger

            val planetType = PlanetType.values()[Random.nextInt(PlanetType.values().size)]
            val color = when(planetType) {
                PlanetType.TERRESTRIAL -> Color.parseColor("#9FCC9F") // Brighter green
                PlanetType.GAS_GIANT -> Color.parseColor("#FFE55C") // Brighter gold
                PlanetType.ICE_GIANT -> Color.parseColor("#6495ED") // Brighter blue
                PlanetType.DWARF_PLANET -> Color.parseColor("#CD853F") // Brighter brown
            }

            val orbitSpeed = Random.nextFloat() * 0.03f + 0.01f
            val startAngle = Random.nextFloat() * 2 * PI.toFloat()
            val name = planetNames[Random.nextInt(planetNames.size)]

            planets.add(Planet(centerX, centerY, orbitRadius, baseSize, color, orbitSpeed, name, planetType, startAngle))
        }
    }

    /**
     * Enhanced celestial object updates with more complex animations
     */
    private fun updateCelestialObjects() {
        val currentTime = System.currentTimeMillis()
        val deltaTime = (currentTime - lastFrameTime) / 1000f
        lastFrameTime = currentTime

        // Enhanced star twinkling with much brighter effects
        stars.forEach { star ->
            // More dynamic twinkling with higher brightness baseline
            val twinkle = sin(currentTime * star.twinkleSpeed * 0.001f) * 0.3f + 0.85f // Range: 0.55-1.15
            star.currentAlpha = (star.brightness * star.baseBrightness * twinkle).coerceIn(0.3f, 1.5f) // Allow over-brightness
            star.pulsePhase += deltaTime * star.twinkleSpeed
        }

        // Enhanced planet orbital movement with brighter glow variations
        planets.forEach { planet ->
            planet.currentAngle += planet.orbitSpeed * deltaTime * 60f
            if (planet.currentAngle > 2 * PI) {
                planet.currentAngle -= (2 * PI).toFloat()
            }
            planet.glowIntensity = sin(currentTime * 0.002f) * 0.4f + 0.9f // Brighter glow range
        }
    }

    private fun updateParticles() {
        val deltaTime = 16f / 1000f // Assume 60fps
        selectionParticles.removeAll { particle ->
            particle.x += particle.vx * deltaTime
            particle.y += particle.vy * deltaTime
            particle.life -= deltaTime
            particle.life <= 0
        }
    }

    private fun updateStarPlates() {
        starPlates.forEach { plate ->
            if (plate.isVisible && plate.fadeAlpha < 1f) {
                plate.fadeAlpha = (plate.fadeAlpha + 0.05f).coerceAtMost(1f)
            } else if (!plate.isVisible && plate.fadeAlpha > 0f) {
                plate.fadeAlpha = (plate.fadeAlpha - 0.05f).coerceAtLeast(0f)
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Clear background with enhanced space effect
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)

        // Add subtle nebula background effect
        drawNebulaBackground(canvas)

        // Apply transformations using matrix
        canvas.save()

        transformMatrix.reset()
        transformMatrix.postScale(scaleFactor, scaleFactor)
        transformMatrix.postTranslate(panX, panY)
        canvas.setMatrix(transformMatrix)

        // Calculate visible bounds for culling
        transformMatrix.invert(inverseMatrix)
        val viewBounds = RectF(0f, 0f, width.toFloat(), height.toFloat())
        inverseMatrix.mapRect(viewBounds)

        // Draw celestial objects with enhanced rendering
        drawEnhancedStars(canvas, viewBounds)
        drawEnhancedPlanets(canvas, viewBounds)
        drawSelectionParticles(canvas)

        canvas.restore()

        // Draw UI elements (plates) in screen coordinates
        drawStarPlates(canvas)
    }

    /**
     * Add subtle nebula background for depth
     */
    private fun drawNebulaBackground(canvas: Canvas) {
        val currentTime = System.currentTimeMillis()

        // Create subtle moving nebula clouds
        for (i in 0 until 8) {
            val offsetX = sin(currentTime * 0.0001f + i) * 100f
            val offsetY = cos(currentTime * 0.00008f + i * 0.7f) * 80f

            nebulaPaint.shader = RadialGradient(
                width * 0.2f + offsetX + i * width * 0.15f,
                height * 0.3f + offsetY + i * height * 0.2f,
                width * 0.4f,
                intArrayOf(
                    Color.argb(15, 100, 50, 200), // Very subtle purple
                    Color.argb(8, 50, 100, 255),  // Very subtle blue
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )

            canvas.drawCircle(
                width * 0.2f + offsetX + i * width * 0.15f,
                height * 0.3f + offsetY + i * height * 0.2f,
                width * 0.4f,
                nebulaPaint
            )
        }
    }

    /**
     * Enhanced star rendering with spectacular brightness and bloom effects
     */
    private fun drawEnhancedStars(canvas: Canvas, viewBounds: RectF) {
        stars.forEach { star ->
            if (star.x >= viewBounds.left - 50f && star.x <= viewBounds.right + 50f &&
                star.y >= viewBounds.top - 50f && star.y <= viewBounds.bottom + 50f) {

                // Enhanced size scaling with more dramatic zoom effects
                val scaledSize = star.baseSize * (1f + scaleFactor * 0.8f)
                val brightness = star.currentAlpha

                // Enhanced color with better saturation
                val starColor = star.starClass.color
                val red = Color.red(starColor)
                val green = Color.green(starColor)
                val blue = Color.blue(starColor)

                // Draw corona effect for brighter stars (outermost layer)
                if (brightness > 0.7f && scaledSize > 3f) {
                    starCoronaPaint.color = Color.argb(
                        (brightness * 40).toInt(),
                        (red * 1.2f).toInt().coerceAtMost(255),
                        (green * 1.2f).toInt().coerceAtMost(255),
                        (blue * 1.2f).toInt().coerceAtMost(255)
                    )
                    canvas.drawCircle(star.x, star.y, scaledSize * 4f, starCoronaPaint)
                }

                // Draw bloom effect (middle layer) - enhanced brightness
                if (brightness > 0.4f) {
                    starBloomPaint.color = Color.argb(
                        (brightness * 120).toInt().coerceAtMost(255),
                        red,
                        green,
                        blue
                    )
                    canvas.drawCircle(star.x, star.y, scaledSize * 2.5f, starBloomPaint)
                }

                // Secondary bloom for extra brightness
                if (brightness > 0.6f) {
                    starBloomPaint.color = Color.argb(
                        (brightness * 80).toInt(),
                        (red * 1.1f).toInt().coerceAtMost(255),
                        (green * 1.1f).toInt().coerceAtMost(255),
                        (blue * 1.1f).toInt().coerceAtMost(255)
                    )
                    canvas.drawCircle(star.x, star.y, scaledSize * 1.8f, starBloomPaint)
                }

                // Main star core - much brighter
                starPaint.color = Color.argb(
                    255, // Always full alpha for the core
                    (red * brightness).toInt().coerceAtMost(255),
                    (green * brightness).toInt().coerceAtMost(255),
                    (blue * brightness).toInt().coerceAtMost(255)
                )
                canvas.drawCircle(star.x, star.y, scaledSize, starPaint)

                // Inner bright core for the brightest stars
                if (brightness > 0.8f) {
                    starPaint.color = Color.argb(
                        255,
                        255,
                        255,
                        255
                    )
                    canvas.drawCircle(star.x, star.y, scaledSize * 0.6f, starPaint)
                }

                // Selection highlight with enhanced visibility
                if (star.isSelected) {
                    starBloomPaint.color = ContextCompat.getColor(context, R.color.neon_cyan)
                    starBloomPaint.alpha = 150
                    canvas.drawCircle(star.x, star.y, scaledSize * 3f, starBloomPaint)

                    // Pulsing selection ring
                    val pulseIntensity = sin(System.currentTimeMillis() * 0.005f) * 0.3f + 0.7f
                    starBloomPaint.alpha = (pulseIntensity * 200).toInt()
                    canvas.drawCircle(star.x, star.y, scaledSize * 2.2f, starBloomPaint)
                }

                // Bright stars get additional coronas at high zoom
                if (scaleFactor > 3f && star.magnitude < 1f) {
                    starBloomPaint.color = Color.argb(
                        30,
                        255,
                        255,
                        255
                    )
                    canvas.drawCircle(star.x, star.y, scaledSize * 6f, starBloomPaint)
                }
            }
        }
    }

    /**
     * Enhanced planet rendering with improved glow effects
     */
    private fun drawEnhancedPlanets(canvas: Canvas, viewBounds: RectF) {
        planets.forEach { planet ->
            val currentX = planet.centerX + cos(planet.currentAngle) * planet.orbitRadius
            val currentY = planet.centerY + sin(planet.currentAngle) * planet.orbitRadius

            val glowPadding = planet.baseSize * 4f
            if (currentX >= viewBounds.left - glowPadding && currentX <= viewBounds.right + glowPadding &&
                currentY >= viewBounds.top - glowPadding && currentY <= viewBounds.bottom + glowPadding) {

                val scaledSize = planet.baseSize * (1f + scaleFactor * 0.4f)

                // Enhanced glow with more intense pulsing
                planetGlowPaint.color = planet.color
                val glowAlpha = (planet.glowIntensity * 120).toInt() // Increased from 80

                // Multiple glow layers for better effect
                planetGlowPaint.alpha = (glowAlpha * 0.2f).toInt()
                canvas.drawCircle(currentX, currentY, scaledSize * 4f, planetGlowPaint)

                planetGlowPaint.alpha = (glowAlpha * 0.4f).toInt()
                canvas.drawCircle(currentX, currentY, scaledSize * 3f, planetGlowPaint)

                planetGlowPaint.alpha = (glowAlpha * 0.7f).toInt()
                canvas.drawCircle(currentX, currentY, scaledSize * 2f, planetGlowPaint)

                // Main planet - brighter
                planetPaint.color = planet.color
                planetPaint.alpha = 255
                canvas.drawCircle(currentX, currentY, scaledSize, planetPaint)

                // Enhanced selection ring
                if (planet.isSelected) {
                    val selectionColor = ContextCompat.getColor(context, R.color.neon_cyan)
                    planetGlowPaint.color = selectionColor
                    planetGlowPaint.alpha = 200
                    canvas.drawCircle(currentX, currentY, scaledSize * 1.8f, planetGlowPaint)

                    // Pulsing outer ring
                    val pulseIntensity = sin(System.currentTimeMillis() * 0.004f) * 0.4f + 0.6f
                    planetGlowPaint.alpha = (pulseIntensity * 150).toInt()
                    canvas.drawCircle(currentX, currentY, scaledSize * 2.5f, planetGlowPaint)
                }
            }
        }
    }

    private fun drawSelectionParticles(canvas: Canvas) {
        selectionParticles.forEach { particle ->
            starPaint.color = particle.color
            starPaint.alpha = ((particle.life / particle.maxLife) * 255).toInt()
            canvas.drawCircle(particle.x, particle.y, 4f, starPaint) // Slightly larger particles
        }
    }

    private fun drawStarPlates(canvas: Canvas) {
        starPlates.forEach { plate ->
            if (plate.fadeAlpha > 0f) {
                val star = plate.star

                // Convert galaxy coordinates to screen coordinates
                val points = floatArrayOf(star.x, star.y)
                transformMatrix.mapPoints(points)
                val screenX = points[0]
                val screenY = points[1]

                // Only draw if on screen
                if (screenX >= -200 && screenX <= width + 200 && screenY >= -200 && screenY <= height + 200) {
                    val plateWidth = 320f // Slightly wider
                    val plateHeight = 130f

                    plate.plateRect.set(
                        screenX + 30f,
                        screenY - plateHeight/2f,
                        screenX + plateWidth,
                        screenY + plateHeight/2f
                    )

                    // Draw plate background with enhanced styling
                    platePaint.alpha = (plate.fadeAlpha * 200).toInt() // More opaque
                    canvas.drawRoundRect(plate.plateRect, 12f, 12f, platePaint)

                    // Draw plate border
                    plateStrokePaint.alpha = (plate.fadeAlpha * 255).toInt()
                    plateStrokePaint.strokeWidth = 3f // Thicker border
                    canvas.drawRoundRect(plate.plateRect, 12f, 12f, plateStrokePaint)

                    // Draw text with better visibility
                    plateTextPaint.alpha = (plate.fadeAlpha * 255).toInt()
                    plateTextPaint.textSize = 20f
                    plateTextPaint.setShadowLayer(2f, 1f, 1f, Color.BLACK) // Add text shadow
                    canvas.drawText(star.name, screenX + 45f, screenY - 25f, plateTextPaint)

                    plateTextPaint.textSize = 16f
                    canvas.drawText(star.starClass.displayName, screenX + 45f, screenY - 5f, plateTextPaint)
                    canvas.drawText("${star.temperature}K", screenX + 45f, screenY + 12f, plateTextPaint)
                    canvas.drawText("${String.format("%.1f", star.distance)} ly", screenX + 45f, screenY + 29f, plateTextPaint)
                    plateTextPaint.clearShadowLayer() // Remove shadow for next frame
                }
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val scaleHandled = scaleDetector.onTouchEvent(event)
        val gestureHandled = gestureDetector.onTouchEvent(event)
        return scaleHandled || gestureHandled || super.onTouchEvent(event)
    }

    /**
     * Enhanced scale listener with better zoom focus
     */
    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val previousScale = scaleFactor
            scaleFactor *= detector.scaleFactor
            scaleFactor = scaleFactor.coerceIn(minScale, maxScale)

            val focusX = detector.focusX
            val focusY = detector.focusY

            val scaleChange = scaleFactor / previousScale
            panX = focusX + (panX - focusX) * scaleChange
            panY = focusY + (panY - focusY) * scaleChange

            // Show/hide star plates based on zoom level
            updatePlateVisibility()

            invalidate()
            return true
        }
    }

    /**
     * Enhanced gesture listener with click detection
     */
    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            handleTap(e.x, e.y)
            return true
        }

        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float
        ): Boolean {
            panX -= distanceX
            panY -= distanceY

            val maxPanX = galaxyWidth * scaleFactor
            val maxPanY = galaxyHeight * scaleFactor
            val minPanX = -maxPanX
            val minPanY = -maxPanY

            panX = panX.coerceIn(minPanX, maxPanX)
            panY = panY.coerceIn(minPanY, maxPanY)

            invalidate()
            return true
        }
    }

    private fun handleTap(screenX: Float, screenY: Float) {
        // Convert screen coordinates to galaxy coordinates
        val points = floatArrayOf(screenX, screenY)
        inverseMatrix.mapPoints(points)
        val galaxyX = points[0]
        val galaxyY = points[1]

        // Find closest star or planet
        var closestStar: Star? = null
        var closestPlanet: Planet? = null
        var minStarDistance = Float.MAX_VALUE
        var minPlanetDistance = Float.MAX_VALUE

        // Check stars with enhanced hit detection for better visibility
        stars.forEach { star ->
            val distance = sqrt((star.x - galaxyX).pow(2) + (star.y - galaxyY).pow(2))
            val hitRadius = star.baseSize * (1f + scaleFactor * 0.8f) + 30f // Increased hit radius
            if (distance < hitRadius && distance < minStarDistance) {
                closestStar = star
                minStarDistance = distance
            }
        }

        // Check planets with enhanced hit detection
        planets.forEach { planet ->
            val currentX = planet.centerX + cos(planet.currentAngle) * planet.orbitRadius
            val currentY = planet.centerY + sin(planet.currentAngle) * planet.orbitRadius
            val distance = sqrt((currentX - galaxyX).pow(2) + (currentY - galaxyY).pow(2))
            val hitRadius = planet.baseSize * (1f + scaleFactor * 0.4f) + 35f // Increased hit radius
            if (distance < hitRadius && distance < minPlanetDistance) {
                closestPlanet = planet
                minPlanetDistance = distance
            }
        }

        // Select the closest object
        clearSelections()

        if (minStarDistance < minPlanetDistance && closestStar != null) {
            selectStar(closestStar!!, screenX, screenY)
        } else if (closestPlanet != null) {
            selectPlanet(closestPlanet!!, screenX, screenY)
        }
    }

    private fun selectStar(star: Star, screenX: Float, screenY: Float) {
        star.isSelected = true
        selectedObject = star

        // Find corresponding plate and show it
        starPlates.find { it.star == star }?.isVisible = true

        // Create enhanced selection particles
        createSelectionParticles(screenX, screenY, star.starClass.color)
    }

    private fun selectPlanet(planet: Planet, screenX: Float, screenY: Float) {
        planet.isSelected = true
        selectedObject = planet

        // Create enhanced selection particles
        createSelectionParticles(screenX, screenY, planet.color)
    }

    private fun clearSelections() {
        stars.forEach { it.isSelected = false }
        planets.forEach { it.isSelected = false }
        starPlates.forEach { it.isVisible = false }
        selectedObject = null
    }

    private fun createSelectionParticles(x: Float, y: Float, color: Int) {
        // Convert screen coordinates to galaxy coordinates for particles
        val points = floatArrayOf(x, y)
        inverseMatrix.mapPoints(points)

        // Create more particles with enhanced visibility
        repeat(20) { // Increased from 12
            val angle = (it * 18f) * PI / 180f
            val speed = Random.nextFloat() * 80f + 50f // Faster particles
            selectionParticles.add(
                Particle(
                    x = points[0],
                    y = points[1],
                    vx = cos(angle).toFloat() * speed,
                    vy = sin(angle).toFloat() * speed,
                    life = 1.5f, // Longer lasting
                    maxLife = 1.5f,
                    color = color
                )
            )
        }
    }

    private fun updatePlateVisibility() {
        // Show plates when zoomed in enough - lowered threshold for better UX
        val shouldShowPlates = scaleFactor > 2f // Reduced from 3f
        if (!shouldShowPlates) {
            starPlates.forEach { it.isVisible = false }
        }
    }

    // Public API methods with enhanced functionality
    fun zoomTo(scale: Float, centerX: Float = width / 2f, centerY: Float = height / 2f) {
        val previousScale = scaleFactor
        scaleFactor = scale.coerceIn(minScale, maxScale)

        val scaleChange = scaleFactor / previousScale
        panX = centerX + (panX - centerX) * scaleChange
        panY = centerY + (panY - centerY) * scaleChange

        updatePlateVisibility()
        invalidate()
    }

    fun panTo(x: Float, y: Float) {
        panX = x
        panY = y
        invalidate()
    }

    fun resetView() {
        scaleFactor = 1f
        panX = 0f
        panY = 0f
        clearSelections()
        invalidate()
    }

    fun getCurrentZoomLevel(): Float = scaleFactor

    fun getSelectedObject(): Any? = selectedObject

    // Enhanced method to get bright stars in current view
    fun getBrightStarsInView(): List<Star> {
        transformMatrix.invert(inverseMatrix)
        val viewBounds = RectF(0f, 0f, width.toFloat(), height.toFloat())
        inverseMatrix.mapRect(viewBounds)

        return stars.filter { star ->
            star.x >= viewBounds.left && star.x <= viewBounds.right &&
                    star.y >= viewBounds.top && star.y <= viewBounds.bottom &&
                    star.magnitude < 3f // Only bright stars
        }.sortedBy { it.magnitude }
    }

    // Method to focus on brightest star in view
    fun focusOnBrightestStar() {
        val brightStars = getBrightStarsInView()
        if (brightStars.isNotEmpty()) {
            val brightestStar = brightStars.first()

            // Convert star position to screen center
            val targetX = width / 2f - brightestStar.x * scaleFactor
            val targetY = height / 2f - brightestStar.y * scaleFactor

            panTo(targetX, targetY)

            // Auto-select the star
            clearSelections()
            brightestStar.isSelected = true
            selectedObject = brightestStar
            starPlates.find { it.star == brightestStar }?.isVisible = true
        }
    }

    // Method to increase overall brightness (can be called from outside)
    fun setBrightnessMultiplier(multiplier: Float) {
        stars.forEach { star ->
            star.currentAlpha = (star.brightness * star.baseBrightness * multiplier).coerceIn(0.3f, 2f)
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animationTime.cancel()
    }
}