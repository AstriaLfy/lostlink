package com.example.lostlink.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Bookmark(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("report_id") val reportId: String,
    @SerialName("created_at") val createdAt: String,

    val reports: Report? = null
)