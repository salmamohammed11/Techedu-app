package com.example.data

import androidx.compose.ui.graphics.Color

data class SchoolInfo(
    val name: String,
    val category: String,
    val specs: List<String>,
    val accentColor: Color,
    val containerColor: Color,
    val badgeText: String
)

data class SeedLessonTemplate(
    val school: String,
    val subject: String,
    val title: String,
    val description: String,
    val grades: List<String>,
    val durationMins: Int,
    val videoName: String? = null,
    val pdfName: String? = null
)

data class SeedQuizTemplate(
    val school: String,
    val subject: String,
    val title: String,
    val durationMins: Int,
    val grades: List<String>,
    val questions: List<QuizQuestion>
)

object TechEduCatalog {

    val SCHOOLS: List<SchoolInfo> = listOf(
        SchoolInfo(
            name = "WE School",
            category = "IT & Networking",
            specs = listOf("Network", "Programming", "AI", "Telecommunication", "Graphic Design"),
            accentColor = Color(0xFF4F46E5),
            containerColor = Color(0xFFEEF2FF),
            badgeText = "WE"
        ),
        SchoolInfo(
            name = "STEM School",
            category = "Engineering",
            specs = listOf(
                "Mechatronics",
                "Robotics",
                "Electrical Engineering",
                "Renewable Energy",
                "CAD & Design"
            ),
            accentColor = Color(0xFF0284C7),
            containerColor = Color(0xFFE0F2FE),
            badgeText = "ST"
        ),
        SchoolInfo(
            name = "E-TECH School",
            category = "Electronics",
            specs = listOf(
                "Embedded Systems",
                "Industrial Electronics",
                "Communications",
                "Internet of Things",
                "PCB Design"
            ),
            accentColor = Color(0xFF0D9488),
            containerColor = Color(0xFFCCFBF1),
            badgeText = "ET"
        ),
        SchoolInfo(
            name = "BTS School",
            category = "Business & Technology",
            specs = listOf(
                "Business Analytics",
                "E-Commerce",
                "Digital Marketing",
                "Accounting Systems",
                "Project Management"
            ),
            accentColor = Color(0xFFD97706),
            containerColor = Color(0xFFFEF3C7),
            badgeText = "BT"
        ),
        SchoolInfo(
            name = "ACET School",
            category = "Information Technology",
            specs = listOf(
                "Software Development",
                "Networks",
                "Data Science",
                "Cyber Security",
                "Web Design"
            ),
            accentColor = Color(0xFF7C3AED),
            containerColor = Color(0xFFF3E8FF),
            badgeText = "AC"
        )
    )

    val DEFAULT_SPECS: List<String> = listOf(
        "Network",
        "Programming",
        "AI",
        "Telecommunication",
        "Graphic Design"
    )

    val GRADES: List<String> = listOf("1st Year", "2nd Year", "3rd Year")

    val GENERAL_SUBJECTS: List<String> = listOf(
        "Math",
        "Physics",
        "Arabic",
        "English",
        "Religion",
        "National Education",
        "Studies",
        "Economics"
    )

    fun schoolByName(schoolName: String): SchoolInfo? =
        SCHOOLS.firstOrNull { it.name.equals(schoolName.trim(), ignoreCase = true) }

    fun specsForSchool(schoolName: String): List<String> =
        schoolByName(schoolName)?.specs ?: DEFAULT_SPECS

    fun allSubjectsForSchool(schoolName: String): List<String> =
        (specsForSchool(schoolName) + GENERAL_SUBJECTS).distinct()

    fun subjectsForStudent(
        grade: String,
        schoolName: String,
        specialization: String
    ): List<String> {
        val schoolSpecs = specsForSchool(schoolName)
        val chosenSpec = specialization.trim().takeIf {
            it.isNotEmpty() && !it.equals("All specializations", ignoreCase = true)
        }
        return when (grade) {
            "1st Year" -> (schoolSpecs + listOf(
                "Math",
                "Physics",
                "Arabic",
                "National Education",
                "Religion",
                "English"
            )).distinct()

            "2nd Year" -> (listOfNotNull(chosenSpec) + listOf(
                "Arabic",
                "Studies",
                "Religion",
                "English",
                "Math",
                "Physics"
            )).distinct()

            else -> (listOfNotNull(chosenSpec) + listOf(
                "Arabic",
                "Religion",
                "Studies",
                "Economics",
                "English",
                "Math",
                "Physics"
            )).distinct()
        }
    }

    fun subjectColor(subject: String): Color = when (subject) {
        "Network", "Networks", "Telecommunication", "Communications" -> Color(0xFF4F46E5)
        "Programming", "Software Development", "Web Design", "AI", "Data Science", "Cyber Security" -> Color(0xFF7C3AED)
        "Mechatronics", "Robotics", "Embedded Systems", "Internet of Things", "PCB Design" -> Color(0xFF0D9488)
        "Math", "Business Analytics", "Accounting Systems" -> Color(0xFF0284C7)
        "Physics", "Electrical Engineering", "Renewable Energy", "Industrial Electronics" -> Color(0xFFD97706)
        "English", "Arabic" -> Color(0xFF059669)
        else -> Color(0xFF4338CA)
    }

    val GENERAL_SEED_LESSONS: List<SeedLessonTemplate> = listOf(
        SeedLessonTemplate(
            school = "",
            subject = "Math",
            title = "Algebra Review & Linear Systems",
            description = "Linear equations, matrices, and graphing techniques applied to engineering and computing problems.",
            grades = GRADES,
            durationMins = 20,
            videoName = "algebra_systems_lecture.mp4",
            pdfName = "algebra_worksheet.pdf"
        ),
        SeedLessonTemplate(
            school = "",
            subject = "Physics",
            title = "Motion, Forces & Energy",
            description = "Newton's laws of motion, kinematics graphs, and conservation of mechanical energy with lab examples.",
            grades = GRADES,
            durationMins = 22,
            videoName = "motion_forces_lab.mp4",
            pdfName = "physics_formulas_summary.pdf"
        ),
        SeedLessonTemplate(
            school = "",
            subject = "English",
            title = "Technical Grammar & Report Writing",
            description = "Parts of speech, active vs passive voice, and writing clear technical documentation.",
            grades = GRADES,
            durationMins = 15,
            videoName = "technical_english_session.mp4",
            pdfName = "grammar_handbook.pdf"
        )
    )

    val WE_SCHOOL_SEED_LESSONS: List<SeedLessonTemplate> = listOf(
        SeedLessonTemplate(
            school = "WE School",
            subject = "Network",
            title = "Networking Basics & OSI Model",
            description = "Introduction to LAN/WAN topologies, OSI 7-layer architecture, switches, routers, and packet flow.",
            grades = GRADES,
            durationMins = 25,
            videoName = "osi_model_walkthrough.mp4",
            pdfName = "networking_basics_notes.pdf"
        ),
        SeedLessonTemplate(
            school = "WE School",
            subject = "Network",
            title = "IPv4 Addressing & Subnetting",
            description = "Subnet masks, CIDR notation, network vs host bits, and practical classroom subnetting exercises.",
            grades = listOf("2nd Year", "3rd Year"),
            durationMins = 28,
            videoName = "subnetting_tutorial.mp4",
            pdfName = "ip_subnetting_cheatsheet.pdf"
        ),
        SeedLessonTemplate(
            school = "WE School",
            subject = "Programming",
            title = "Intro to Programming Logic",
            description = "Variables, conditionals, loops, and functions with step-by-step trace tables and coding drills.",
            grades = GRADES,
            durationMins = 24,
            videoName = "programming_fundamentals.mp4",
            pdfName = "intro_programming_slides.pdf"
        )
    )

    fun schoolStarterLessons(schoolName: String): List<SeedLessonTemplate> {
        if (schoolName == "WE School") return WE_SCHOOL_SEED_LESSONS
        val primarySpec = specsForSchool(schoolName).firstOrNull() ?: return emptyList()
        return listOf(
            SeedLessonTemplate(
                school = schoolName,
                subject = primarySpec,
                title = "Foundations of $primarySpec",
                description = "Core concepts, safety standards, and hands-on lab workflows in $primarySpec for $schoolName students.",
                grades = GRADES,
                durationMins = 20,
                videoName = "${primarySpec.lowercase().replace(" ", "_")}_intro.mp4",
                pdfName = "${primarySpec.lowercase().replace(" ", "_")}_guide.pdf"
            )
        )
    }

    val GENERAL_SEED_QUIZZES: List<SeedQuizTemplate> = listOf(
        SeedQuizTemplate(
            school = "",
            subject = "Math",
            title = "Algebra Essentials Quiz",
            durationMins = 8,
            grades = GRADES,
            questions = listOf(
                QuizQuestion(
                    prompt = "Solve for x: 2x + 4 = 10",
                    options = listOf("2", "3", "4", "5"),
                    correctIndex = 1
                ),
                QuizQuestion(
                    prompt = "What is the slope of the line y = 3x - 2?",
                    options = listOf("-2", "2", "3", "5"),
                    correctIndex = 2
                ),
                QuizQuestion(
                    prompt = "If f(x) = x^2 + 1, what is f(4)?",
                    options = listOf("9", "15", "16", "17"),
                    correctIndex = 3
                )
            )
        ),
        SeedQuizTemplate(
            school = "",
            subject = "English",
            title = "Technical Grammar Quiz",
            durationMins = 6,
            grades = GRADES,
            questions = listOf(
                QuizQuestion(
                    prompt = "Which sentence uses the correct past-tense verb?",
                    options = listOf(
                        "She goes to school yesterday",
                        "She went to school yesterday",
                        "She going to school yesterday",
                        "She go to school yesterday"
                    ),
                    correctIndex = 1
                ),
                QuizQuestion(
                    prompt = "Select the plural form of 'child':",
                    options = listOf("childs", "children", "childes", "childrens"),
                    correctIndex = 1
                ),
                QuizQuestion(
                    prompt = "Which word is an adjective in 'The modular router operates smoothly'?",
                    options = listOf("router", "operates", "modular", "smoothly"),
                    correctIndex = 2
                )
            )
        )
    )

    val WE_SCHOOL_SEED_QUIZZES: List<SeedQuizTemplate> = listOf(
        SeedQuizTemplate(
            school = "WE School",
            subject = "Network",
            title = "Networking Basics Quiz",
            durationMins = 10,
            grades = GRADES,
            questions = listOf(
                QuizQuestion(
                    prompt = "Which device forwards packets between different IP networks?",
                    options = listOf("Hub", "Repeater", "Router", "Patch Panel"),
                    correctIndex = 2
                ),
                QuizQuestion(
                    prompt = "How many bits are in a standard IPv4 address?",
                    options = listOf("16 bits", "32 bits", "64 bits", "128 bits"),
                    correctIndex = 1
                ),
                QuizQuestion(
                    prompt = "At which OSI layer does TCP operate?",
                    options = listOf("Physical Layer", "Data Link Layer", "Network Layer", "Transport Layer"),
                    correctIndex = 3
                )
            )
        )
    )
}
