package com.example.orbitops

/**
 * Data classes for parsing responses from various NASA APIs.
 * Placing these in their own file avoids compilation issues.
 */

// Models for Star Catalog
data class StarCatalogResponse(
    val stars: List<StarData>
)

data class StarData(
    val name: String,
    val ra: Double,
    val dec: Double,
    val magnitude: Double,
    val spectralType: String,
    val distance: Double? = null
)

// Models for Exoplanets
data class PlanetData(
    val name: String,
    val diameter: Double,
    val mass: Double,
    val orbitalPeriod: Double,
    val color: String,
    val textureUrl: String? = null
)

// Models for APOD (Astronomy Picture of the Day) - Corrected name to ApodResponse
data class ApodResponse(
    val title: String,
    val explanation: String,
    val url: String,
    val hdurl: String?,
    val media_type: String,
    val date: String
)

// Models for NASA Image and Video Library Search
data class ImageSearchResponse(
    val collection: ImageCollection
)

data class ImageCollection(
    val items: List<ImageItem>
)

data class ImageItem(
    val data: List<ImageData>,
    val links: List<ImageLink>?
)

data class ImageData(
    val title: String,
    val description: String,
    val keywords: List<String>?
)

data class ImageLink(
    val href: String,
    val rel: String
)

// --- Models for Mars Rover Photos ---
data class MarsRoverResponse(
    val photos: List<MarsPhoto>
)

data class MarsPhoto(
    val id: Long,
    val sol: Int,
    val camera: MarsCamera,
    val img_src: String,
    val earth_date: String,
    val rover: MarsRover
)

data class MarsCamera(
    val name: String,
    val full_name: String
)

data class MarsRover(
    val id: Int,
    val name: String,
    val landing_date: String,
    val launch_date: String,
    val status: String
)


// Models for EPIC (Earth Polychromatic Imaging Camera) Imagery
// The API returns a direct list, so we use a typealias for clarity.
typealias EarthImageResponse = List<EarthImage>

data class EarthImage(
    val identifier: String,
    val caption: String,
    val image: String,
    val date: String
)