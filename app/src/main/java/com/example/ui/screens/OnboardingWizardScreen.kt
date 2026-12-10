package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.TechEduCatalog
import com.example.data.UserProfile

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OnboardingWizardScreen(
    existingProfile: UserProfile?,
    defaultName: String,
    defaultEmail: String,
    isBusy: Boolean,
    errorMessage: String?,
    onCompleteStudent: (
        fullName: String,
        email: String,
        nationalId: String,
        memberCode: String,
        school: String,
        grade: String,
        specialization: String
    ) -> Unit,
    onCompleteTeacher: (
        fullName: String,
        email: String,
        teacherCode: String,
        school: String,
        subjects: List<String>,
        grades: List<String>
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var role by rememberSaveable { mutableStateOf(existingProfile?.role ?: "student") }

    var fullName by rememberSaveable {
        mutableStateOf(existingProfile?.fullName?.takeIf { it.isNotBlank() } ?: defaultName)
    }
    var email by rememberSaveable {
        mutableStateOf(existingProfile?.email?.takeIf { it.isNotBlank() } ?: defaultEmail)
    }
    var nationalId by rememberSaveable { mutableStateOf(existingProfile?.nationalId.orEmpty()) }
    var studentCode by rememberSaveable {
        mutableStateOf(
            existingProfile?.memberCode?.takeIf { it.startsWith("S-") }
                ?: "S-${(1000..9999).random()}"
        )
    }
    var teacherCode by rememberSaveable {
        mutableStateOf(
            existingProfile?.memberCode?.takeIf { it.startsWith("T-") } ?: "T-1001"
        )
    }

    var schoolQuery by rememberSaveable { mutableStateOf("") }
    var selectedSchoolOption by rememberSaveable {
        val current = existingProfile?.school.orEmpty()
        val matched = TechEduCatalog.SCHOOLS.any { it.name == current }
        mutableStateOf(
            when {
                current.isBlank() -> ""
                matched -> current
                else -> "Other"
            }
        )
    }
    var customSchoolName by rememberSaveable {
        val current = existingProfile?.school.orEmpty()
        val matched = TechEduCatalog.SCHOOLS.any { it.name == current }
        mutableStateOf(if (current.isNotBlank() && !matched) current else "")
    }

    var selectedGrade by rememberSaveable { mutableStateOf(existingProfile?.grade.orEmpty()) }
    var selectedSpec by rememberSaveable { mutableStateOf(existingProfile?.specialization.orEmpty()) }
    var customSpecName by rememberSaveable { mutableStateOf("") }

    var selectedTeacherSubjects by rememberSaveable {
        mutableStateOf(existingProfile?.subjects ?: emptyList())
    }
    var selectedTeacherGrades by rememberSaveable {
        mutableStateOf(existingProfile?.grades ?: emptyList())
    }

    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val resolvedSchool = if (selectedSchoolOption == "Other") {
        customSchoolName.trim()
    } else {
        selectedSchoolOption
    }

    val totalSteps = if (role == "student" && selectedGrade == "1st Year") 3 else 4

    BackHandler(enabled = step > 0) {
        localError = null
        step -= 1
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Academic Setup", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (step > 0) {
                        IconButton(
                            onClick = {
                                localError = null
                                step -= 1
                            },
                            modifier = Modifier.testTag("wizard_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous step"
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("wizard_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign Out"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LinearProgressIndicator(
                    progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                val displayError = localError ?: errorMessage
                if (!displayError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = displayError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }

                AnimatedContent(targetState = step, label = "wizard_step") { currentStep ->
                    when (currentStep) {
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    text = "Choose Your Role & Identity",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Select whether you are joining TechEdu as a Student or Faculty Teacher.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RoleSelectCard(
                                        title = "Student",
                                        subtitle = "Lessons, timed quizzes & progress",
                                        selected = role == "student",
                                        onClick = {
                                            role = "student"
                                            localError = null
                                        },
                                        testTag = "role_student_card",
                                        modifier = Modifier.weight(1f)
                                    )
                                    RoleSelectCard(
                                        title = "Teacher",
                                        subtitle = "Publish lessons, quizzes & analytics",
                                        selected = role == "teacher",
                                        onClick = {
                                            role = "teacher"
                                            localError = null
                                        },
                                        testTag = "role_teacher_card",
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    label = { Text("Full Name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_name_input")
                                )

                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text("Email Address") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_email_input")
                                )

                                if (role == "student") {
                                    OutlinedTextField(
                                        value = nationalId,
                                        onValueChange = { input ->
                                            val digits = input.filter { it.isDigit() }.take(14)
                                            nationalId = digits
                                        },
                                        label = { Text("National ID (14 digits)") },
                                        placeholder = { Text("e.g. 30501011234567") },
                                        supportingText = {
                                            Text("${nationalId.length}/14 digits")
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_national_id_input")
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Assigned Student Code",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = studentCode,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Filled.Badge,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = teacherCode,
                                        onValueChange = { teacherCode = it },
                                        label = { Text("Teacher Activation Code") },
                                        placeholder = { Text("T-1001") },
                                        supportingText = {
                                            Text("Faculty code format e.g. T-1001 or T-1002")
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_teacher_code_input")
                                    )
                                }

                                Button(
                                    onClick = {
                                        val cleanName = fullName.trim()
                                        val cleanEmail = email.trim()
                                        if (cleanName.isEmpty()) {
                                            localError = "Please enter your full name."
                                            return@Button
                                        }
                                        if (!cleanEmail.contains("@")) {
                                            localError = "Please enter a valid email address."
                                            return@Button
                                        }
                                        if (role == "student" && nationalId.length != 14) {
                                            localError = "National ID must be exactly 14 digits."
                                            return@Button
                                        }
                                        if (role == "teacher" && teacherCode.trim().length < 3) {
                                            localError = "Please enter a valid teacher code (e.g. T-1001)."
                                            return@Button
                                        }
                                        localError = null
                                        step = 1
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("wizard_step0_next_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Next: Select School")
                                }
                            }
                        }

                        1 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Select Applied Technology School",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                SearchInputField(
                                    query = schoolQuery,
                                    onQueryChange = { schoolQuery = it },
                                    placeholder = "Search schools (WE, STEM, E-TECH…)",
                                    testTag = "school_search_input"
                                )

                                val filteredSchools = TechEduCatalog.SCHOOLS.filter {
                                    schoolQuery.isBlank() ||
                                        it.name.contains(schoolQuery, ignoreCase = true) ||
                                        it.category.contains(schoolQuery, ignoreCase = true)
                                }

                                filteredSchools.forEach { schoolInfo ->
                                    val selected = selectedSchoolOption == schoolInfo.name
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedSchoolOption = schoolInfo.name
                                                localError = null
                                            }
                                            .testTag("school_card_${schoolInfo.badgeText.lowercase()}"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (selected) {
                                                schoolInfo.containerColor
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            }
                                        ),
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) {
                                                schoolInfo.accentColor
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                            }
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(schoolInfo.accentColor),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = schoolInfo.badgeText,
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = schoolInfo.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = schoolInfo.category,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = schoolInfo.accentColor
                                                )
                                            }
                                        }
                                    }
                                }

                                // Other Schools option
                                val otherSelected = selectedSchoolOption == "Other"
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedSchoolOption = "Other"
                                            localError = null
                                        }
                                        .testTag("school_card_other"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (otherSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    ),
                                    border = BorderStroke(
                                        width = if (otherSelected) 2.dp else 1.dp,
                                        color = if (otherSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.School,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Other Applied Tech School",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Enter your custom school name",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (otherSelected) {
                                    OutlinedTextField(
                                        value = customSchoolName,
                                        onValueChange = { customSchoolName = it },
                                        label = { Text("Custom School Name") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("custom_school_name_input")
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (resolvedSchool.isBlank()) {
                                            localError = "Please select or enter your school."
                                            return@Button
                                        }
                                        localError = null
                                        step = 2
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("wizard_step1_next_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        if (role == "student") "Next: Select Grade"
                                        else "Next: Select Subjects"
                                    )
                                }
                            }
                        }

                        2 -> {
                            if (role == "student") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Select Your Academic Year",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "1st Year students study all specializations at $resolvedSchool. 2nd & 3rd Year students pick one track.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    TechEduCatalog.GRADES.forEach { grade ->
                                        val selected = selectedGrade == grade
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedGrade = grade
                                                    localError = null
                                                }
                                                .testTag("grade_option_${grade.replace(" ", "_").lowercase()}"),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                }
                                            ),
                                            border = BorderStroke(
                                                if (selected) 2.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = grade,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = if (grade == "1st Year") {
                                                            "Foundation year • All tracks"
                                                        } else {
                                                            "Focused specialization track"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (selectedGrade.isBlank()) {
                                                localError = "Please select your grade year."
                                                return@Button
                                            }
                                            localError = null
                                            if (selectedGrade == "1st Year") {
                                                onCompleteStudent(
                                                    fullName,
                                                    email,
                                                    nationalId,
                                                    studentCode,
                                                    resolvedSchool,
                                                    selectedGrade,
                                                    "All specializations"
                                                )
                                            } else {
                                                step = 3
                                            }
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("wizard_step2_student_next_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                        } else {
                                            Text(
                                                if (selectedGrade == "1st Year") "Finish Setup"
                                                else "Next: Select Specialization"
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Teacher Subjects Step
                                val schoolSubjects = TechEduCatalog.allSubjectsForSchool(resolvedSchool)
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Select Subjects You Teach",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Choose one or more technical or general subjects at $resolvedSchool.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { selectedTeacherSubjects = schoolSubjects },
                                            modifier = Modifier.testTag("teacher_select_all_subjects")
                                        ) {
                                            Text("Select All")
                                        }
                                        OutlinedButton(
                                            onClick = { selectedTeacherSubjects = emptyList() },
                                            modifier = Modifier.testTag("teacher_clear_subjects")
                                        ) {
                                            Text("Clear")
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        schoolSubjects.forEach { subject ->
                                            val isSelected = selectedTeacherSubjects.contains(subject)
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedTeacherSubjects = if (isSelected) {
                                                        selectedTeacherSubjects - subject
                                                    } else {
                                                        selectedTeacherSubjects + subject
                                                    }
                                                },
                                                label = { Text(subject) },
                                                leadingIcon = if (isSelected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null,
                                                modifier = Modifier.testTag(
                                                    "teacher_subject_${subject.replace(" ", "_").lowercase()}"
                                                )
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (selectedTeacherSubjects.isEmpty()) {
                                                localError = "Please select at least one subject."
                                                return@Button
                                            }
                                            localError = null
                                            step = 3
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("wizard_step2_teacher_next_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Next: Select Grades")
                                    }
                                }
                            }
                        }

                        3 -> {
                            if (role == "student") {
                                val specs = TechEduCatalog.specsForSchool(resolvedSchool)
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Choose Your Specialization",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    specs.forEach { spec ->
                                        val selected = selectedSpec == spec
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedSpec = spec
                                                    localError = null
                                                }
                                                .testTag("spec_card_${spec.replace(" ", "_").lowercase()}"),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                }
                                            ),
                                            border = BorderStroke(
                                                if (selected) 2.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = spec,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (selectedSchoolOption == "Other") {
                                        OutlinedTextField(
                                            value = customSpecName,
                                            onValueChange = {
                                                customSpecName = it
                                                if (it.isNotBlank()) selectedSpec = it
                                            },
                                            label = { Text("Or enter custom specialization") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val finalSpec = selectedSpec.ifBlank { customSpecName.trim() }
                                            if (finalSpec.isBlank()) {
                                                localError = "Please select your specialization."
                                                return@Button
                                            }
                                            localError = null
                                            onCompleteStudent(
                                                fullName,
                                                email,
                                                nationalId,
                                                studentCode,
                                                resolvedSchool,
                                                selectedGrade,
                                                finalSpec
                                            )
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("wizard_finish_student_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                        } else {
                                            Text("Finish & Enter Student Portal")
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Select Grades You Teach",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TechEduCatalog.GRADES.forEach { grade ->
                                        val selected = selectedTeacherGrades.contains(grade)
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedTeacherGrades = if (selected) {
                                                        selectedTeacherGrades - grade
                                                    } else {
                                                        selectedTeacherGrades + grade
                                                    }
                                                }
                                                .testTag("teacher_grade_${grade.replace(" ", "_").lowercase()}"),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                }
                                            ),
                                            border = BorderStroke(
                                                if (selected) 2.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = grade,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (selectedTeacherGrades.isEmpty()) {
                                                localError = "Please select at least one grade."
                                                return@Button
                                            }
                                            localError = null
                                            onCompleteTeacher(
                                                fullName,
                                                email,
                                                teacherCode,
                                                resolvedSchool,
                                                selectedTeacherSubjects,
                                                selectedTeacherGrades
                                            )
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("wizard_finish_teacher_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                        } else {
                                            Text("Finish & Enter Teacher Portal")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleSelectCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
