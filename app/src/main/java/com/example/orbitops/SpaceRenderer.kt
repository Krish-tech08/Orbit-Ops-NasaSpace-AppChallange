package com.example.orbitops

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import android.widget.Toast
import kotlinx.coroutines.*
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

/**
 * OpenGL ES renderer for 3D space exploration
 * Renders skybox, stars, planets with interactive camera controls
 */
class SpaceRenderer(private val context: Context) : GLSurfaceView.Renderer {

    // Shader programs
    private var skyboxProgram = 0
    private var starProgram = 0
    private var planetProgram = 0

    // Matrix calculations
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Camera control variables
    private var cameraDistance = 10f
    private var cameraRotationX = 0f
    private var cameraRotationY = 0f
    private val cameraPosition = FloatArray(3) { 0f }

    // Skybox
    private lateinit var skyboxVertices: FloatBuffer
    private lateinit var skyboxIndices: ShortBuffer
    private var skyboxTexture = 0

    // Stars data - TODO: Replace with NASA star catalog API data
    private lateinit var starVertices: FloatBuffer
    private lateinit var starColors: FloatBuffer
    private val stars = mutableListOf<Star>()

    // NASA Data Manager
    private lateinit var nasaDataManager: NASADataManager
    private var nasaDataLoaded = false

    // Planets data - TODO: Replace with NASA planetary data
    private val planets = mutableListOf<Planet>()
    private lateinit var sphereVertices: FloatBuffer
    private lateinit var sphereIndices: ShortBuffer

    // Vertex and fragment shader source code
    private val skyboxVertexShader = """
        attribute vec4 a_Position;
        attribute vec2 a_TexCoord;
        uniform mat4 u_MVPMatrix;
        varying vec2 v_TexCoord;
        void main() {
            gl_Position = u_MVPMatrix * a_Position;
            v_TexCoord = a_TexCoord;
        }
    """.trimIndent()

    private val skyboxFragmentShader = """
        precision mediump float;
        uniform sampler2D u_Texture;
        varying vec2 v_TexCoord;
        void main() {
            gl_FragColor = texture2D(u_Texture, v_TexCoord);
        }
    """.trimIndent()

    private val starVertexShader = """
        attribute vec4 a_Position;
        attribute vec4 a_Color;
        uniform mat4 u_MVPMatrix;
        uniform float u_PointSize;
        varying vec4 v_Color;
        void main() {
            gl_Position = u_MVPMatrix * a_Position;
            gl_PointSize = u_PointSize;
            v_Color = a_Color;
        }
    """.trimIndent()

    private val starFragmentShader = """
        precision mediump float;
        varying vec4 v_Color;
        void main() {
            // Create circular star points with glow effect
            vec2 coord = gl_PointCoord - vec2(0.5, 0.5);
            float dist = length(coord);
            float alpha = 1.0 - smoothstep(0.3, 0.5, dist);
            gl_FragColor = vec4(v_Color.rgb, v_Color.a * alpha);
        }
    """.trimIndent()

    private val planetVertexShader = """
        attribute vec4 a_Position;
        attribute vec3 a_Normal;
        uniform mat4 u_MVPMatrix;
        uniform mat4 u_ModelMatrix;
        uniform vec3 u_LightPos;
        varying vec3 v_Normal;
        varying vec3 v_LightVector;
        void main() {
            gl_Position = u_MVPMatrix * a_Position;
            v_Normal = normalize((u_ModelMatrix * vec4(a_Normal, 0.0)).xyz);
            vec3 worldPos = (u_ModelMatrix * a_Position).xyz;
            v_LightVector = normalize(u_LightPos - worldPos);
        }
    """.trimIndent()

    private val planetFragmentShader = """
        precision mediump float;
        varying vec3 v_Normal;
        varying vec3 v_LightVector;
        uniform vec3 u_Color;
        void main() {
            float diffuse = max(dot(v_Normal, v_LightVector), 0.1);
            gl_FragColor = vec4(u_Color * diffuse, 1.0);
        }
    """.trimIndent()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        // Compile and link shaders
        skyboxProgram = createProgram(skyboxVertexShader, skyboxFragmentShader)
        starProgram = createProgram(starVertexShader, starFragmentShader)
        planetProgram = createProgram(planetVertexShader, planetFragmentShader)

        // Initialize geometry
        initializeSkybox()
        initializeStars()
        initializePlanets()
        initializeSphere()

        // Load textures
        loadTextures()

        // Load NASA data asynchronously
        loadNASAData()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.toFloat()
        Matrix.frustumM(projectionMatrix, 0, -ratio, ratio, -1f, 1f, 1f, 100f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        updateCamera()

        // Draw skybox (disable depth writing for skybox)
        GLES20.glDepthMask(false)
        drawSkybox()
        GLES20.glDepthMask(true)

        // Draw stars
        drawStars()

        // Draw planets
        drawPlanets()
    }

    private fun updateCamera() {
        val eyeX = cameraDistance * cos(Math.toRadians(cameraRotationY.toDouble())).toFloat() * cos(Math.toRadians(cameraRotationX.toDouble())).toFloat()
        val eyeY = cameraDistance * sin(Math.toRadians(cameraRotationX.toDouble())).toFloat()
        val eyeZ = cameraDistance * sin(Math.toRadians(cameraRotationY.toDouble())).toFloat() * cos(Math.toRadians(cameraRotationX.toDouble())).toFloat()

        cameraPosition[0] = eyeX
        cameraPosition[1] = eyeY
        cameraPosition[2] = eyeZ

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)
    }

    private fun initializeSkybox() {
        // Cube vertices for skybox
        val skyboxVerts = floatArrayOf(
            // Front face
            -50f, -50f, 50f,   0f, 0f,
            50f, -50f, 50f,    1f, 0f,
            50f, 50f, 50f,     1f, 1f,
            -50f, 50f, 50f,    0f, 1f,
            // Back face
            -50f, -50f, -50f,  1f, 0f,
            -50f, 50f, -50f,   1f, 1f,
            50f, 50f, -50f,    0f, 1f,
            50f, -50f, -50f,   0f, 0f,
            // Other faces...
        )

        val skyboxIdx = shortArrayOf(
            0, 1, 2, 0, 2, 3,   // Front
            4, 5, 6, 4, 6, 7,   // Back
            // Add remaining face indices...
        )

        skyboxVertices = ByteBuffer.allocateDirect(skyboxVerts.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        skyboxVertices.put(skyboxVerts).position(0)

        skyboxIndices = ByteBuffer.allocateDirect(skyboxIdx.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer()
        skyboxIndices.put(skyboxIdx).position(0)
    }

    private fun initializeStars() {
        // TODO: Replace with NASA star catalog API data
        // For now, generate random stars with placeholder data
        val starData = mutableListOf<Float>()
        val colorData = mutableListOf<Float>()

        repeat(1000) {
            // Random position on sphere
            val theta = (Math.random() * 2 * PI).toFloat()
            val phi = (Math.acos(2 * Math.random() - 1)).toFloat()
            val radius = 45f

            val x = radius * sin(phi) * cos(theta)
            val y = radius * sin(phi) * sin(theta)
            val z = radius * cos(phi)

            starData.addAll(listOf(x, y, z))

            // Random star color (white, blue, red, yellow)
            val starType = (Math.random() * 4).toInt()
            when (starType) {
                0 -> colorData.addAll(listOf(1f, 1f, 1f, 1f)) // White
                1 -> colorData.addAll(listOf(0.7f, 0.9f, 1f, 1f)) // Blue
                2 -> colorData.addAll(listOf(1f, 0.8f, 0.6f, 1f)) // Yellow
                else -> colorData.addAll(listOf(1f, 0.6f, 0.6f, 1f)) // Red
            }

            // Create star object - TODO: Replace with real star names from NASA API
            stars.add(Star("Star ${it + 1}", x, y, z, starType))
        }

        starVertices = ByteBuffer.allocateDirect(starData.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        starVertices.put(starData.toFloatArray()).position(0)

        starColors = ByteBuffer.allocateDirect(colorData.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        starColors.put(colorData.toFloatArray()).position(0)
    }

    private fun initializePlanets() {
        // TODO: Replace with real NASA planetary data
        planets.add(Planet("Mars", 5f, 0f, 0f, floatArrayOf(0.8f, 0.4f, 0.2f)))
        planets.add(Planet("Jupiter", 8f, 10f, 5f, floatArrayOf(0.9f, 0.7f, 0.4f)))
        planets.add(Planet("Earth", -3f, -2f, 4f, floatArrayOf(0.3f, 0.5f, 1f)))
    }

    private fun initializeSphere() {
        // Generate sphere geometry for planets
        val vertices = mutableListOf<Float>()
        val indices = mutableListOf<Short>()

        val stacks = 20
        val slices = 20
        val radius = 1f

        for (i in 0..stacks) {
            val phi = PI * i / stacks
            for (j in 0..slices) {
                val theta = 2 * PI * j / slices

                val x = radius * sin(phi) * cos(theta)
                val y = radius * cos(phi)
                val z = radius * sin(phi) * sin(theta)

                vertices.addAll(listOf(x.toFloat(), y.toFloat(), z.toFloat()))
                vertices.addAll(listOf(x.toFloat(), y.toFloat(), z.toFloat())) // Normal
            }
        }

        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val first = (i * (slices + 1) + j).toShort()
                val second = (first + slices + 1).toShort()

                indices.addAll(listOf(first, second, (first + 1).toShort()))
                indices.addAll(listOf(second, (second + 1).toShort(), (first + 1).toShort()))
            }
        }

        sphereVertices = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        sphereVertices.put(vertices.toFloatArray()).position(0)

        sphereIndices = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer()
        sphereIndices.put(indices.toShortArray()).position(0)
    }

    private fun loadTextures() {
        // TODO: Replace with NASA API texture loading
        // Load skybox texture from assets or NASA API
        skyboxTexture = loadTextureFromAssets("space_skybox.jpg")
    }

    private fun loadTextureFromAssets(filename: String): Int {
        val textureHandle = IntArray(1)
        GLES20.glGenTextures(1, textureHandle, 0)

        if (textureHandle[0] != 0) {
            try {
                val bitmap = BitmapFactory.decodeStream(context.assets.open(filename))
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureHandle[0])
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
                bitmap.recycle()
            } catch (e: IOException) {
                // TODO: Load default NASA space texture or generate procedural skybox
                return 0
            }
        }

        return textureHandle[0]
    }

    private fun drawSkybox() {
        GLES20.glUseProgram(skyboxProgram)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, mvpMatrix, 0)

        val positionHandle = GLES20.glGetAttribLocation(skyboxProgram, "a_Position")
        val texCoordHandle = GLES20.glGetAttribLocation(skyboxProgram, "a_TexCoord")
        val mvpMatrixHandle = GLES20.glGetUniformLocation(skyboxProgram, "u_MVPMatrix")
        val textureHandle = GLES20.glGetUniformLocation(skyboxProgram, "u_Texture")

        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glEnableVertexAttribArray(texCoordHandle)

        skyboxVertices.position(0)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 5 * 4, skyboxVertices)

        skyboxVertices.position(3)
        GLES20.glVertexAttribPointer(texCoordHandle, 2, GLES20.GL_FLOAT, false, 5 * 4, skyboxVertices)

        GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform1i(textureHandle, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, skyboxTexture)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, skyboxIndices.capacity(), GLES20.GL_UNSIGNED_SHORT, skyboxIndices)

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(texCoordHandle)
    }

    private fun drawStars() {
        GLES20.glUseProgram(starProgram)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, mvpMatrix, 0)

        val positionHandle = GLES20.glGetAttribLocation(starProgram, "a_Position")
        val colorHandle = GLES20.glGetAttribLocation(starProgram, "a_Color")
        val mvpMatrixHandle = GLES20.glGetUniformLocation(starProgram, "u_MVPMatrix")
        val pointSizeHandle = GLES20.glGetUniformLocation(starProgram, "u_PointSize")

        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glEnableVertexAttribArray(colorHandle)

        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, starVertices)
        GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 0, starColors)

        GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)

        // Adjust star size based on zoom level
        val starSize = (5f / cameraDistance).coerceIn(2f, 20f)
        GLES20.glUniform1f(pointSizeHandle, starSize)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, stars.size)

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
    }

    private fun drawPlanets() {
        GLES20.glUseProgram(planetProgram)

        val positionHandle = GLES20.glGetAttribLocation(planetProgram, "a_Position")
        val normalHandle = GLES20.glGetAttribLocation(planetProgram, "a_Normal")
        val mvpMatrixHandle = GLES20.glGetUniformLocation(planetProgram, "u_MVPMatrix")
        val modelMatrixHandle = GLES20.glGetUniformLocation(planetProgram, "u_ModelMatrix")
        val lightPosHandle = GLES20.glGetUniformLocation(planetProgram, "u_LightPos")
        val colorHandle = GLES20.glGetUniformLocation(planetProgram, "u_Color")

        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glEnableVertexAttribArray(normalHandle)

        sphereVertices.position(0)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 6 * 4, sphereVertices)

        sphereVertices.position(3)
        GLES20.glVertexAttribPointer(normalHandle, 3, GLES20.GL_FLOAT, false, 6 * 4, sphereVertices)

        // Light position (sun-like)
        GLES20.glUniform3f(lightPosHandle, 0f, 0f, 0f)

        for (planet in planets) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, planet.x, planet.y, planet.z)
            Matrix.scaleM(modelMatrix, 0, planet.scale, planet.scale, planet.scale)

            Matrix.multiplyMM(mvpMatrix, 0, viewMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, mvpMatrix, 0)

            GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(modelMatrixHandle, 1, false, modelMatrix, 0)
            GLES20.glUniform3fv(colorHandle, 1, planet.color, 0)

            GLES20.glDrawElements(GLES20.GL_TRIANGLES, sphereIndices.capacity(), GLES20.GL_UNSIGNED_SHORT, sphereIndices)
        }

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(normalHandle)
    }

    fun handleRotation(deltaX: Float, deltaY: Float) {
        cameraRotationY += deltaX * 0.5f
        cameraRotationX = (cameraRotationX - deltaY * 0.5f).coerceIn(-90f, 90f)
    }

    fun handleZoom(scaleFactor: Float) {
        cameraDistance = (cameraDistance / scaleFactor).coerceIn(2f, 50f)
    }

    fun handleTap(x: Float, y: Float, screenWidth: Int, screenHeight: Int) {
        // TODO: Implement ray casting for star/planet selection
        // Convert screen coordinates to world coordinates and check intersections
        // For now, show a placeholder message
        Toast.makeText(context, "Star selection - TODO: Implement ray casting", Toast.LENGTH_SHORT).show()
    }

    private fun createProgram(vertexShaderSource: String, fragmentShaderSource: String): Int {
        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexShaderSource)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderSource)

        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)

        return program
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, shaderCode)
        GLES20.glCompileShader(shader)
        return shader
    }

    /**
     * Load NASA data asynchronously to replace placeholder content
     */
    private fun loadNASAData() {
        Log.d("SpaceRenderer", "Starting NASA API data loading...")

        nasaDataManager = NASADataManager()

        // Use coroutines to load NASA data in background
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d("SpaceRenderer", "Fetching NASA star data...")
                // Load real star data from NASA APIs
                val nasaStars = nasaDataManager.loadStarData()
                Log.d("SpaceRenderer", "Received ${nasaStars.size} stars from NASA API")

                if (nasaStars.isNotEmpty()) {
                    // Update star data on main thread
                    withContext(Dispatchers.Main) {
                        updateStarsWithNASAData(nasaStars)
                        Log.d("SpaceRenderer", "Updated stars with NASA data")
                    }
                } else {
                    Log.w("SpaceRenderer", "No NASA star data received, keeping placeholders")
                }

                Log.d("SpaceRenderer", "Fetching NASA planet data...")
                // Load real planet data from NASA APIs
                val nasaPlanets = nasaDataManager.loadPlanetData()
                Log.d("SpaceRenderer", "Received ${nasaPlanets.size} planets from NASA API")

                if (nasaPlanets.isNotEmpty()) {
                    // Update planet data on main thread
                    withContext(Dispatchers.Main) {
                        updatePlanetsWithNASAData(nasaPlanets)
                        Log.d("SpaceRenderer", "Updated planets with NASA data")
                    }
                } else {
                    Log.w("SpaceRenderer", "No NASA planet data received, keeping placeholders")
                }

                nasaDataLoaded = true
                Log.i("SpaceRenderer", "NASA data loading completed successfully")

            } catch (e: Exception) {
                // Keep using placeholder data if NASA API fails
                Log.e("SpaceRenderer", "Failed to load NASA data: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "NASA API offline - using placeholder data", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * Replace placeholder stars with NASA catalog data
     */
    private fun updateStarsWithNASAData(nasaStars: List<Star>) {
        stars.clear()
        stars.addAll(nasaStars)

        // Rebuild star vertex buffers
        val starData = mutableListOf<Float>()
        val colorData = mutableListOf<Float>()

        for (star in stars) {
            starData.addAll(listOf(star.x, star.y, star.z))

            // Color based on star type
            when (star.type) {
                0 -> colorData.addAll(listOf(1f, 1f, 1f, 1f)) // White
                1 -> colorData.addAll(listOf(0.7f, 0.9f, 1f, 1f)) // Blue
                2 -> colorData.addAll(listOf(1f, 0.8f, 0.6f, 1f)) // Yellow
                else -> colorData.addAll(listOf(1f, 0.6f, 0.6f, 1f)) // Red
            }
        }

        starVertices = ByteBuffer.allocateDirect(starData.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        starVertices.put(starData.toFloatArray()).position(0)

        starColors = ByteBuffer.allocateDirect(colorData.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        starColors.put(colorData.toFloatArray()).position(0)
    }

    /**
     * Replace placeholder planets with NASA exoplanet data
     */
    private fun updatePlanetsWithNASAData(nasaPlanets: List<Planet>) {
        planets.clear()
        planets.addAll(nasaPlanets)
    }

    // Data classes for space objects
    data class Star(val name: String, val x: Float, val y: Float, val z: Float, val type: Int)
    data class Planet(val name: String, val x: Float, val y: Float, val z: Float, val color: FloatArray, val scale: Float = 0.5f)
}