package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Lesson
import com.example.data.Quiz
import com.example.data.TechEduCatalog
import com.example.ui.TechEduUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary

enum class StudentTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    LESSONS("Lessons", Icons.Filled.MenuBook),
    QUIZZES("Quizzes", Icons.Filled.Quiz),
    PROGRESS("Progress", Icons.Filled.BarChart),
    MESSAGES("Chat", Icons.Filled.Forum)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentMainScreen(
    uiState: TechEduUiState,
    onOpenLesson: (Lesson) -> Unit,
    onStartQuiz: (Quiz) -> Unit,
    onSelectChatPeer: (String?) -> Unit,
    onSendMessage: (peerUid: String, peerName: String, text: String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(StudentTab.HOME) }
    var selectedSubjectFilter by rememberSaveable { mutableStateOf("All") }
    var lessonSearch by rememberSaveable { mutableStateOf("") }

    val profile = uiState.profile ?: return
    val school = profile.school.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "TechEdu Student",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = listOfNotNull(
                                    profile.school,
                                    profile.grade,
                                    profile.specialization
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        Surface(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clickable { onOpenSettings() }
                                .testTag("student_settings_avatar"),
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AvatarCircle(name = profile.fullName, size = 32.dp)
                                Text(
                                    text = profile.memberCode,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        StudentTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("student_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        StudentTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("student_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 16.dp)
                ) {
                    when (selectedTab) {
                        StudentTab.HOME -> StudentDashboardTab(
                            uiState = uiState,
                            onNavigateTab = { selectedTab = it },
                            onJumpToSubject = { subject ->
                                selectedSubjectFilter = subject
                                selectedTab = StudentTab.LESSONS
                            },
                            onOpenLesson = onOpenLesson,
                            onStartQuiz = onStartQuiz
                        )

                        StudentTab.LESSONS -> StudentLessonsTab(
                            uiState = uiState,
                            searchQuery = lessonSearch,
                            onSearchChange = { lessonSearch = it },
                            selectedSubject = selectedSubjectFilter,
                            onSelectSubject = { selectedSubjectFilter = it },
                            onOpenLesson = onOpenLesson
                        )

                        StudentTab.QUIZZES -> StudentQuizzesTab(
                            uiState = uiState,
                            onStartQuiz = onStartQuiz
                        )

                        StudentTab.PROGRESS -> StudentProgressTab(uiState = uiState)

                        StudentTab.MESSAGES -> SchoolMessagesWorkspace(
                            currentUserId = profile.userId,
                            school = school,
                            peersLabel = "Teachers at $school",
                            peers = uiState.teacherPeers,
                            conversations = uiState.conversations,
                            selectedPeerUid = uiState.selectedPeerUid,
                            activeMessages = uiState.activeMessages,
                            onSelectPeer = onSelectChatPeer,
                            onSendMessage = onSendMessage,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentDashboardTab(
    uiState: TechEduUiState,
    onNavigateTab: (StudentTab) -> Unit,
    onJumpToSubject: (String) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onStartQuiz: (Quiz) -> Unit
) {
    val profile = uiState.profile ?: return
    val lessons = uiState.visibleStudentLessons
    val quizzes = uiState.visibleStudentQuizzes
    val completedCount = lessons.count { uiState.lessonProgress[it.id]?.completed == true }
    val progressPct = if (lessons.isNotEmpty()) completedCount.toFloat() / lessons.size.toFloat() else 0f

    val recentLesson = lessons.maxByOrNull { lesson ->
        uiState.lessonProgress[lesson.id]?.lastOpenedAt?.toDate()?.time ?: 0L
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GradientBannerCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Welcome back, ${profile.fullName.substringBefore(" ")}!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Overall Lesson Progress: $completedCount of ${lessons.size} completed (${(progressPct * 100).toInt()}%)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
                LinearProgressIndicator(
                    progress = { progressPct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = CyanSpark,
                    trackColor = Color.White.copy(alpha = 0.22f)
                )
            }
        }

        // Quick Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionButton(
                title = "Lessons",
                subtitle = "${lessons.size} available",
                icon = Icons.Filled.MenuBook,
                onClick = { onNavigateTab(StudentTab.LESSONS) },
                testTag = "quick_lessons_button",
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                title = "Quizzes",
                subtitle = "${quizzes.size} active",
                icon = Icons.Filled.Quiz,
                onClick = { onNavigateTab(StudentTab.QUIZZES) },
                testTag = "quick_quizzes_button",
                modifier = Modifier.weight(1f)
            )
        }

        // Continue Learning Card
        if (recentLesson != null) {
            Text(
                text = "Continue Learning",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLesson(recentLesson) }
                    .testTag("continue_learning_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircle,
                        contentDescription = "Resume lesson",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        SubjectPill(subject = recentLesson.subject)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = recentLesson.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${recentLesson.durationMins} mins • ${recentLesson.authorName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // My Subjects Chips
        if (uiState.studentSubjects.isNotEmpty()) {
            Text(
                text = "My Subjects",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.studentSubjects.forEach { subject ->
                    FilterChip(
                        selected = false,
                        onClick = { onJumpToSubject(subject) },
                        label = { Text(subject) },
                        modifier = Modifier.testTag(
                            "dashboard_subject_${subject.replace(" ", "_").lowercase()}"
                        )
                    )
                }
            }
        }

        // Upcoming Quizzes
        if (quizzes.isNotEmpty()) {
            Text(
                text = "Upcoming Quizzes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            quizzes.take(2).forEach { quiz ->
                QuizSummaryCard(
                    quiz = quiz,
                    bestScoreText = uiState.quizResults
                        .filter { it.quizId == quiz.id }
                        .maxByOrNull { it.score }
                        ?.let { "Best: ${it.score}/${it.total}" },
                    onStart = { onStartQuiz(quiz) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun QuickActionButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StudentLessonsTab(
    uiState: TechEduUiState,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedSubject: String,
    onSelectSubject: (String) -> Unit,
    onOpenLesson: (Lesson) -> Unit
) {
    val allLessons = uiState.visibleStudentLessons
    val subjects = listOf("All") + uiState.studentSubjects
    val filtered = allLessons.filter { lesson ->
        val subjectMatch = selectedSubject == "All" || lesson.subject == selectedSubject
        val searchMatch = searchQuery.isBlank() ||
            lesson.title.contains(searchQuery, ignoreCase = true) ||
            lesson.subject.contains(searchQuery, ignoreCase = true) ||
            lesson.description.contains(searchQuery, ignoreCase = true)
        subjectMatch && searchMatch
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SearchInputField(
            query = searchQuery,
            onQueryChange = onSearchChange,
            placeholder = "Search lessons or topics…",
            testTag = "student_lesson_search"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subjects.forEach { subject ->
                FilterChip(
                    selected = selectedSubject == subject,
                    onClick = { onSelectSubject(subject) },
                    label = { Text(subject) }
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.AutoStories,
                title = "No matching lessons",
                subtitle = "Try clearing the filter or ask your teacher to publish a lesson for this subject."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { lesson ->
                    val done = uiState.lessonProgress[lesson.id]?.completed == true
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenLesson(lesson) }
                            .testTag("lesson_card_${lesson.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SubjectPill(subject = lesson.subject)
                                StatusBadge(
                                    text = if (done) "Done" else "New",
                                    containerColor = if (done) EmeraldContainer else MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = if (done) EmeraldSuccess else MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lesson.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${lesson.durationMins} mins • ${lesson.authorName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentQuizzesTab(
    uiState: TechEduUiState,
    onStartQuiz: (Quiz) -> Unit
) {
    val quizzes = uiState.visibleStudentQuizzes
    if (quizzes.isEmpty()) {
        Box(modifier = Modifier.padding(top = 16.dp)) {
            EmptyStateCard(
                icon = Icons.Filled.Quiz,
                title = "No quizzes available yet",
                subtitle = "Quizzes published by your school teachers will appear here."
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(quizzes, key = { it.id }) { quiz ->
                val bestResult = uiState.quizResults
                    .filter { it.quizId == quiz.id }
                    .maxByOrNull { it.score }
                QuizSummaryCard(
                    quiz = quiz,
                    bestScoreText = bestResult?.let { "Best: ${it.score}/${it.total}" },
                    onStart = { onStartQuiz(quiz) }
                )
            }
        }
    }
}

@Composable
private fun QuizSummaryCard(
    quiz: Quiz,
    bestScoreText: String?,
    onStart: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_card_${quiz.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubjectPill(subject = quiz.subject)
                if (bestScoreText != null) {
                    StatusBadge(
                        text = bestScoreText,
                        containerColor = EmeraldContainer,
                        contentColor = EmeraldSuccess
                    )
                }
            }
            Text(
                text = quiz.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${quiz.questions.size} questions • ${quiz.durationMins} mins",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("start_quiz_${quiz.id}")
                ) {
                    Text(if (bestScoreText != null) "Retake" else "Start Quiz")
                }
            }
        }
    }
}

@Composable
private fun StudentProgressTab(uiState: TechEduUiState) {
    val lessons = uiState.visibleStudentLessons
    val completedCount = lessons.count { uiState.lessonProgress[it.id]?.completed == true }
    val results = uiState.quizResults
    val avgPct = if (results.isNotEmpty()) {
        results.map { (it.score * 100f) / it.total.coerceAtLeast(1) }.average().toInt()
    } else 0
    val totalQuizSec = results.sumOf { it.durationSec }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Academic Progress",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Lessons Done",
                value = "$completedCount/${lessons.size}",
                icon = Icons.Filled.CheckCircle,
                accentColor = EmeraldSuccess,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Quizzes Taken",
                value = "${results.size}",
                icon = Icons.Filled.Quiz,
                accentColor = IndigoPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Average Score",
                value = "$avgPct%",
                icon = Icons.Filled.BarChart,
                accentColor = AmberWarning,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Quiz Time",
                value = "${totalQuizSec / 60}m ${totalQuizSec % 60}s",
                icon = Icons.Filled.Schedule,
                accentColor = CyanSpark,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Progress by Subject",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        uiState.studentSubjects.forEach { subject ->
            val subLessons = lessons.filter { it.subject == subject }
            val subDone = subLessons.count { uiState.lessonProgress[it.id]?.completed == true }
            val fraction = if (subLessons.isNotEmpty()) {
                subDone.toFloat() / subLessons.size.toFloat()
            } else 0f

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = subject,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$subDone/${subLessons.size} lessons",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = TechEduCatalog.subjectColor(subject)
                    )
                }
            }
        }
    }
}
