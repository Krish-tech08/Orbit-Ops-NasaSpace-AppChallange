package com.example.orbitops

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.airbnb.lottie.LottieAnimationView

class Andromeda : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_andromeda2)

        val webView: WebView = findViewById(R.id.webView)
        val lottieLoader: LottieAnimationView = findViewById(R.id.lottieLoader)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.setBackgroundColor(android.graphics.Color.BLACK)

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                // Hide the loader once page is fully loaded
                lottieLoader.visibility = LottieAnimationView.GONE
            }
        }

        webView.loadUrl("https://indickangaroo.github.io/sample/")
    }
}
