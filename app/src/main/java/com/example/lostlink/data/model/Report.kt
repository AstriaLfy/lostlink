package com.example.lostlink.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val phone: String? = null,
    val faculty: String? = null,
    @SerialName("student_id") val studentId: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class Report(
    val id: String,
    @SerialName("user_id") val userId: String,
    val title: String,
    val description: String,
    val category: String,
    val status: String,
    val location: String,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("is_resolved") val isResolved: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,


    val profiles: Profile? = null
)