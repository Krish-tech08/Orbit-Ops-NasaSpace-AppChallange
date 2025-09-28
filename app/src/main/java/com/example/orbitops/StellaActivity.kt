package com.example.orbitops

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.orbitops.KeywordMapper.ApiType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class StellaActivity : AppCompatActivity() {

    private lateinit var messageAdapter: MessageAdapter
    private val messageList = mutableListOf<Message>()
    private lateinit var recyclerView: RecyclerView
    private lateinit var messageInput: EditText
    private lateinit var sendButton: ImageButton
    private val aiService = AiService()
    private lateinit var inputLayout: LinearLayout   // ✅ Add this


    // --- State for Retry Logic ---
    private var lastApiType: ApiType? = null
    private var lastAiQuery: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContentView(R.layout.activity_stella)

        // Initialize views
        recyclerView = findViewById(R.id.recyclerView)
        messageInput = findViewById(R.id.messageInput)
        sendButton = findViewById(R.id.sendButton)
        inputLayout = findViewById(R.id.inputLayout)   // ✅ Initialize here!

        setupRecyclerView()
        sendButton.setOnClickListener {
            handleUserQuery()
        }

        // Add Stella's welcome message
        showWelcomeMessage()




    }


    private fun setupRecyclerView() {
        messageAdapter = MessageAdapter(messageList)
        recyclerView.apply {
            layoutManager = LinearLayoutManager(this@StellaActivity)
            adapter = messageAdapter
        }
    }

    private fun showWelcomeMessage() {
        val welcomeMessage = Message(
            sender = "Stella",
            text = "✨ Greetings, explorer! I’m Stella, your cosmic guide in OrbitOps. Ask me about Mars, Earth, or today’s space photo 🚀.",
            imageUrl = null
        )
        addMessageToChat(welcomeMessage)
    }

    private fun handleUserQuery() {
        val query = messageInput.text.toString().trim()
        if (query.isNotEmpty()) {
            // Add user's message to UI
            addMessageToChat(Message("User", query))
            messageInput.text.clear()

            // --- Handle "Retry" command ---
            if (query.equals("retry", ignoreCase = true)) {
                if (lastApiType != null) {
                    relaunchLastRequest()
                } else {
                    lifecycleScope.launch {
                        addMessageToChat(Message("Stella", "Nothing to retry, explorer! What would you like to ask?"))
                    }
                }
                return
            }

            // Determine the type of response needed
            val apiType = KeywordMapper.getApiTypeFromQuery(query)
            lastApiType = apiType // Store the last action for retry
            if (apiType == ApiType.AI_SERVICE) {
                lastAiQuery = query // Store query for AI retries
            }

            launchRequest(apiType, query)
        }
    }

    private fun launchRequest(apiType: ApiType, query: String) {
        showTypingIndicator()
        lifecycleScope.launch(Dispatchers.IO) {
            val stellaResponse = when (apiType) {
                ApiType.NASA_APOD -> fetchNasaApod()
                ApiType.NASA_MARS_ROVER -> fetchMarsRoverPhoto()
                ApiType.NASA_EPIC -> fetchEarthPhoto()
                ApiType.AI_SERVICE -> fetchAiResponse(query)
            }
            withContext(Dispatchers.Main) {
                removeTypingIndicator()
                addMessageToChat(stellaResponse)
            }
        }
    }

    private fun relaunchLastRequest() {
        lastApiType?.let {
            launchRequest(it, lastAiQuery ?: "")
        }
    }


    private fun addMessageToChat(message: Message) {
        messageList.add(message)
        messageAdapter.notifyItemInserted(messageList.size - 1)
        recyclerView.scrollToPosition(messageList.size - 1)
    }

    private fun showTypingIndicator() {
        addMessageToChat(Message("Stella-Typing", "Thinking..."))
    }

    private fun removeTypingIndicator() {
        if (messageList.isNotEmpty() && messageList.last().sender == "Stella-Typing") {
            val lastIndex = messageList.size - 1
            messageList.removeAt(lastIndex)
            messageAdapter.notifyItemRemoved(lastIndex)
        }
    }

    private suspend fun fetchNasaApod(): Message {
        return try {
            val response = ApiClient.nasaApi.getAstronomyPictureOfTheDay()
            Message(
                "Stella",
                "Here is today's Astronomy Picture of the Day: **${response.title}**\n\n${response.explanation}",
                response.url
            )
        } catch (e: Exception) {
            Message("Stella", "Apologies, my star-chart seems to be fuzzy. I couldn't fetch the daily photo. Error: ${e.message}")
        }
    }

    private suspend fun fetchMarsRoverPhoto(): Message {
        return try {
            // Randomize the Martian Sol for more varied photos and better reliability
            val randomSol = (1000..3500).random()
            val response = ApiClient.nasaApi.getMarsRoverPhotos(sol = randomSol)
            val photo = response.photos.randomOrNull()
            if (photo != null) {
                Message(
                    "Stella",
                    "Transmitting visuals from the Red Planet! This image was captured by the ${photo.rover.name} rover on Sol ${photo.sol}.",
                    photo.img_src.replace("http://", "https://") // Use HTTPS
                )
            } else {
                Message("Stella", "My connection to the Mars rover is currently offline. You can say 'retry' to try again.")
            }
        } catch (e: Exception) {
            Message("Stella", "A solar flare disrupted my link to Mars! I couldn't retrieve any photos. You can say 'retry' to try again. Error: ${e.message}")
        }
    }

    private suspend fun fetchEarthPhoto(): Message {
        // Try fetching for yesterday first, then the day before.
        for (daysToSubtract in 1..3) { // Increased retry attempts
            try {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.DATE, -daysToSubtract)
                val epicApiDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val epicApiDate = epicApiDateFormat.format(calendar.time)

                val archiveDateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)
                val archiveDate = archiveDateFormat.format(calendar.time)

                val response = ApiClient.nasaApi.getEarthImagery(epicApiDate)
                val imageInfo = response.randomOrNull()

                if (imageInfo != null) {
                    val imageUrl = "https://epic.gsfc.nasa.gov/archive/natural/$archiveDate/png/${imageInfo.image}.png"
                    return Message(
                        "Stella",
                        "Behold, our beautiful home planet as seen from the EPIC camera! This image was captured on ${imageInfo.date}.",
                        imageUrl
                    )
                }
            } catch (e: Exception) {
                if (daysToSubtract == 3) {
                    return Message("Stella", "Atmospheric interference is blocking my view of Earth. The signal is too weak. You can say 'retry' to try again. Error: ${e.message}")
                }
            }
        }

        return Message("Stella", "The EPIC camera feed seems to be offline. I can't retrieve an image of Earth right now. You can say 'retry' to try again.")
    }


    private suspend fun fetchAiResponse(query: String): Message {
        return try {
            val response = aiService.getAiResponse(query)
            Message("Stella", response)
        } catch (e: Exception) {
            Message("Stella", "My circuits are a bit scrambled and I couldn't process that request. You can say 'retry' to try that again. Error: ${e.message}")
        }
    }
}
