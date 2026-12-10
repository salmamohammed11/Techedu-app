package com.example.ui

import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.DirectoryEntry
import com.example.data.Lesson
import com.example.data.LessonProgress
import com.example.data.Quiz
import com.example.data.QuizAttemptSummary
import com.example.data.QuizQuestion
import com.example.data.QuizResult
import com.example.data.TechEduCatalog
import com.example.data.TechEduRepository
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

data class TechEduUiState(
    val isLoadingProfile: Boolean = true,
    val profile: UserProfile? = null,
    val lessons: List<Lesson> = emptyList(),
    val quizzes: List<Quiz> = emptyList(),
    val lessonProgress: Map<String, LessonProgress> = emptyMap(),
    val quizResults: List<QuizResult> = emptyList(),
    val schoolDirectory: List<DirectoryEntry> = emptyList(),
    val schoolQuizAttempts: List<QuizAttemptSummary> = emptyList(),
    val conversations: List<Conversation> = emptyList(),
    val selectedPeerUid: String? = null,
    val activeMessages: List<ChatMessage> = emptyList(),
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null
) {
    val studentSubjects: List<String>
        get() {
            val p = profile ?: return emptyList()
            val school = p.school.orEmpty()
            val grade = p.grade.orEmpty()
            val spec = p.specialization.orEmpty()
            return if (school.isBlank() || grade.isBlank()) {
                emptyList()
            } else {
                TechEduCatalog.subjectsForStudent(grade, school, spec)
            }
        }

    val visibleStudentLessons: List<Lesson>
        get() {
            val p = profile ?: return lessons
            val subjects = studentSubjects.toSet()
            val grade = p.grade.orEmpty()
            return lessons.filter { lesson ->
                val gradeOk = grade.isBlank() || lesson.grades.isEmpty() || lesson.grades.contains(grade)
                val subjectOk = subjects.isEmpty() || subjects.contains(lesson.subject)
                gradeOk && subjectOk
            }
        }

    val visibleStudentQuizzes: List<Quiz>
        get() {
            val p = profile ?: return quizzes
            val subjects = studentSubjects.toSet()
            val grade = p.grade.orEmpty()
            return quizzes.filter { quiz ->
                val gradeOk = grade.isBlank() || quiz.grades.isEmpty() || quiz.grades.contains(grade)
                val subjectOk = subjects.isEmpty() || subjects.contains(quiz.subject)
                gradeOk && subjectOk
            }
        }

    val teacherPeers: List<DirectoryEntry>
        get() = schoolDirectory.filter { it.userId != profile?.userId && it.role == "teacher" }

    val studentPeers: List<DirectoryEntry>
        get() = schoolDirectory.filter { it.userId != profile?.userId && it.role == "student" }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TechEduViewModel(
    private val repository: TechEduRepository,
    val currentUserId: String,
    private val googleDisplayName: String,
    private val googleEmail: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(TechEduUiState())
    val uiState: StateFlow<TechEduUiState> = _uiState.asStateFlow()

    private val selectedPeerFlow = MutableStateFlow<String?>(null)
    private var lastSeededSchool: String? = null

    init {
        startObserving()
    }

    private fun extractErrorMessage(error: Throwable): String {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fsError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied while syncing your school workspace."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Network unavailable. Changes will sync when back online."
            else -> error.message ?: "Something went wrong. Please try again."
        }
    }

    private fun startObserving() {
        val profileFlow = repository.observeUserProfile(currentUserId)
            .catch { emit(Result.failure(it)) }

        viewModelScope.launch {
            profileFlow.collect { res ->
                res.onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isLoadingProfile = false,
                            profile = profile
                        )
                    }
                    val school = profile?.school.orEmpty()
                    if (profile?.setupDone == true && school.isNotBlank() && lastSeededSchool != school) {
                        lastSeededSchool = school
                        viewModelScope.launch {
                            repository.seedInitialContentIfNeeded(
                                school = school,
                                authorName = profile.fullName.ifBlank { googleDisplayName }
                            )
                        }
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingProfile = false,
                            errorMessage = extractErrorMessage(err)
                        )
                    }
                }
            }
        }

        // School-scoped streams
        viewModelScope.launch {
            _uiState
                .map { state ->
                    val p = state.profile
                    Triple(
                        p?.setupDone == true,
                        p?.school.orEmpty(),
                        p?.role.orEmpty()
                    )
                }
                .distinctUntilChanged()
                .flatMapLatest { (setupDone, school, role) ->
                    if (!setupDone || school.isBlank()) {
                        flowOf(null)
                    } else {
                        combine(
                            repository.observeLessonsForSchool(school),
                            repository.observeQuizzesForSchool(school),
                            repository.observeSchoolDirectory(school),
                            repository.observeConversations(currentUserId),
                            if (role == "student") repository.observeLessonProgress(currentUserId)
                            else flowOf(Result.success(emptyMap())),
                            if (role == "student") repository.observeQuizResults(currentUserId)
                            else flowOf(Result.success(emptyList())),
                            if (role == "teacher") repository.observeQuizAttemptsForSchool(school)
                            else flowOf(Result.success(emptyList()))
                        ) { values ->
                            @Suppress("UNCHECKED_CAST")
                            SchoolBundle(
                                lessons = (values[0] as Result<List<Lesson>>).getOrElse { emptyList() },
                                quizzes = (values[1] as Result<List<Quiz>>).getOrElse { emptyList() },
                                directory = (values[2] as Result<List<DirectoryEntry>>).getOrElse { emptyList() },
                                conversations = (values[3] as Result<List<Conversation>>).getOrElse { emptyList() },
                                progress = (values[4] as Result<Map<String, LessonProgress>>).getOrElse { emptyMap() },
                                results = (values[5] as Result<List<QuizResult>>).getOrElse { emptyList() },
                                attempts = (values[6] as Result<List<QuizAttemptSummary>>).getOrElse { emptyList() }
                            )
                        }
                    }
                }
                .collect { bundle ->
                    if (bundle != null) {
                        _uiState.update {
                            it.copy(
                                lessons = bundle.lessons,
                                quizzes = bundle.quizzes,
                                schoolDirectory = bundle.directory,
                                conversations = bundle.conversations,
                                lessonProgress = bundle.progress,
                                quizResults = bundle.results,
                                schoolQuizAttempts = bundle.attempts
                            )
                        }
                    }
                }
        }

        // Active conversation messages stream
        viewModelScope.launch {
            selectedPeerFlow
                .flatMapLatest { peerUid ->
                    if (peerUid.isNullOrBlank()) {
                        flowOf(Result.success(emptyList()))
                    } else {
                        val convId = repository.conversationIdFor(currentUserId, peerUid)
                        repository.observeMessages(convId, currentUserId)
                    }
                }
                .collect { res ->
                    res.onSuccess { msgs ->
                        _uiState.update { it.copy(activeMessages = msgs) }
                    }
                }
        }
    }

    private data class SchoolBundle(
        val lessons: List<Lesson>,
        val quizzes: List<Quiz>,
        val directory: List<DirectoryEntry>,
        val conversations: List<Conversation>,
        val progress: Map<String, LessonProgress>,
        val results: List<QuizResult>,
        val attempts: List<QuizAttemptSummary>
    )

    fun defaultName(): String = googleDisplayName.ifBlank {
        googleEmail.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "Member" }
    }

    fun defaultEmail(): String = googleEmail.ifBlank { "student@techedu.app" }

    fun saveStudentSetup(
        fullName: String,
        email: String,
        nationalId: String,
        memberCode: String,
        school: String,
        grade: String,
        specialization: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val resolvedSpec = if (grade == "1st Year") "All specializations" else specialization
            val profile = UserProfile(
                userId = currentUserId,
                role = "student",
                fullName = fullName.trim(),
                email = email.trim(),
                nationalId = nationalId.trim(),
                memberCode = memberCode.trim(),
                school = school.trim(),
                grade = grade.trim(),
                specialization = resolvedSpec.trim(),
                subjects = emptyList(),
                grades = emptyList(),
                setupDone = true
            )
            repository.saveUserProfileAndDirectory(profile)
                .onSuccess {
                    repository.seedInitialContentIfNeeded(school.trim(), fullName.trim())
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Welcome to $school!"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = extractErrorMessage(err)
                        )
                    }
                }
        }
    }

    fun saveTeacherSetup(
        fullName: String,
        email: String,
        teacherCode: String,
        school: String,
        subjects: List<String>,
        grades: List<String>
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val profile = UserProfile(
                userId = currentUserId,
                role = "teacher",
                fullName = fullName.trim().ifBlank { defaultName() },
                email = email.trim().ifBlank { defaultEmail() },
                nationalId = null,
                memberCode = teacherCode.trim(),
                school = school.trim(),
                grade = null,
                specialization = null,
                subjects = subjects,
                grades = grades,
                setupDone = true
            )
            repository.saveUserProfileAndDirectory(profile)
                .onSuccess {
                    repository.seedInitialContentIfNeeded(school.trim(), profile.fullName)
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Teacher workspace ready at $school"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = extractErrorMessage(err)
                        )
                    }
                }
        }
    }

    fun updateBasicProfile(fullName: String, email: String) {
        val current = _uiState.value.profile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val updated = current.copy(fullName = fullName.trim(), email = email.trim())
            repository.saveUserProfileAndDirectory(updated)
                .onSuccess {
                    _uiState.update { it.copy(isBusy = false, statusMessage = "Profile updated") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = extractErrorMessage(err)) }
                }
        }
    }

    fun reopenAcademicSetup(newRole: String? = null) {
        val current = _uiState.value.profile ?: return
        val targetRole = newRole ?: current.role
        val nextCode = when {
            targetRole == current.role -> current.memberCode
            targetRole == "teacher" -> "T-1001"
            else -> "S-${(1000..9999).random()}"
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val updated = current.copy(
                role = targetRole,
                memberCode = nextCode,
                setupDone = false
            )
            repository.saveUserProfileAndDirectory(updated)
                .onSuccess {
                    _uiState.update { it.copy(isBusy = false) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = extractErrorMessage(err)) }
                }
        }
    }

    fun markLessonOpened(lessonId: String) {
        viewModelScope.launch {
            repository.markLessonOpened(lessonId)
        }
    }

    fun markLessonCompleted(lessonId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repository.markLessonCompleted(lessonId)
                .onSuccess {
                    _uiState.update {
                        it.copy(isBusy = false, statusMessage = "Lesson marked as completed!")
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = extractErrorMessage(err))
                    }
                }
        }
    }

    fun submitQuizAttempt(quiz: Quiz, score: Int, durationSec: Int) {
        val school = _uiState.value.profile?.school.orEmpty()
        viewModelScope.launch {
            repository.submitQuizAttempt(quiz, score, durationSec, school)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = extractErrorMessage(err)) }
                }
        }
    }

    fun publishLesson(
        subject: String,
        title: String,
        description: String,
        grades: List<String>,
        durationMins: Int,
        videoName: String?,
        pdfName: String?,
        onSuccess: () -> Unit
    ) {
        val profile = _uiState.value.profile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.publishLesson(
                authorName = profile.fullName,
                school = profile.school.orEmpty(),
                subject = subject,
                title = title,
                description = description,
                grades = grades,
                durationMins = durationMins,
                videoName = videoName,
                pdfName = pdfName
            ).onSuccess {
                _uiState.update {
                    it.copy(isBusy = false, statusMessage = "Lesson published!")
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = extractErrorMessage(err))
                }
            }
        }
    }

    fun createQuiz(
        subject: String,
        title: String,
        durationMins: Int,
        grades: List<String>,
        questions: List<QuizQuestion>,
        onSuccess: () -> Unit
    ) {
        val profile = _uiState.value.profile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.createQuiz(
                authorName = profile.fullName,
                school = profile.school.orEmpty(),
                subject = subject,
                title = title,
                durationMins = durationMins,
                grades = grades,
                questions = questions
            ).onSuccess {
                _uiState.update {
                    it.copy(isBusy = false, statusMessage = "Quiz saved!")
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = extractErrorMessage(err))
                }
            }
        }
    }

    fun selectChatPeer(peerUid: String?) {
        selectedPeerFlow.value = peerUid
        _uiState.update {
            it.copy(
                selectedPeerUid = peerUid,
                activeMessages = if (peerUid == null) emptyList() else it.activeMessages
            )
        }
    }

    fun sendMessage(peerUid: String, peerName: String, text: String) {
        val profile = _uiState.value.profile ?: return
        val school = profile.school.orEmpty()
        viewModelScope.launch {
            repository.sendMessage(
                senderName = profile.fullName,
                peerUid = peerUid,
                peerName = peerName,
                school = school,
                text = text
            ).onFailure { err ->
                _uiState.update { it.copy(errorMessage = extractErrorMessage(err)) }
            }
        }
    }

    fun submitContactMessage(name: String, email: String, message: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.submitContactMessage(name, email, message)
                .onSuccess {
                    _uiState.update {
                        it.copy(isBusy = false, statusMessage = "Message sent to TechEdu support!")
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = extractErrorMessage(err))
                    }
                }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }
}
