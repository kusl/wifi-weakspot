package com.github.kusl.wifiweakspot.core.database.entities

data class SurveyProjectEntity(
    val id: Long = 0,
    val name: String,
    val description: String?,
    val imagePath: String?, // Local path to floorplan
    val createdAt: Long,
    val updatedAt: Long,
    val targetSsid: String? = null,
    val targetBssid: String? = null,
    val widthMeters: Float = 10f,
    val heightMeters: Float = 10f,
    val stepLengthMeters: Float = 0.7f,
    val mapTopBearingDegrees: Float = 0f,
    val additionalFloorImagesJson: String? = null
) {
    fun floorImages(): Map<Int, String> {
        val additional = additionalFloorImagesJson?.let {
            kotlinx.serialization.json.Json.decodeFromString<Map<Int, String>>(it)
        }.orEmpty()
        return if (imagePath == null) additional else additional + (1 to imagePath)
    }

    fun withFloorImages(images: Map<Int, String>): SurveyProjectEntity = copy(
        imagePath = images[1],
        additionalFloorImagesJson = (images - 1).takeIf { it.isNotEmpty() }?.let {
            kotlinx.serialization.json.Json.encodeToString(it)
        }
    )
}

data class SurveyPointEntity(
    val id: Long = 0,
    val projectId: Long,
    val x: Float,
    val y: Float,
    val rssi: Int,
    val ssid: String?,
    val bssid: String?,
    val floorId: Int = 1, // Default to Floor 1
    val timestamp: Long,
    val label: String? = null
)
