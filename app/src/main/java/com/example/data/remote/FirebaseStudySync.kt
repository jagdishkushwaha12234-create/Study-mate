package com.example.data.remote

import android.util.Log
import com.example.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object FirebaseStudySync {
    private const val TAG = "FirebaseStudySync"

    val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseAuth not initialized or missing google-services", e)
            null
        }

    val firestore: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseFirestore not initialized", e)
            null
        }

    fun getCurrentUserId(): String {
        return auth?.currentUser?.uid ?: "student_local_active"
    }

    fun getCurrentUserEmail(): String {
        return auth?.currentUser?.email ?: "student@studymate.ai"
    }

    fun isUserSignedIn(): Boolean {
        return auth?.currentUser != null
    }

    suspend fun signInWithEmail(email: String, password: String): Result<String> {
        val firebaseAuth = auth ?: return Result.success("student_local_active")
        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            val uid = authResult.user?.uid ?: "student_local_active"
            Result.success(uid)
        } catch (e: Exception) {
            Log.e(TAG, "signInWithEmail failed", e)
            val friendlyMsg = when {
                e.message?.contains("no user record", ignoreCase = true) == true -> "No account found with this email. Please sign up."
                e.message?.contains("password is invalid", ignoreCase = true) == true ||
                e.message?.contains("wrong-password", ignoreCase = true) == true -> "Incorrect password. Please try again."
                e.message?.contains("badly formatted", ignoreCase = true) == true -> "Please enter a valid email address."
                e.message?.contains("network error", ignoreCase = true) == true -> "Network error. Please check your connection."
                else -> e.localizedMessage ?: "Failed to sign in. Please try again."
            }
            Result.failure(Exception(friendlyMsg))
        }
    }

    suspend fun signUpWithEmail(name: String, email: String, password: String): Result<String> {
        val firebaseAuth = auth ?: return Result.success("student_local_active")
        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = authResult.user
            val uid = user?.uid ?: "student_local_active"
            // Set display name
            try {
                val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                    .setDisplayName(name.trim())
                    .build()
                user?.updateProfile(profileUpdates)?.await()
            } catch (ignored: Exception) {}
            Result.success(uid)
        } catch (e: Exception) {
            Log.e(TAG, "signUpWithEmail failed", e)
            val friendlyMsg = when {
                e.message?.contains("already in use", ignoreCase = true) == true -> "An account with this email already exists. Please sign in."
                e.message?.contains("weak-password", ignoreCase = true) == true ||
                e.message?.contains("at least 6 characters", ignoreCase = true) == true -> "Password is too weak. Please use at least 6 characters."
                e.message?.contains("badly formatted", ignoreCase = true) == true -> "Please enter a valid email address."
                else -> e.localizedMessage ?: "Failed to create account. Please try again."
            }
            Result.failure(Exception(friendlyMsg))
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val firebaseAuth = auth ?: return Result.success(Unit)
        return try {
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "sendPasswordReset failed", e)
            val friendlyMsg = when {
                e.message?.contains("no user record", ignoreCase = true) == true -> "No account found with this email address."
                e.message?.contains("badly formatted", ignoreCase = true) == true -> "Please enter a valid email address."
                else -> e.localizedMessage ?: "Failed to send reset email. Please try again."
            }
            Result.failure(Exception(friendlyMsg))
        }
    }

    fun signOut() {
        try {
            auth?.signOut()
        } catch (e: Exception) {
            Log.w(TAG, "Error during signOut", e)
        }
    }

    suspend fun saveUserProfile(profile: UserProfile): Boolean {
        val db = firestore ?: return false
        val uid = profile.uid
        return try {
            val userMap = hashMapOf(
                "uid" to uid,
                "name" to profile.name,
                "email" to profile.email,
                "grade" to profile.grade,
                "curriculum" to profile.curriculum,
                "preferredLanguage" to profile.preferredLanguage,
                "subjects" to profile.subjects,
                "learningGoal" to profile.learningGoal,
                "dailyGoalMinutes" to profile.dailyGoalMinutes,
                "xp" to profile.xp,
                "streak" to profile.streak,
                "isPremium" to profile.isPremium,
                "avatarId" to profile.avatarId,
                "aiExplanationLevel" to profile.aiExplanationLevel,
                "updatedAt" to System.currentTimeMillis()
            )
            db.collection("users").document(uid).set(userMap).await()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Error saving profile to Firestore", e)
            false
        }
    }

    suspend fun loadUserProfile(uid: String): UserProfile? {
        val db = firestore ?: return null
        return try {
            val doc = db.collection("users").document(uid).get().await()
            if (doc.exists()) {
                UserProfile(
                    uid = uid,
                    name = doc.getString("name") ?: "Student",
                    email = doc.getString("email") ?: "",
                    grade = doc.getString("grade") ?: "Class 10",
                    curriculum = doc.getString("curriculum") ?: "CBSE",
                    preferredLanguage = doc.getString("preferredLanguage") ?: "English",
                    subjects = (doc.get("subjects") as? List<*>)?.mapNotNull { it?.toString() } ?: listOf("Mathematics", "Science"),
                    learningGoal = doc.getString("learningGoal") ?: "Exam preparation",
                    dailyGoalMinutes = doc.getLong("dailyGoalMinutes")?.toInt() ?: 30,
                    xp = doc.getLong("xp")?.toInt() ?: 100,
                    streak = doc.getLong("streak")?.toInt() ?: 1,
                    isPremium = doc.getBoolean("isPremium") ?: false,
                    avatarId = doc.getString("avatarId") ?: "avatar_fox",
                    aiExplanationLevel = doc.getString("aiExplanationLevel") ?: "Normal"
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error loading profile from Firestore", e)
            null
        }
    }

    suspend fun saveUserNote(uid: String, noteId: String, data: Map<String, Any>): Boolean {
        val db = firestore ?: return false
        return try {
            db.collection("users").document(uid)
                .collection("notes").document(noteId)
                .set(data)
                .await()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Error saving note to Firestore", e)
            false
        }
    }

    suspend fun saveUserQuestion(uid: String, questionId: String, data: Map<String, Any>): Boolean {
        val db = firestore ?: return false
        return try {
            db.collection("users").document(uid)
                .collection("questions").document(questionId)
                .set(data)
                .await()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Error saving question to Firestore", e)
            false
        }
    }

    suspend fun saveUserFlashcard(uid: String, cardId: String, data: Map<String, Any>): Boolean {
        val db = firestore ?: return false
        return try {
            db.collection("users").document(uid)
                .collection("flashcards").document(cardId)
                .set(data)
                .await()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Error saving flashcard to Firestore", e)
            false
        }
    }
}
