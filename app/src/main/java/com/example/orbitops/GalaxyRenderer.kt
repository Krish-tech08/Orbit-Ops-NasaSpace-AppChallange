package com.example.orbitops


import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*
// Removed: import kotlin.random.Random
import java.util.Random // Added this line


class GalaxyRenderer(private val context: Context) : GLSurfaceView.Renderer {
    // Changed this line
    private val random = java.util.Random()
    // Matrix arrays for transformations
    private val mvpMatrix = FloatArray(16)
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val rotationMatrix = FloatArray(16)

    // Galaxy rendering properties
    private var galaxyProgram: Int = 0
    private var starProgram: Int = 0

    private lateinit var galaxyVertices: FloatBuffer
    private lateinit var starVertices: FloatBuffer
    private lateinit var galaxyIndices: ShortBuffer

    // Galaxy parameters
    private val starCount = 50000
    private val spiralArms = 2
    private val coreRadius = 0.1f
    private val diskRadius = 2.0f

    // Camera and interaction
    private var zoom = 3.0f
    private var rotationX = 0f
    private var rotationY = 0f
    private var autoRotationSpeed = 0.5f
    private var isAutoRotating = true
    private var isARMode = false
    private var isGalaxyLoaded = false

    // Touch handling
    private var previousX = 0f
    private var previousY = 0f

    // Time for animation
    private var time = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        // Set clear color to space black
        GLES20.glClearColor(0.05f, 0.05f, 0.1f, 1.0f)

        // Enable depth testing
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)

        // Initialize shaders and galaxy geometry
        initializeShaders()
        generateGalaxyGeometry()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)

        val ratio = width.toFloat() / height.toFloat()
        Matrix.frustumM(projectionMatrix, 0, -ratio, ratio, -1f, 1f, 1f, 10f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (!isGalaxyLoaded) return

        // Update time for animations
        time += 0.016f // ~60 FPS

        // Set up camera
        Matrix.setLookAtM(
            viewMatrix, 0,
            0f, 0f, zoom,
            0f, 0f, 0f,
            0f, 1f, 0f
        )

        // Apply rotations
        Matrix.setIdentityM(modelMatrix, 0)

        if (isAutoRotating) {
            rotationY += autoRotationSpeed
        }

        Matrix.rotateM(modelMatrix, 0, rotationX, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, rotationY, 0f, 1f, 0f)

        // Combine matrices
        val tempMatrix = FloatArray(16)
        Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, tempMatrix, 0)

        // Render galaxy
        renderGalaxy()
        renderStars()
    }

    private fun initializeShaders() {
        val galaxyVertexShader = """
            attribute vec4 a_Position;
            attribute vec4 a_Color;
            attribute float a_Size;
            uniform mat4 u_MVPMatrix;
            uniform float u_Time;
            varying vec4 v_Color;
            
            void main() {
                // Add subtle animation to star positions
                vec4 animatedPos = a_Position;
                animatedPos.x += sin(u_Time * 0.1 + a_Position.z * 10.0) * 0.001;
                animatedPos.y += cos(u_Time * 0.1 + a_Position.x * 10.0) * 0.001;
                
                gl_Position = u_MVPMatrix * animatedPos;
                gl_PointSize = a_Size * (3.0 / gl_Position.w);
                v_Color = a_Color;
            }
        """.trimIndent()

        val galaxyFragmentShader = """
            precision mediump float;
            varying vec4 v_Color;
            
            void main() {
                // Create star-like points with glow effect
                vec2 coord = gl_PointCoord - vec2(0.5, 0.5);
                float dist = length(coord);
                float alpha = 1.0 - smoothstep(0.0, 0.5, dist);
                alpha = alpha * alpha; // Sharper falloff
                
                gl_FragColor = vec4(v_Color.rgb, v_Color.a * alpha);
            }
        """.trimIndent()

        val starVertexShader = """
            attribute vec4 a_Position;
            attribute vec4 a_Color;
            attribute float a_Size;
            uniform mat4 u_MVPMatrix;
            uniform float u_Time;
            varying vec4 v_Color;
            
            void main() {
                vec4 animatedPos = a_Position;
                // Gentle twinkling effect
                float twinkle = sin(u_Time * 2.0 + a_Position.x * 100.0) * 0.3 + 0.7;
                
                gl_Position = u_MVPMatrix * animatedPos;
                gl_PointSize = a_Size * twinkle * (2.0 / gl_Position.w);
                v_Color = a_Color;
            }
        """.trimIndent()

        val starFragmentShader = """
            precision mediump float;
            varying vec4 v_Color;
            
            void main() {
                vec2 coord = gl_PointCoord - vec2(0.5, 0.5);
                float dist = length(coord);
                
                // Create cross-shaped star effect
                float horizontal = 1.0 - smoothstep(0.0, 0.1, abs(coord.y));
                float vertical = 1.0 - smoothstep(0.0, 0.1, abs(coord.x));
                float center = 1.0 - smoothstep(0.0, 0.3, dist);
                
                float alpha = max(max(horizontal, vertical) * 0.7, center);
                gl_FragColor = vec4(v_Color.rgb, v_Color.a * alpha);
            }
        """.trimIndent()

        galaxyProgram = createProgram(galaxyVertexShader, galaxyFragmentShader)
        starProgram = createProgram(starVertexShader, starFragmentShader)
    }

    private fun createProgram(vertexShaderCode: String, fragmentShaderCode: String): Int {
        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexShaderCode)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderCode)

        return GLES20.glCreateProgram().also { program ->
            GLES20.glAttachShader(program, vertexShader)
            GLES20.glAttachShader(program, fragmentShader)
            GLES20.glLinkProgram(program)
        }
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, shaderCode)
            GLES20.glCompileShader(shader)
        }
    }

    private fun generateGalaxyGeometry() {
        val vertices = mutableListOf<Float>()
        val stars = mutableListOf<Float>()
        val indices = mutableListOf<Short>()

        // Generate Andromeda-like spiral galaxy
        for (i in 0 until starCount) {
            val t = i.toFloat() / starCount
            val radius = coreRadius + (diskRadius - coreRadius) * sqrt(t)

            // Create spiral arms
            val armOffset = (i % spiralArms) * (2 * PI / spiralArms)
            val spiralAngle = armOffset + radius * 3.0 // Spiral tightness
            val armVariation = random.nextFloat() * 0.5f - 0.25f // Changed Random.nextFloat() to random.nextFloat()

            val angle = spiralAngle + armVariation
            val x = (radius * cos(angle)).toFloat()
            val y = (radius * sin(angle)).toFloat()

            // Add vertical distribution (galaxy thickness)
            val z = random.nextGaussian().toFloat() * 0.05f * (1f - t + 0.1f)

            // Position
            vertices.addAll(listOf(x, y, z))

            // Color based on position and stellar population
            val distanceFromCenter = sqrt(x * x + y * y + z * z)
            val coreInfluence = exp(-distanceFromCenter * 5f)

            // Core: older, redder stars
            // Disk: younger, bluer stars
            val red = 0.8f + coreInfluence * 0.2f
            val green = 0.6f + (1f - coreInfluence) * 0.4f
            val blue = 0.4f + (1f - coreInfluence) * 0.6f
            val alpha = (0.3f + random.nextFloat() * 0.7f) * (1f - t * 0.3f) // Changed Random.nextFloat() to random.nextFloat()

            vertices.addAll(listOf(red, green, blue, alpha))

            // Star size based on brightness and distance
            val size = (2f + random.nextFloat() * 4f) * (1f - distanceFromCenter * 0.5f) // Changed Random.nextFloat() to random.nextFloat()
            vertices.add(size)

            // Generate background stars
            if (i < 1000) { // Fewer background stars for performance
                val starX = (random.nextFloat() - 0.5f) * 8f // Changed Random.nextFloat() to random.nextFloat()
                val starY = (random.nextFloat() - 0.5f) * 8f // Changed Random.nextFloat() to random.nextFloat()
                val starZ = (random.nextFloat() - 0.5f) * 8f // Changed Random.nextFloat() to random.nextFloat()

                stars.addAll(listOf(starX, starY, starZ))

                // Random star colors
                val starBrightness = random.nextFloat() // Changed Random.nextFloat() to random.nextFloat()
                val starRed = 0.8f + random.nextFloat() * 0.2f // Changed Random.nextFloat() to random.nextFloat()
                val starGreen = 0.8f + random.nextFloat() * 0.2f // Changed Random.nextFloat() to random.nextFloat()
                val starBlue = 0.9f + random.nextFloat() * 0.1f // Changed Random.nextFloat() to random.nextFloat()
                val starAlpha = starBrightness * 0.8f

                stars.addAll(listOf(starRed, starGreen, starBlue, starAlpha))
                stars.add(1f + random.nextFloat() * 2f) // Size // Changed Random.nextFloat() to random.nextFloat()
            }
        }

        // Convert to buffers
        val vertexArray = vertices.toFloatArray()
        galaxyVertices = ByteBuffer.allocateDirect(vertexArray.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertexArray)
        galaxyVertices.position(0)

        val starArray = stars.toFloatArray()
        starVertices = ByteBuffer.allocateDirect(starArray.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(starArray)
        starVertices.position(0)
    }

    private fun renderGalaxy() {
        GLES20.glUseProgram(galaxyProgram)

        // Get uniform locations
        val mvpMatrixHandle = GLES20.glGetUniformLocation(galaxyProgram, "u_MVPMatrix")
        val timeHandle = GLES20.glGetUniformLocation(galaxyProgram, "u_Time")

        // Get attribute locations
        val positionHandle = GLES20.glGetAttribLocation(galaxyProgram, "a_Position")
        val colorHandle = GLES20.glGetAttribLocation(galaxyProgram, "a_Color")
        val sizeHandle = GLES20.glGetAttribLocation(galaxyProgram, "a_Size")

        // Pass uniforms
        GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(timeHandle, time)

        // Set vertex attributes
        galaxyVertices.position(0)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 32, galaxyVertices)
        GLES20.glEnableVertexAttribArray(positionHandle)

        galaxyVertices.position(3)
        GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 32, galaxyVertices)
        GLES20.glEnableVertexAttribArray(colorHandle)

        galaxyVertices.position(7)
        GLES20.glVertexAttribPointer(sizeHandle, 1, GLES20.GL_FLOAT, false, 32, galaxyVertices)
        GLES20.glEnableVertexAttribArray(sizeHandle)

        // Draw galaxy stars
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starCount)

        // Disable attributes
        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
        GLES20.glDisableVertexAttribArray(sizeHandle)
    }

    private fun renderStars() {
        GLES20.glUseProgram(starProgram)

        val mvpMatrixHandle = GLES20.glGetUniformLocation(starProgram, "u_MVPMatrix")
        val timeHandle = GLES20.glGetUniformLocation(starProgram, "u_Time")

        val positionHandle = GLES20.glGetAttribLocation(starProgram, "a_Position")
        val colorHandle = GLES20.glGetAttribLocation(starProgram, "a_Color")
        val sizeHandle = GLES20.glGetAttribLocation(starProgram, "a_Size")

        GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(timeHandle, time)

        starVertices.position(0)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 32, starVertices)
        GLES20.glEnableVertexAttribArray(positionHandle)

        starVertices.position(3)
        GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 32, starVertices)
        GLES20.glEnableVertexAttribArray(colorHandle)

        starVertices.position(7)
        GLES20.glVertexAttribPointer(sizeHandle, 1, GLES20.GL_FLOAT, false, 32, starVertices)
        GLES20.glEnableVertexAttribArray(sizeHandle)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, 1000)

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
        GLES20.glDisableVertexAttribArray(sizeHandle)
    }

    // Touch and interaction methods
    fun handleTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                previousX = x
                previousY = y
                isAutoRotating = false
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = x - previousX
                val dy = y - previousY

                rotationY += dx * 0.5f
                rotationX += dy * 0.5f

                // Clamp rotation X to prevent flipping
                rotationX = rotationX.coerceIn(-90f, 90f)

                previousX = x
                previousY = y
            }
        }
        return true
    }

    fun zoomIn() {
        zoom = (zoom - 0.2f).coerceAtLeast(0.5f)
    }

    fun zoomOut() {
        zoom = (zoom + 0.2f).coerceAtMost(8.0f)
    }

    fun setAutoRotation(enabled: Boolean) {
        isAutoRotating = enabled
    }

    fun resetView() {
        zoom = 3.0f
        rotationX = 0f
        rotationY = 0f
        isAutoRotating = true
    }

    fun setARMode(enabled: Boolean) {
        isARMode = enabled
        // In AR mode, we might adjust rendering parameters
        autoRotationSpeed = if (enabled) 0.2f else 0.5f
    }

    fun setGalaxyLoaded(loaded: Boolean) {
        isGalaxyLoaded = loaded
    }
}
