package com.example.orbitops

object KeywordMapper {
    enum class ApiType {
        NASA_APOD, NASA_MARS_ROVER, NASA_EPIC, AI_SERVICE
    }

    private val apodKeywords = listOf("apod", "astronomy picture", "space photo", "daily photo")
    private val marsKeywords = listOf("mars", "martian")
    private val earthKeywords = listOf("earth")
    private val photoKeywords = listOf("photo", "picture", "image", "pic", "pics")

    fun getApiTypeFromQuery(query: String): ApiType {
        val lowerCaseQuery = query.lowercase()

        val containsPhotoKeyword = photoKeywords.any { lowerCaseQuery.contains(it) }

        // Rule 1: If the user explicitly asks for a photo of something specific.
        if (containsPhotoKeyword) {
            if (marsKeywords.any { lowerCaseQuery.contains(it) }) {
                return ApiType.NASA_MARS_ROVER
            }
            if (earthKeywords.any { lowerCaseQuery.contains(it) }) {
                return ApiType.NASA_EPIC
            }
            // If it just asks for a "photo" without specifying, default to APOD.
            return ApiType.NASA_APOD
        }

        // Rule 2: Handle implicit requests for APOD that don't use a generic photo keyword.
        if (apodKeywords.any { lowerCaseQuery.contains(it) }) {
            return ApiType.NASA_APOD
        }

        // Rule 3: If no specific photo keywords match, send the query to the AI service.
        return ApiType.AI_SERVICE
    }
}