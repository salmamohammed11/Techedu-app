package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthAttemptResult
import com.example.auth.GoogleAuthHelper
import com.example.data.Lesson
import com.example.data.Quiz
import com.example.data.TechEduRepository
import com.example.ui.TechEduViewModel
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.ContactSupportScreen
import com.example.ui.screens.LessonDetailScreen
import com.example.ui.screens.OnboardingWizardScreen
import com.example.ui.screens.QuizAttemptOutcome
import com.example.ui.screens.QuizResultScreen
import com.example.ui.screens.QuizRunnerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentMainScreen
import com.example.ui.screens.TeacherMainScreen
import com.example.ui.theme.TechEduTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TechEduTheme {
                TechEduAppRoot()
            }
        }
    }
}

private sealed interface PortalOverlay {
    data object None : PortalOverlay
    data class LessonDetail(val lessonId: String) : PortalOverlay
    data class QuizRun(val quizId: String) : PortalOverlay
    data class QuizResult(val outcome: QuizAttemptOutcome) : PortalOverlay
    data object Settings : PortalOverlay
    data object Contact : PortalOverlay
}

@Composable
private fun TechEduAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentUser by GoogleAuthHelper.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = null)

    var isSigningIn by rememberSaveable { mutableStateOf(false) }
    var authError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            when (val res = GoogleAuthHelper.attemptAutoSignIn(context)) {
                is AuthAttemptResult.Failure -> authError = res.message
                else -> Unit
            }
        }
    }

    val user = currentUser
    if (user == null) {
        AuthLandingScreen(
            isSigningIn = isSigningIn,
            errorMessage = authError,
            onGoogleSignInClick = {
                scope.launch {
                    isSigningIn = true
                    authError = null
                    when (val res = GoogleAuthHelper.onGoogleSignInClicked(context)) {
                        is AuthAttemptResult.Failure -> authError = res.message
                        else -> Unit
                    }
                    isSigningIn = false
                }
            }
        )
    } else {
        AuthenticatedWorkspace(
            uid = user.uid,
            displayName = user.displayName.orEmpty(),
            email = user.email.orEmpty(),
            onSignOut = {
                scope.launch {
                    GoogleAuthHelper.signOut(context)
                }
            }
        )
    }
}

@Composable
private fun AuthenticatedWorkspace(
    uid: String,
    displayName: String,
    email: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: TechEduViewModel = viewModel(
        key = uid,
        factory = androidx.lifecycle.viewmodel.viewModelFactory {
            addInitializer(TechEduViewModel::class) {
                TechEduViewModel(
                    repository = TechEduRepository(context.applicationContext),
                    currentUserId = uid,
                    googleDisplayName = displayName,
                    googleEmail = email
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var overlay by remember { mutableStateOf<PortalOverlay>(PortalOverlay.None) }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.statusMessage ?: uiState.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { rootPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(rootPadding)
        ) {
            if (uiState.isLoadingProfile) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                val profile = uiState.profile
                if (profile == null || !profile.setupDone) {
                    OnboardingWizardScreen(
                        existingProfile = profile,
                        defaultName = viewModel.defaultName(),
                        defaultEmail = viewModel.defaultEmail(),
                        isBusy = uiState.isBusy,
                        errorMessage = uiState.errorMessage,
                        onCompleteStudent = viewModel::saveStudentSetup,
                        onCompleteTeacher = viewModel::saveTeacherSetup,
                        onSignOut = onSignOut
                    )
                } else {
                    when (val activeOverlay = overlay) {
                        is PortalOverlay.LessonDetail -> {
                            val lesson: Lesson? =
                                uiState.lessons.firstOrNull { it.id == activeOverlay.lessonId }
                            if (lesson != null) {
                                LessonDetailScreen(
                                    lesson = lesson,
                                    isCompleted = uiState.lessonProgress[lesson.id]?.completed == true,
                                    isBusy = uiState.isBusy,
                                    onMarkCompleted = { viewModel.markLessonCompleted(lesson.id) },
                                    onBack = { overlay = PortalOverlay.None }
                                )
                            } else {
                                overlay = PortalOverlay.None
                            }
                        }

                        is PortalOverlay.QuizRun -> {
                            val quiz: Quiz? =
                                uiState.quizzes.firstOrNull { it.id == activeOverlay.quizId }
                            if (quiz != null) {
                                QuizRunnerScreen(
                                    quiz = quiz,
                                    onSubmit = { outcome ->
                                        viewModel.submitQuizAttempt(
                                            quiz = outcome.quiz,
                                            score = outcome.score,
                                            durationSec = outcome.elapsedSec
                                        )
                                        overlay = PortalOverlay.QuizResult(outcome)
                                    },
                                    onExit = { overlay = PortalOverlay.None }
                                )
                            } else {
                                overlay = PortalOverlay.None
                            }
                        }

                        is PortalOverlay.QuizResult -> {
                            QuizResultScreen(
                                outcome = activeOverlay.outcome,
                                onDone = { overlay = PortalOverlay.None }
                            )
                        }

                        PortalOverlay.Settings -> {
                            SettingsScreen(
                                profile = profile,
                                isBusy = uiState.isBusy,
                                onSaveBasicInfo = viewModel::updateBasicProfile,
                                onReopenWizard = {
                                    overlay = PortalOverlay.None
                                    viewModel.reopenAcademicSetup(null)
                                },
                                onSwitchRole = { targetRole ->
                                    overlay = PortalOverlay.None
                                    viewModel.reopenAcademicSetup(targetRole)
                                },
                                onOpenContact = { overlay = PortalOverlay.Contact },
                                onSignOut = onSignOut,
                                onBack = { overlay = PortalOverlay.None }
                            )
                        }

                        PortalOverlay.Contact -> {
                            ContactSupportScreen(
                                defaultName = profile.fullName,
                                defaultEmail = profile.email,
                                isBusy = uiState.isBusy,
                                onSubmit = viewModel::submitContactMessage,
                                onBack = { overlay = PortalOverlay.Settings }
                            )
                        }

                        PortalOverlay.None -> {
                            if (profile.role == "teacher") {
                                TeacherMainScreen(
                                    uiState = uiState,
                                    onPublishLesson = viewModel::publishLesson,
                                    onCreateQuiz = viewModel::createQuiz,
                                    onSelectChatPeer = viewModel::selectChatPeer,
                                    onSendMessage = viewModel::sendMessage,
                                    onReopenWizard = { viewModel.reopenAcademicSetup(null) },
                                    onOpenSettings = { overlay = PortalOverlay.Settings }
                                )
                            } else {
                                StudentMainScreen(
                                    uiState = uiState,
                                    onOpenLesson = { lesson ->
                                        viewModel.markLessonOpened(lesson.id)
                                        overlay = PortalOverlay.LessonDetail(lesson.id)
                                    },
                                    onStartQuiz = { quiz ->
                                        overlay = PortalOverlay.QuizRun(quiz.id)
                                    },
                                    onSelectChatPeer = viewModel::selectChatPeer,
                                    onSendMessage = viewModel::sendMessage,
                                    onOpenSettings = { overlay = PortalOverlay.Settings }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
