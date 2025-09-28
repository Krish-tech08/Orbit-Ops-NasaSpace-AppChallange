package com.example.orbitops

data class Message(
    val sender: String,
    val text: String,
    val imageUrl: String? = null
)
