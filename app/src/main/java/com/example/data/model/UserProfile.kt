package com.example.data.model

data class UserProfile(
    val uid: String = "guest_student_01",
    val name: String = "Alex Student",
    val email: String = "alex@studymate.ai",
    val grade: String = "Class 10",
    val curriculum: String = "CBSE",
    val preferredLanguage: String = "English", // English, Hindi, Hinglish
    val subjects: List<String> = listOf("Mathematics", "Science", "English", "Social Science"),
    val learningGoal: String = "Exam preparation",
    val dailyGoalMinutes: Int = 30,
    val xp: Int = 240,
    val streak: Int = 5,
    val lastActiveDate: String = "",
    val unlockedBadges: List<String> = listOf("first_lesson", "streak_3"),
    val isPremium: Boolean = false,
    val avatarId: String = "avatar_fox",
    val aiExplanationLevel: String = "Normal" // Simple, Normal, Detailed
)
