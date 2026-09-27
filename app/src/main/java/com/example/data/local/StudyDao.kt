package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.BoardDrawing
import com.example.data.model.Flashcard
import com.example.data.model.GeneratedQuestion
import com.example.data.model.StudyNote
import com.example.data.model.StudyReminder
import com.example.data.model.TutorMessage
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {

    // --- Notes (Strictly isolated by userId) ---
    @Query("SELECT * FROM study_notes WHERE userId = :userId ORDER BY createdAt DESC")
    fun getNotesForUser(userId: String): Flow<List<StudyNote>>

    @Query("SELECT * FROM study_notes WHERE userId = :userId AND (title LIKE '%' || :query || '%' OR keyConcepts LIKE '%' || :query || '%' OR simpleExplanation LIKE '%' || :query || '%')")
    fun searchNotes(userId: String, query: String): Flow<List<StudyNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: StudyNote)

    @Query("DELETE FROM study_notes WHERE id = :noteId AND userId = :userId")
    suspend fun deleteNote(noteId: String, userId: String)

    // --- Flashcards ---
    @Query("SELECT * FROM flashcards WHERE userId = :userId ORDER BY isKnown ASC, mastery ASC")
    fun getFlashcardsForUser(userId: String): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE userId = :userId AND subject = :subject ORDER BY mastery ASC")
    fun getFlashcardsBySubject(userId: String, subject: String): Flow<List<Flashcard>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(flashcards: List<Flashcard>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(flashcard: Flashcard)

    @Update
    suspend fun updateFlashcard(flashcard: Flashcard)

    @Query("DELETE FROM flashcards WHERE id = :cardId AND userId = :userId")
    suspend fun deleteFlashcard(cardId: String, userId: String)

    // --- Questions & Never-Repeat Duplication Prevention ---
    @Query("SELECT * FROM generated_questions WHERE userId = :userId ORDER BY createdAt DESC")
    fun getQuestionsForUser(userId: String): Flow<List<GeneratedQuestion>>

    @Query("SELECT questionHash FROM generated_questions WHERE userId = :userId")
    suspend fun getExistingQuestionHashes(userId: String): List<String>

    @Query("SELECT normalizedText FROM generated_questions WHERE userId = :userId")
    suspend fun getExistingNormalizedQuestions(userId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: GeneratedQuestion)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<GeneratedQuestion>)

    @Update
    suspend fun updateQuestion(question: GeneratedQuestion)

    @Query("SELECT * FROM generated_questions WHERE userId = :userId AND wasAnswered = 1 AND isCorrect = 0")
    fun getIncorrectQuestions(userId: String): Flow<List<GeneratedQuestion>>

    // --- Tutor Messages ---
    @Query("SELECT * FROM tutor_messages WHERE userId = :userId ORDER BY timestamp ASC")
    fun getTutorMessages(userId: String): Flow<List<TutorMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTutorMessage(message: TutorMessage)

    @Query("DELETE FROM tutor_messages WHERE userId = :userId")
    suspend fun clearTutorMessages(userId: String)

    // --- Board Drawings ---
    @Query("SELECT * FROM board_drawings WHERE userId = :userId ORDER BY createdAt DESC")
    fun getBoardDrawings(userId: String): Flow<List<BoardDrawing>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoardDrawing(drawing: BoardDrawing)

    @Query("DELETE FROM board_drawings WHERE id = :id AND userId = :userId")
    suspend fun deleteBoardDrawing(id: String, userId: String)

    // --- Reminders ---
    @Query("SELECT * FROM study_reminders WHERE userId = :userId")
    fun getReminders(userId: String): Flow<List<StudyReminder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: StudyReminder)

    @Update
    suspend fun updateReminder(reminder: StudyReminder)

    @Query("DELETE FROM study_reminders WHERE id = :id AND userId = :userId")
    suspend fun deleteReminder(id: String, userId: String)

    // --- Data isolation / privacy wipe ---
    @Query("DELETE FROM study_notes WHERE userId = :userId")
    suspend fun deleteAllNotesForUser(userId: String)

    @Query("DELETE FROM flashcards WHERE userId = :userId")
    suspend fun deleteAllFlashcardsForUser(userId: String)

    @Query("DELETE FROM generated_questions WHERE userId = :userId")
    suspend fun deleteAllQuestionsForUser(userId: String)
}
