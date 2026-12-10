package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.QuizQuestion
import com.example.data.TechEduCatalog
import com.example.ui.TechEduUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary

enum class TeacherTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Home", Icons.Filled.Dashboard),
    LESSONS("Lessons", Icons.Filled.MenuBook),
    ADD_LESSON("Add", Icons.Filled.AddCircle),
    CREATE_QUIZ("Quiz", Icons.Filled.Quiz),
    MESSAGES("Chat", Icons.Filled.Forum)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherMainScreen(
    uiState: TechEduUiState,
    onPublishLesson: (
        subject: String,
        title: String,
        description: String,
        grades: List<String>,
        durationMins: Int,
        videoName: String?,
        pdfName: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onCreateQuiz: (
        subject: String,
        title: String,
        durationMins: Int,
        grades: List<String>,
        questions: List<QuizQuestion>,
        onSuccess: () -> Unit
    ) -> Unit,
    onSelectChatPeer: (String?) -> Unit,
    onSendMessage: (peerUid: String, peerName: String, text: String) -> Unit,
    onReopenWizard: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(TeacherTab.DASHBOARD) }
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
                                text = "TechEdu Faculty",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$school • ${profile.subjects.take(2).joinToString(", ")}",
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
                                .testTag("teacher_settings_avatar"),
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
                        TeacherTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("teacher_tab_${tab.name.lowercase()}")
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
                        TeacherTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("teacher_rail_${tab.name.lowercase()}")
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
                        TeacherTab.DASHBOARD -> TeacherDashboardTab(
                            uiState = uiState,
                            onNavigateTab = { selectedTab = it },
                            onReopenWizard = onReopenWizard
                        )

                        TeacherTab.LESSONS -> TeacherLessonsTab(uiState = uiState)

                        TeacherTab.ADD_LESSON -> TeacherAddLessonTab(
                            uiState = uiState,
                            onPublishLesson = { sub, title, desc, grades, dur, video, pdf ->
                                onPublishLesson(sub, title, desc, grades, dur, video, pdf) {
                                    selectedTab = TeacherTab.LESSONS
                                }
                            }
                        )

                        TeacherTab.CREATE_QUIZ -> TeacherCreateQuizTab(
                            uiState = uiState,
                            onCreateQuiz = { sub, title, dur, grades, qs ->
                                onCreateQuiz(sub, title, dur, grades, qs) {
                                    selectedTab = TeacherTab.DASHBOARD
                                }
                            }
                        )

                        TeacherTab.MESSAGES -> SchoolMessagesWorkspace(
                            currentUserId = profile.userId,
                            school = school,
                            peersLabel = "Students at $school",
                            peers = uiState.studentPeers,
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

@Composable
private fun TeacherDashboardTab(
    uiState: TechEduUiState,
    onNavigateTab: (TeacherTab) -> Unit,
    onReopenWizard: () -> Unit
) {
    val profile = uiState.profile ?: return
    val schoolLessons = uiState.lessons
    val schoolQuizzes = uiState.quizzes
    val studentCount = uiState.studentPeers.size
    val attemptCount = uiState.schoolQuizAttempts.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GradientBannerCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Welcome, ${profile.fullName}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${profile.school} • Teaching ${profile.subjects.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Lessons",
                value = "${schoolLessons.size}",
                icon = Icons.Filled.MenuBook,
                accentColor = IndigoPrimary,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Students",
                value = "$studentCount",
                icon = Icons.Filled.Groups,
                accentColor = CyanSpark,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Active Quizzes",
                value = "${schoolQuizzes.size}",
                icon = Icons.Filled.Quiz,
                accentColor = EmeraldSuccess,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Quiz Attempts",
                value = "$attemptCount",
                icon = Icons.Filled.Assessment,
                accentColor = AmberWarning,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Quick Actions",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onNavigateTab(TeacherTab.ADD_LESSON) },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("teacher_quick_add_lesson"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("+ Add Lesson")
            }
            OutlinedButton(
                onClick = { onNavigateTab(TeacherTab.CREATE_QUIZ) },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("teacher_quick_create_quiz"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("+ Create Quiz")
            }
        }

        OutlinedButton(
            onClick = onReopenWizard,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("teacher_edit_teaching_setup"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Edit Teaching School, Subjects & Grades")
        }
    }
}

@Composable
private fun TeacherLessonsTab(uiState: TechEduUiState) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSubject by rememberSaveable { mutableStateOf("All") }
    val profile = uiState.profile ?: return
    val subjectTabs = listOf("All") + (profile.subjects.ifEmpty {
        TechEduCatalog.allSubjectsForSchool(profile.school.orEmpty())
    })

    val filtered = uiState.lessons.filter { lesson ->
        val subOk = selectedSubject == "All" || lesson.subject == selectedSubject
        val searchOk = searchQuery.isBlank() ||
            lesson.title.contains(searchQuery, ignoreCase = true) ||
            lesson.subject.contains(searchQuery, ignoreCase = true)
        subOk && searchOk
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SearchInputField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search published lessons…",
            testTag = "teacher_lesson_search"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subjectTabs.forEach { subject ->
                FilterChip(
                    selected = selectedSubject == subject,
                    onClick = { selectedSubject = subject },
                    label = { Text(subject) }
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.MenuBook,
                title = "No lessons yet",
                subtitle = "Publish a lesson from the Add tab to share materials with students."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { lesson ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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
                                Text(
                                    text = "${lesson.durationMins} mins",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                text = "Grades: ${lesson.grades.joinToString(", ")} • Author: ${lesson.authorName}",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherAddLessonTab(
    uiState: TechEduUiState,
    onPublishLesson: (
        subject: String,
        title: String,
        description: String,
        grades: List<String>,
        durationMins: Int,
        videoName: String?,
        pdfName: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val profile = uiState.profile ?: return
    val availableSubjects = profile.subjects.ifEmpty {
        TechEduCatalog.allSubjectsForSchool(profile.school.orEmpty())
    }

    var title by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf(availableSubjects.firstOrNull().orEmpty()) }
    var description by rememberSaveable { mutableStateOf("") }
    var durationStr by rememberSaveable { mutableStateOf("20") }
    var targetGrades by rememberSaveable {
        mutableStateOf(profile.grades.ifEmpty { TechEduCatalog.GRADES })
    }
    var videoName by rememberSaveable { mutableStateOf<String?>(null) }
    var pdfName by rememberSaveable { mutableStateOf<String?>(null) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { videoName = queryDisplayName(context, it) ?: "lesson_video.mp4" }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { pdfName = queryDisplayName(context, it) ?: "lesson_notes.pdf" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Publish a New Lesson",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        if (!localError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = localError!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Lesson Title") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_lesson_title_input")
        )

        Text("Subject", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableSubjects.forEach { sub ->
                FilterChip(
                    selected = subject == sub,
                    onClick = { subject = sub },
                    label = { Text(sub) }
                )
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Lesson Description & Learning Objectives") },
            minLines = 3,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_lesson_description_input")
        )

        OutlinedTextField(
            value = durationStr,
            onValueChange = { durationStr = it.filter { ch -> ch.isDigit() }.take(3) },
            label = { Text("Duration (minutes)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Target Grades", style = MaterialTheme.typography.labelLarge)
        TechEduCatalog.GRADES.forEach { grade ->
            val checked = targetGrades.contains(grade)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        targetGrades = if (checked) targetGrades - grade else targetGrades + grade
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { isChecked ->
                        targetGrades = if (isChecked) targetGrades + grade else targetGrades - grade
                    }
                )
                Text(text = grade, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { videoPicker.launch(arrayOf("video/*")) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("attach_video_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(videoName ?: "Attach Video", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { documentPicker.launch(arrayOf("application/pdf", "*/*")) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("attach_pdf_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(pdfName ?: "Attach PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Button(
            onClick = {
                val cleanTitle = title.trim()
                if (cleanTitle.isEmpty()) {
                    localError = "Please enter a lesson title."
                    return@Button
                }
                if (subject.isBlank()) {
                    localError = "Please select a subject."
                    return@Button
                }
                if (targetGrades.isEmpty()) {
                    localError = "Select at least one target grade."
                    return@Button
                }
                localError = null
                onPublishLesson(
                    subject,
                    cleanTitle,
                    description.trim().ifBlank { "Applied technology study module for $subject." },
                    targetGrades,
                    durationStr.toIntOrNull()?.coerceIn(1, 300) ?: 20,
                    videoName,
                    pdfName
                )
            },
            enabled = !uiState.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("publish_lesson_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (uiState.isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            } else {
                Text("Publish Lesson")
            }
        }
    }
}

private data class DraftQuizQuestion(
    val prompt: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctIndex: Int = 0
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherCreateQuizTab(
    uiState: TechEduUiState,
    onCreateQuiz: (
        subject: String,
        title: String,
        durationMins: Int,
        grades: List<String>,
        questions: List<QuizQuestion>
    ) -> Unit
) {
    val profile = uiState.profile ?: return
    val availableSubjects = profile.subjects.ifEmpty {
        TechEduCatalog.allSubjectsForSchool(profile.school.orEmpty())
    }

    var title by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf(availableSubjects.firstOrNull().orEmpty()) }
    var durationStr by rememberSaveable { mutableStateOf("10") }
    var targetGrades by rememberSaveable {
        mutableStateOf(profile.grades.ifEmpty { TechEduCatalog.GRADES })
    }
    val questions = remember { mutableStateListOf(DraftQuizQuestion()) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Create Timed Quiz",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        if (!localError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = localError!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Quiz Title") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_quiz_title_input")
        )

        Text("Subject", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableSubjects.forEach { sub ->
                FilterChip(
                    selected = subject == sub,
                    onClick = { subject = sub },
                    label = { Text(sub) }
                )
            }
        }

        OutlinedTextField(
            value = durationStr,
            onValueChange = { durationStr = it.filter { ch -> ch.isDigit() }.take(3) },
            label = { Text("Time Limit (minutes)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        questions.forEachIndexed { idx, draft ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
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
                            text = "Question ${idx + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (questions.size > 1) {
                            IconButton(onClick = { questions.removeAt(idx) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remove question"
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft.prompt,
                        onValueChange = { questions[idx] = draft.copy(prompt = it) },
                        label = { Text("Question Prompt") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val optValues = listOf(draft.optionA, draft.optionB, draft.optionC, draft.optionD)
                    val optLabels = listOf("Option A", "Option B", "Option C", "Option D")
                    optLabels.forEachIndexed { optIdx, optLabel ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = draft.correctIndex == optIdx,
                                onClick = { questions[idx] = draft.copy(correctIndex = optIdx) }
                            )
                            OutlinedTextField(
                                value = optValues[optIdx],
                                onValueChange = { newText ->
                                    questions[idx] = when (optIdx) {
                                        0 -> draft.copy(optionA = newText)
                                        1 -> draft.copy(optionB = newText)
                                        2 -> draft.copy(optionC = newText)
                                        else -> draft.copy(optionD = newText)
                                    }
                                },
                                label = { Text(optLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { questions.add(DraftQuizQuestion()) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_question_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.size(6.dp))
            Text("Add Another Question")
        }

        Button(
            onClick = {
                val cleanTitle = title.trim()
                if (cleanTitle.isEmpty()) {
                    localError = "Please enter a quiz title."
                    return@Button
                }
                if (subject.isBlank()) {
                    localError = "Please select a subject."
                    return@Button
                }
                val parsedQuestions = questions.map {
                    QuizQuestion(
                        prompt = it.prompt.trim(),
                        options = listOf(
                            it.optionA.trim(),
                            it.optionB.trim(),
                            it.optionC.trim(),
                            it.optionD.trim()
                        ),
                        correctIndex = it.correctIndex
                    )
                }
                val invalid = parsedQuestions.any { q ->
                    q.prompt.isBlank() || q.options.any { opt -> opt.isBlank() }
                }
                if (invalid) {
                    localError = "Fill in every question prompt and all four options."
                    return@Button
                }
                localError = null
                onCreateQuiz(
                    subject,
                    cleanTitle,
                    durationStr.toIntOrNull()?.coerceIn(1, 180) ?: 10,
                    targetGrades.ifEmpty { TechEduCatalog.GRADES },
                    parsedQuestions
                )
            },
            enabled = !uiState.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_quiz_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (uiState.isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            } else {
                Text("Save & Publish Quiz")
            }
        }
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else null
        }
    }.getOrNull()
}
