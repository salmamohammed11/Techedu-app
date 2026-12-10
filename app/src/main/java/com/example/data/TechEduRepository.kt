package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TechEduRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to access TechEdu.")

    private fun <T> snapshotFlow(
        path: String,
        register: (onResult: (Result<T>) -> Unit) -> ListenerRegistration
    ): Flow<Result<T>> = callbackFlow {
        val registration = register { result ->
            trySend(result)
        }
        awaitClose { registration.remove() }
    }

    fun observeUserProfile(userId: String): Flow<Result<UserProfile?>> {
        val path = "users/$userId"
        return snapshotFlow(path) { emit ->
            db.collection("users").document(userId)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                    if (error != null) {
                        try {
                            FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, path, auth)
                        } catch (e: Throwable) {
                            emit(Result.failure(e))
                        }
                        return@addSnapshotListener
                    }
                    val profile = snap?.takeIf { it.exists() }?.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    emit(Result.success(profile))
                }
        }
    }

    fun observeLessonProgress(userId: String): Flow<Result<Map<String, LessonProgress>>> {
        val path = "users/$userId/lessonProgress"
        return snapshotFlow(path) { emit ->
            db.collection("users").document(userId)
                .collection("lessonProgress")
                .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                    if (error != null) {
                        try {
                            FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                        } catch (e: Throwable) {
                            emit(Result.failure(e))
                        }
                        return@addSnapshotListener
                    }
                    val items = snap?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(
                            LessonProgress::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.associateBy { it.lessonId }
                    emit(Result.success(items))
                }
        }
    }

    fun observeQuizResults(userId: String): Flow<Result<List<QuizResult>>> {
        val path = "users/$userId/quizResults"
        return snapshotFlow(path) { emit ->
            db.collection("users").document(userId)
                .collection("quizResults")
                .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                    if (error != null) {
                        try {
                            FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                        } catch (e: Throwable) {
                            emit(Result.failure(e))
                        }
                        return@addSnapshotListener
                    }
                    val items = snap?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(
                            QuizResult::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    emit(Result.success(items))
                }
        }
    }

    fun observeSchoolDirectory(school: String): Flow<Result<List<DirectoryEntry>>> {
        val path = "directory?school=$school"
        return snapshotFlow(path) { emit ->
            db.collection("directory")
                .whereEqualTo("school", school)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                    if (error != null) {
                        try {
                            FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                        } catch (e: Throwable) {
                            emit(Result.failure(e))
                        }
                        return@addSnapshotListener
                    }
                    val items = snap?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(
                            DirectoryEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedBy { it.displayName.lowercase() }
                    emit(Result.success(items))
                }
        }
    }

    fun observeLessonsForSchool(school: String): Flow<Result<List<Lesson>>> {
        val schoolsFilter = if (school.isBlank()) listOf("") else listOf(school, "")
        val path = "lessons?school=$school"
        return snapshotFlow(path) { emit ->
            db.collection("lessons")
                .whereIn("school", schoolsFilter)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                    if (error != null) {
                        try {
                            FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                        } catch (e: Throwable) {
                            emit(Result.failure(e))
                        }
                        return@addSnapshotListener
                    }
                    val items = snap?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(
                            Lesson::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    emit(Result.success(items))
                }
        }
    }

    fun observeQuizzesForSchool(school: String): Flow<Result<List<Quiz>>> {
        val schoolsFilter = if (school.isBlank()) listOf("") else listOf(school, "")
        val path = "quizzes?school=$school"
        return snapshotFlow(path) { emit ->
            db.collection("quizzes")
                .whereIn("school", schoolsFilter)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                    if (error != null) {
                        try {
                            FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                        } catch (e: Throwable) {
                            emit(Result.failure(e))
                        }
                        return@addSnapshotListener
                    }
                    val items = snap?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(
                            Quiz::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    emit(Result.success(items))
                }
        }
    }

    fun observeQuizAttemptsForSchool(school: String): Flow<Result<List<QuizAttemptSummary>>> {
        val path = "quizAttempts?school=$school"
        return snapshotFlow(path) { emit ->
            db.collection("quizAttempts")
                .whereEqualTo("school", school)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                    if (error != null) {
                        try {
                            FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                        } catch (e: Throwable) {
                            emit(Result.failure(e))
                        }
                        return@addSnapshotListener
                    }
                    val items = snap?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(
                            QuizAttemptSummary::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    emit(Result.success(items))
                }
        }
    }

    fun observeConversations(userId: String): Flow<Result<List<Conversation>>> {
        val path = "conversations?participant=$userId"
        return snapshotFlow(path) { emit ->
            db.collection("conversations")
                .whereArrayContains("participantUids", userId)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                    if (error != null) {
                        try {
                            FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                        } catch (e: Throwable) {
                            emit(Result.failure(e))
                        }
                        return@addSnapshotListener
                    }
                    val items = snap?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(
                            Conversation::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    emit(Result.success(items))
                }
        }
    }

    fun observeMessages(conversationId: String, userId: String): Flow<Result<List<ChatMessage>>> {
        val path = "conversations/$conversationId/messages"
        return snapshotFlow(path) { emit ->
            db.collection("conversations")
                .document(conversationId)
                .collection("messages")
                .whereArrayContains("participantUids", userId)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                    if (error != null) {
                        try {
                            FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                        } catch (e: Throwable) {
                            emit(Result.failure(e))
                        }
                        return@addSnapshotListener
                    }
                    val items = snap?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(
                            ChatMessage::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                    emit(Result.success(items))
                }
        }
    }

    suspend fun saveUserProfileAndDirectory(profile: UserProfile): Result<Unit> = runCatching {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        val dirRef = db.collection("directory").document(uid)

        val existingUser = userRef.get().await()
        val existingDir = dirRef.get().await()

        val batch = db.batch()
        if (!existingUser.exists()) {
            val createProfile = mutableMapOf<String, Any?>(
                "userId" to uid,
                "role" to profile.role,
                "fullName" to profile.fullName.trim(),
                "email" to profile.email.trim(),
                "nationalId" to profile.nationalId?.trim()?.takeIf { it.isNotEmpty() },
                "memberCode" to profile.memberCode.trim(),
                "school" to profile.school?.trim()?.takeIf { it.isNotEmpty() },
                "grade" to profile.grade?.trim()?.takeIf { it.isNotEmpty() },
                "specialization" to profile.specialization?.trim()?.takeIf { it.isNotEmpty() },
                "subjects" to profile.subjects,
                "grades" to profile.grades,
                "setupDone" to profile.setupDone,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(userRef, createProfile)
        } else {
            val updateProfile = mutableMapOf<String, Any?>(
                "role" to profile.role,
                "fullName" to profile.fullName.trim(),
                "email" to profile.email.trim(),
                "nationalId" to profile.nationalId?.trim()?.takeIf { it.isNotEmpty() },
                "memberCode" to profile.memberCode.trim(),
                "school" to profile.school?.trim()?.takeIf { it.isNotEmpty() },
                "grade" to profile.grade?.trim()?.takeIf { it.isNotEmpty() },
                "specialization" to profile.specialization?.trim()?.takeIf { it.isNotEmpty() },
                "subjects" to profile.subjects,
                "grades" to profile.grades,
                "setupDone" to profile.setupDone,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.update(userRef, updateProfile)
        }

        val school = profile.school?.trim().orEmpty()
        if (profile.setupDone && school.isNotEmpty()) {
            if (!existingDir.exists()) {
                val createDir = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to profile.fullName.trim(),
                    "role" to profile.role,
                    "school" to school,
                    "memberCode" to profile.memberCode.trim(),
                    "grade" to profile.grade?.trim()?.takeIf { it.isNotEmpty() },
                    "specialization" to profile.specialization?.trim()?.takeIf { it.isNotEmpty() },
                    "subjects" to profile.subjects,
                    "grades" to profile.grades,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(dirRef, createDir)
            } else {
                val updateDir = mutableMapOf<String, Any?>(
                    "displayName" to profile.fullName.trim(),
                    "role" to profile.role,
                    "school" to school,
                    "memberCode" to profile.memberCode.trim(),
                    "grade" to profile.grade?.trim()?.takeIf { it.isNotEmpty() },
                    "specialization" to profile.specialization?.trim()?.takeIf { it.isNotEmpty() },
                    "subjects" to profile.subjects,
                    "grades" to profile.grades,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.update(dirRef, updateDir)
            }
        }

        batch.commit().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        try {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}", auth)
        } catch (_: Throwable) {
            // Re-logged and wrapped in Result
        }
    }

    suspend fun seedInitialContentIfNeeded(school: String, authorName: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val cleanName = authorName.ifBlank { "TechEdu Faculty" }

        val existingGeneralLessons = db.collection("lessons")
            .whereEqualTo("school", "")
            .limit(1)
            .get()
            .await()

        val existingSchoolLessons = if (school.isNotBlank()) {
            db.collection("lessons")
                .whereEqualTo("school", school)
                .limit(1)
                .get()
                .await()
        } else null

        val existingGeneralQuizzes = db.collection("quizzes")
            .whereEqualTo("school", "")
            .limit(1)
            .get()
            .await()

        val existingSchoolQuizzes = if (school == "WE School") {
            db.collection("quizzes")
                .whereEqualTo("school", "WE School")
                .limit(1)
                .get()
                .await()
        } else null

        val batch = db.batch()
        var hasWrites = false

        if (existingGeneralLessons.isEmpty) {
            TechEduCatalog.GENERAL_SEED_LESSONS.forEach { tpl ->
                val ref = db.collection("lessons").document()
                batch.set(ref, lessonCreateMap(uid, cleanName, tpl))
                hasWrites = true
            }
        }

        if (existingSchoolLessons != null && existingSchoolLessons.isEmpty) {
            TechEduCatalog.schoolStarterLessons(school).forEach { tpl ->
                val ref = db.collection("lessons").document()
                batch.set(ref, lessonCreateMap(uid, cleanName, tpl))
                hasWrites = true
            }
        }

        if (existingGeneralQuizzes.isEmpty) {
            TechEduCatalog.GENERAL_SEED_QUIZZES.forEach { tpl ->
                val ref = db.collection("quizzes").document()
                batch.set(ref, quizCreateMap(uid, cleanName, tpl))
                hasWrites = true
            }
        }

        if (existingSchoolQuizzes != null && existingSchoolQuizzes.isEmpty) {
            TechEduCatalog.WE_SCHOOL_SEED_QUIZZES.forEach { tpl ->
                val ref = db.collection("quizzes").document()
                batch.set(ref, quizCreateMap(uid, cleanName, tpl))
                hasWrites = true
            }
        }

        if (hasWrites) {
            batch.commit().await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
    }

    private fun lessonCreateMap(uid: String, authorName: String, tpl: SeedLessonTemplate): Map<String, Any> =
        mutableMapOf<String, Any?>(
            "authorUid" to uid,
            "authorName" to authorName,
            "school" to tpl.school,
            "subject" to tpl.subject,
            "title" to tpl.title,
            "description" to tpl.description,
            "grades" to tpl.grades,
            "durationMins" to tpl.durationMins,
            "videoName" to tpl.videoName,
            "pdfName" to tpl.pdfName,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }

    private fun quizCreateMap(uid: String, authorName: String, tpl: SeedQuizTemplate): Map<String, Any> =
        mapOf(
            "authorUid" to uid,
            "authorName" to authorName,
            "school" to tpl.school,
            "subject" to tpl.subject,
            "title" to tpl.title,
            "durationMins" to tpl.durationMins,
            "grades" to tpl.grades,
            "questions" to tpl.questions.map { it.toMap() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    suspend fun markLessonOpened(lessonId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
            .collection("lessonProgress").document(lessonId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "lessonId" to lessonId,
                    "completed" to false,
                    "lastOpenedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "lastOpenedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
    }

    suspend fun markLessonCompleted(lessonId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
            .collection("lessonProgress").document(lessonId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "lessonId" to lessonId,
                    "completed" to true,
                    "lastOpenedAt" to FieldValue.serverTimestamp(),
                    "completedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "completed" to true,
                    "lastOpenedAt" to FieldValue.serverTimestamp(),
                    "completedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
    }

    suspend fun submitQuizAttempt(
        quiz: Quiz,
        score: Int,
        durationSec: Int,
        studentSchool: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val total = quiz.questions.size.coerceAtLeast(1)
        val resolvedSchool = studentSchool.ifBlank { quiz.school }.ifBlank { "WE School" }

        val resultRef = db.collection("users").document(uid)
            .collection("quizResults").document()
        val summaryRef = db.collection("quizAttempts").document()

        val batch = db.batch()
        batch.set(
            resultRef,
            mapOf(
                "quizId" to quiz.id,
                "quizTitle" to quiz.title,
                "subject" to quiz.subject,
                "school" to quiz.school,
                "score" to score,
                "total" to total,
                "durationSec" to durationSec.coerceAtLeast(0),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            summaryRef,
            mapOf(
                "studentUid" to uid,
                "school" to resolvedSchool,
                "subject" to quiz.subject,
                "quizId" to quiz.id,
                "score" to score,
                "total" to total,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
    }

    suspend fun publishLesson(
        authorName: String,
        school: String,
        subject: String,
        title: String,
        description: String,
        grades: List<String>,
        durationMins: Int,
        videoName: String?,
        pdfName: String?
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val ref = db.collection("lessons").document()
        val payload = mutableMapOf<String, Any?>(
            "authorUid" to uid,
            "authorName" to authorName.trim().ifEmpty { "Teacher" },
            "school" to school.trim(),
            "subject" to subject.trim(),
            "title" to title.trim(),
            "description" to description.trim(),
            "grades" to grades,
            "durationMins" to durationMins.coerceIn(1, 300),
            "videoName" to videoName?.trim()?.takeIf { it.isNotEmpty() },
            "pdfName" to pdfName?.trim()?.takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        ref.set(payload).await()
        ref.id
    }.onFailure { e ->
        if (e is CancellationException) throw e
    }

    suspend fun createQuiz(
        authorName: String,
        school: String,
        subject: String,
        title: String,
        durationMins: Int,
        grades: List<String>,
        questions: List<QuizQuestion>
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val ref = db.collection("quizzes").document()
        val payload = mapOf(
            "authorUid" to uid,
            "authorName" to authorName.trim().ifEmpty { "Teacher" },
            "school" to school.trim(),
            "subject" to subject.trim(),
            "title" to title.trim(),
            "durationMins" to durationMins.coerceIn(1, 180),
            "grades" to grades,
            "questions" to questions.map { it.toMap() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ref.set(payload).await()
        ref.id
    }.onFailure { e ->
        if (e is CancellationException) throw e
    }

    fun conversationIdFor(uidA: String, uidB: String): String =
        listOf(uidA, uidB).sorted().joinToString("_")

    suspend fun sendMessage(
        senderName: String,
        peerUid: String,
        peerName: String,
        school: String,
        text: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val cleanText = text.trim()
        require(cleanText.isNotEmpty()) { "Message cannot be empty" }

        val sortedParticipants = listOf(uid, peerUid).sorted()
        val convId = sortedParticipants.joinToString("_")
        val convRef = db.collection("conversations").document(convId)
        val msgRef = convRef.collection("messages").document()

        val existingConv = convRef.get().await()
        val namesMap = mapOf(
            uid to senderName.ifBlank { "Member" },
            peerUid to peerName.ifBlank { "Member" }
        )

        val batch = db.batch()
        if (!existingConv.exists()) {
            batch.set(
                convRef,
                mapOf(
                    "participantUids" to sortedParticipants,
                    "participantNames" to namesMap,
                    "school" to school,
                    "lastMessage" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.update(
                convRef,
                mapOf(
                    "participantNames" to namesMap,
                    "lastMessage" to cleanText,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.set(
            msgRef,
            mapOf(
                "senderUid" to uid,
                "senderName" to senderName.ifBlank { "Member" },
                "participantUids" to sortedParticipants,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
    }

    suspend fun submitContactMessage(name: String, email: String, message: String): Result<Unit> =
        runCatching {
            val uid = requireUserId()
            val ref = db.collection("contactMessages").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim(),
                    "email" to email.trim(),
                    "message" to message.trim(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
        }
}
