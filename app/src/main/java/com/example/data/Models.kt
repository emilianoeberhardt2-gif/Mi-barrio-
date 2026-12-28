package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val cityId: String = "cordoba_capital",
    val cityName: String = "Córdoba Capital",
    val neighborhood: String = "Nueva Córdoba",
    val radiusKm: Long = 5L,
    val alertElectricity: Boolean = true,
    val alertWater: Boolean = true,
    val alertGas: Boolean = true,
    val alertInternet: Boolean = false,
    val alertPhone: Boolean = false,
    val alertRestored: Boolean = true,
    val darkMode: String = "SYSTEM",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cityId: String = "",
    val serviceType: String = "ELECTRICITY",
    val title: String = "",
    val zone: String = "",
    val description: String = "",
    val estimatedDuration: String = "",
    val sourceType: String = "NEIGHBOR_REPORT",
    val sourceName: String = "",
    val lat: Double = -31.4201,
    val lng: Double = -64.1888,
    val resolved: Boolean = false,
    val moderationStatus: String = "APPROVED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NeighborReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val cityId: String = "",
    val neighborhood: String = "",
    val category: String = "OTHER",
    val title: String = "",
    val description: String = "",
    val approxLocation: String = "",
    val lat: Double = -31.4201,
    val lng: Double = -64.1888,
    val photoBase64: String? = null,
    val status: String = "REPORTED",
    val moderationStatus: String = "APPROVED",
    val moderationCategory: String = "",
    val moderationReason: String = "",
    val moderationRisk: String = "LOW",
    val moderationAction: String = "",
    val duplicateGroupKey: String = "",
    val confirmationsCount: Long = 0L,
    val disputesCount: Long = 0L,
    val confirmedBy: List<String> = emptyList(),
    val disputedBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val cityId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "COMMUNITY",
    val dateLabel: String = "",
    val timeLabel: String = "",
    val locationName: String = "",
    val organizer: String = "",
    val sourceName: String = "",
    val sourceUrl: String = "",
    val verificationStatus: String = "PENDING",
    val moderationStatus: String = "PENDING_REVIEW",
    val moderationReason: String = "",
    val moderationRisk: String = "LOW",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LostItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val cityId: String = "",
    val neighborhood: String = "",
    val postKind: String = "LOST",
    val category: String = "OTHER",
    val title: String = "",
    val description: String = "",
    val approxLocation: String = "",
    val photoBase64: String? = null,
    val status: String = "ACTIVE",
    val moderationStatus: String = "APPROVED",
    val moderationReason: String = "",
    val moderationRisk: String = "LOW",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LostPet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val cityId: String = "",
    val neighborhood: String = "",
    val postKind: String = "LOST",
    val petType: String = "DOG",
    val petName: String = "",
    val description: String = "",
    val approxLocation: String = "",
    val photoBase64: String? = null,
    val status: String = "ACTIVE",
    val moderationStatus: String = "APPROVED",
    val moderationReason: String = "",
    val moderationRisk: String = "LOW",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactRequest(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val targetType: String = "LOST_ITEM",
    val targetId: String = "",
    val targetTitle: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentFlag(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetCollection: String = "reports",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cityId: String = "",
    val platform: String = "INSTAGRAM",
    val accountName: String = "",
    val postUrl: String = "",
    val excerpt: String = "",
    val aiCategory: String = "",
    val aiSummary: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ModerationResult(
    val categoryDetected: String,
    val reason: String,
    val riskLevel: String,       // LOW, MEDIUM, HIGH
    val recommendedAction: String,
    val decision: String         // APPROVABLE, NEEDS_REVIEW, BLOCKED
)

data class SocialClassification(
    val category: String,
    val summary: String
)

data class ChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
