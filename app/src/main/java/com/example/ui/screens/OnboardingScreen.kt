package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.ui.theme.*

@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    onCompleteOnboarding: (UserProfile) -> Unit
) {
    var step by remember { mutableStateOf(1) } // 1: Info, 2: Subjects, 3: Goals

    var name by remember { mutableStateOf(initialProfile.name) }
    var selectedGrade by remember { mutableStateOf(initialProfile.grade) }
    var selectedCurriculum by remember { mutableStateOf(initialProfile.curriculum) }
    var selectedLanguage by remember { mutableStateOf(initialProfile.preferredLanguage) }
    var selectedDailyGoal by remember { mutableStateOf(initialProfile.dailyGoalMinutes) }
    var selectedSubjects by remember { mutableStateOf(initialProfile.subjects.toSet()) }
    var selectedGoal by remember { mutableStateOf(initialProfile.learningGoal) }

    val grades = listOf("Class 6", "Class 7", "Class 8", "Class 9", "Class 10", "Class 11", "Class 12")
    val curriculums = listOf("CBSE", "ICSE", "State Board", "IB", "Cambridge")
    val languages = listOf("English", "Hindi", "Hinglish")
    val dailyGoals = listOf(15, 30, 45, 60)

    val subjectOptions = listOf(
        "Mathematics", "Science", "English", "Hindi",
        "Social Science", "Computer", "Sanskrit"
    )

    val goalOptions = listOf(
        Pair("Understand concepts", "Clear fundamentals and build deep intuition"),
        Pair("Homework help", "Step-by-step guidance on daily assignments"),
        Pair("Exam preparation", "Score high marks in board/term exams"),
        Pair("Revision", "Quick active recall & spaced flashcards"),
        Pair("Improve weak subjects", "Target specific gaps and past mistakes"),
        Pair("Daily practice", "Keep study streak alive with quick questions")
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            // Header Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 1) {
                    IconButton(
                        onClick = { step-- },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                LinearProgressIndicator(
                    progress = { step / 3f },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(CircleShape),
                    color = IndigoPrimary,
                    trackColor = IndigoContainer
                )

                Text(
                    text = "Step $step/3",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                when (step) {
                    1 -> {
                        Text(
                            text = "Tell us about yourself",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "StudyMate AI customizes explanations to your school level",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Your Name / Nickname") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Text("Select Grade / Class", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            grades.take(4).forEach { grade ->
                                FilterChip(
                                    selected = selectedGrade == grade,
                                    onClick = { selectedGrade = grade },
                                    label = { Text(grade, fontSize = 12.sp) },
                                    modifier = Modifier.testTag("chip_$grade")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            grades.drop(4).forEach { grade ->
                                FilterChip(
                                    selected = selectedGrade == grade,
                                    onClick = { selectedGrade = grade },
                                    label = { Text(grade, fontSize = 12.sp) },
                                    modifier = Modifier.testTag("chip_$grade")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text("School Curriculum", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            curriculums.forEach { cur ->
                                FilterChip(
                                    selected = selectedCurriculum == cur,
                                    onClick = { selectedCurriculum = cur },
                                    label = { Text(cur, fontSize = 12.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text("Preferred Explanation Language", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            languages.forEach { lang ->
                                FilterChip(
                                    selected = selectedLanguage == lang,
                                    onClick = { selectedLanguage = lang },
                                    label = { Text(lang) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text("Daily Study Target", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            dailyGoals.forEach { mins ->
                                FilterChip(
                                    selected = selectedDailyGoal == mins,
                                    onClick = { selectedDailyGoal = mins },
                                    label = { Text("$mins mins/day") }
                                )
                            }
                        }
                    }

                    2 -> {
                        Text(
                            text = "Select your subjects",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Choose which subjects you want StudyMate AI to tutor you in",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        subjectOptions.forEach { subject ->
                            val isSelected = selectedSubjects.contains(subject)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedSubjects = if (isSelected) {
                                            selectedSubjects - subject
                                        } else {
                                            selectedSubjects + subject
                                        }
                                    }
                                    .testTag("subject_card_$subject"),
                                color = if (isSelected) IndigoContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (isSelected) IndigoPrimary else BorderLight
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val icon = when (subject) {
                                            "Mathematics" -> "📐"
                                            "Science" -> "🔬"
                                            "English" -> "📖"
                                            "Hindi" -> "✍️"
                                            "Social Science" -> "🌍"
                                            "Computer" -> "💻"
                                            else -> "📚"
                                        }
                                        Text(icon, fontSize = 24.sp)
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Text(
                                            text = subject,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            color = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedSubjects = if (checked) {
                                                selectedSubjects + subject
                                            } else {
                                                selectedSubjects - subject
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = IndigoPrimary)
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        Text(
                            text = "Choose your learning goal",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "This sets the AI tutor's focus and practice missions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        goalOptions.forEach { (goal, desc) ->
                            val isSelected = selectedGoal == goal
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { selectedGoal = goal }
                                    .testTag("goal_card_$goal"),
                                color = if (isSelected) IndigoContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (isSelected) IndigoPrimary else BorderLight
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedGoal = goal },
                                        colors = RadioButtonDefaults.colors(selectedColor = IndigoPrimary)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = goal,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = desc,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Continue / Finish Button
            Button(
                onClick = {
                    if (step < 3) {
                        step++
                    } else {
                        val finalSubjects = if (selectedSubjects.isEmpty()) listOf("Mathematics", "Science") else selectedSubjects.toList()
                        val updated = initialProfile.copy(
                            name = if (name.isBlank()) "Student" else name,
                            grade = selectedGrade,
                            curriculum = selectedCurriculum,
                            preferredLanguage = selectedLanguage,
                            dailyGoalMinutes = selectedDailyGoal,
                            subjects = finalSubjects,
                            learningGoal = selectedGoal
                        )
                        onCompleteOnboarding(updated)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_continue_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
            ) {
                Text(
                    text = if (step == 3) "Launch My Study Dashboard 🚀" else "Continue",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
