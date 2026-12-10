package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "prompt" to prompt,
        "options" to options,
        "correctIndex" to correctIndex
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "student",
    val fullName: String = "",
    val email: String = "",
    val nationalId: String? = null,
    val memberCode: String = "",
    val school: String? = null,
    val grade: String? = null,
    val specialization: String? = null,
    val subjects: List<String> = emptyList(),
    val grades: List<String> = emptyList(),
    val setupDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = "student",
    val school: String = "",
    val memberCode: String = "",
    val grade: String? = null,
    val specialization: String? = null,
    val subjects: List<String> = emptyList(),
    val grades: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val school: String = "",
    val subject: String = "",
    val title: String = "",
    val description: String = "",
    val grades: List<String> = emptyList(),
    val durationMins: Int = 15,
    val videoName: String? = null,
    val pdfName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Quiz(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val school: String = "",
    val subject: String = "",
    val title: String = "",
    val durationMins: Int = 10,
    val grades: List<String> = emptyList(),
    val questions: List<QuizQuestion> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonProgress(
    @DocumentId val id: String = "",
    val lessonId: String = "",
    val completed: Boolean = false,
    val lastOpenedAt: Timestamp? = null,
    val completedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizResult(
    @DocumentId val id: String = "",
    val quizId: String = "",
    val quizTitle: String = "",
    val subject: String = "",
    val school: String = "",
    val score: Int = 0,
    val total: Int = 1,
    val durationSec: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizAttemptSummary(
    @DocumentId val id: String = "",
    val studentUid: String = "",
    val school: String = "",
    val subject: String = "",
    val quizId: String = "",
    val score: Int = 0,
    val total: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val school: String = "",
    val lastMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
