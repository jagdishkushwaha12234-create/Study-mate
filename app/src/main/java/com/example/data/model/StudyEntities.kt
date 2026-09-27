package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_notes")
data class StudyNote(
    @PrimaryKey val id: String,
    val userId: String,
    val subject: String,
    val topic: String,
    val title: String,
    val keyConcepts: String,
    val simpleExplanation: String,
    val importantDefinitions: String,
    val examples: String,
    val summary: String,
    val practiceQuestions: String,
    val source: String, // "AI Tutor", "Image Scan", "PDF Scan", "Manual"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey val id: String,
    val userId: String,
    val subject: String,
    val topic: String,
    val front: String, // Question / Term
    val back: String,  // Simple definition / answer
    val difficulty: String = "Medium", // Easy, Medium, Hard
    val mastery: Int = 0, // 0 - 100
    val isKnown: Boolean = false,
    val reviewCount: Int = 0,
    val lastReviewed: Long = 0L
)

@Entity(tableName = "generated_questions")
data class GeneratedQuestion(
    @PrimaryKey val id: String,
    val userId: String,
    val subject: String,
    val topic: String,
    val difficulty: String, // Easy, Medium, Hard
    val type: String, // MCQ, FillBlank, TrueFalse, ShortAnswer, StepProblem
    val questionText: String,
    val optionsJson: String, // JSON array of options e.g. ["A","B","C","D"]
    val correctAnswer: String,
    val explanation: String,
    val questionHash: String, // For duplicate prevention
    val normalizedText: String,
    val wasAnswered: Boolean = false,
    val isCorrect: Boolean = false,
    val studentAnswer: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tutor_messages")
data class TutorMessage(
    @PrimaryKey val id: String,
    val userId: String,
    val role: String, // "user", "model", "system"
    val content: String,
    val subject: String = "General",
    val topic: String = "General",
    val thinkingSummary: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "board_drawings")
data class BoardDrawing(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String, // "Blackboard" or "Whiteboard"
    val title: String,
    val strokesJson: String, // Serialized paths
    val notesSummary: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_reminders")
data class StudyReminder(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val type: String, // "Homework", "Revision", "Daily Practice", "Exam"
    val hour: Int,
    val minute: Int,
    val daysJson: String = "[\"Mon\",\"Tue\",\"Wed\",\"Thu\",\"Fri\",\"Sat\",\"Sun\"]",
    val isEnabled: Boolean = true
)

data class StudySessionHistory(
    val id: String,
    val userId: String,
    val subject: String,
    val topic: String,
    val durationMinutes: Int,
    val xpEarned: Int,
    val questionsSolved: Int,
    val dateString: String
)

data class RewardItem(
    val id: String,
    val title: String,
    val description: String,
    val costXp: Int,
    val category: String, // "Theme", "RevisionPack", "Avatar", "Practice"
    val iconEmoji: String,
    val isPurchased: Boolean = false
)

data class BadgeItem(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val isUnlocked: Boolean,
    val unlockedAt: String = ""
)

data class DailyMission(
    val id: String,
    val title: String,
    val xpReward: Int,
    val currentProgress: Int,
    val targetProgress: Int,
    val isCompleted: Boolean
)
