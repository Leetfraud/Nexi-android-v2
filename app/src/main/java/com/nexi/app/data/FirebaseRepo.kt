package com.nexi.app.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/**
 * Firebase Authentication and Cloud Firestore calls live here.
 *
 * (Realtime Database calls are in FeedbackRepo.)
 *
 * Authentication  -> Firebase Authentication (email + password)
 * Data            -> Cloud Firestore
 *
 * Firestore layout:
 *   users/{uid}                     name, email, createdAt
 *   tasks/{autoId}                  userId, title, description, dueDate, priority, isDone, createdAt
 *   notes/{autoId}                  userId, title, content, createdAt, updatedAt
 *   focus_sessions/{autoId}         userId, durationMinutes, startTime, endTime, completed
 *
 * Every document except the user profile carries a userId, and every read filters
 * on it, so one account can never see another account's records. The security
 * rules in firestore.rules enforce the same thing on the server.
 *
 * The app passes the typed password to Firebase Authentication over an encrypted
 * connection. It never saves the password on the phone or in Firestore.
 */
object FirebaseRepo {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    private const val TAG = "FirebaseRepo"
    private const val USERS = "users"
    private const val TASKS = "tasks"
    private const val NOTES = "notes"
    private const val SESSIONS = "focus_sessions"

    // ----------------------------------------------------------------
    // Authentication
    // ----------------------------------------------------------------

    fun isSignedIn(): Boolean = auth.currentUser != null

    fun currentUserId(): String? = auth.currentUser?.uid

    fun signOut() = auth.signOut()

    /** Use Case 1 — create an account, then save the profile document. */
    fun register(
        name: String,
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onError("Could not create the account")
                    return@addOnSuccessListener
                }
                val profile = hashMapOf(
                    "name" to name,
                    "email" to email,
                    "createdAt" to System.currentTimeMillis()
                )
                db.collection(USERS).document(uid).set(profile)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onError(friendly(it)) }
            }
            .addOnFailureListener { onError(friendly(it)) }
    }

    /** Use Case 1 — log in to an existing account. */
    fun login(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(friendly(it)) }
    }

    fun loadProfile(onResult: (User?) -> Unit) {
        val uid = currentUserId() ?: return onResult(null)
        db.collection(USERS).document(uid).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) return@addOnSuccessListener onResult(null)
                onResult(
                    User(
                        id = uid,
                        name = doc.getString("name") ?: "",
                        email = doc.getString("email") ?: auth.currentUser?.email.orEmpty(),
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                )
            }
            .addOnFailureListener { onResult(null) }
    }

    // ----------------------------------------------------------------
    // Tasks — Use Case 2
    // ----------------------------------------------------------------

    fun addTask(
        title: String,
        description: String,
        dueDate: String,
        priority: String,
        onDone: (String?) -> Unit
    ) {
        val uid = currentUserId() ?: return onDone("You are not signed in")
        val task = hashMapOf(
            "userId" to uid,
            "title" to title,
            "description" to description,
            "dueDate" to dueDate,
            "priority" to priority,
            "isDone" to false,
            "createdAt" to System.currentTimeMillis()
        )
        db.collection(TASKS).add(task)
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun updateTask(task: Task, onDone: (String?) -> Unit) {
        db.collection(TASKS).document(task.id).update(
            mapOf(
                "title" to task.title,
                "description" to task.description,
                "dueDate" to task.dueDate,
                "priority" to task.priority,
                "isDone" to task.isDone
            )
        )
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun setTaskDone(taskId: String, done: Boolean, onDone: (String?) -> Unit) {
        db.collection(TASKS).document(taskId).update("isDone", done)
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun deleteTask(taskId: String, onDone: (String?) -> Unit) {
        db.collection(TASKS).document(taskId).delete()
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    /** Reads one task again, so the detail screen is fresh after an edit. */
    fun getTask(taskId: String, onResult: (Task?) -> Unit) {
        db.collection(TASKS).document(taskId).get()
            .addOnSuccessListener { doc -> onResult(if (doc.exists()) toTask(doc) else null) }
            .addOnFailureListener { onResult(null) }
    }

    /**
     * Live updates: Firestore calls onResult now and again after every change.
     * The query filters by userId. Sorting happens on the phone, because filtering
     * and ordering together in Firestore would need a composite index.
     */
    fun listenTasks(onResult: (List<Task>, String?) -> Unit): ListenerRegistration? {
        val uid = currentUserId() ?: return null
        return db.collection(TASKS).whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    onResult(emptyList(), friendly(error))
                    return@addSnapshotListener
                }
                val tasks = ArrayList<Task>()
                for (doc in snapshot.documents) toTask(doc)?.let { tasks.add(it) }
                val priorityOrder = hashMapOf("High" to 0, "Medium" to 1, "Low" to 2)
                tasks.sortWith(
                    compareBy<Task> { it.isDone }
                        .thenBy { priorityOrder[it.priority] ?: 1 }
                        .thenByDescending { it.createdAt }
                )
                onResult(tasks, null)
            }
    }

    /** A badly formed document is skipped and logged instead of crashing the app. */
    private fun toTask(doc: DocumentSnapshot): Task? = try {
        Task(
            id = doc.id,
            userId = doc.getString("userId") ?: "",
            title = doc.getString("title") ?: "",
            description = doc.getString("description") ?: "",
            dueDate = doc.getString("dueDate") ?: "",
            priority = doc.getString("priority") ?: "Medium",
            isDone = doc.getBoolean("isDone") ?: false,
            createdAt = doc.getLong("createdAt") ?: 0L
        )
    } catch (e: Exception) {
        Log.e(TAG, "Could not read task ${doc.id}", e)
        null
    }

    // ----------------------------------------------------------------
    // Notes — Use Case 3
    // ----------------------------------------------------------------

    fun addNote(title: String, content: String, onDone: (String?) -> Unit) {
        val uid = currentUserId() ?: return onDone("You are not signed in")
        val now = System.currentTimeMillis()
        val note = hashMapOf(
            "userId" to uid,
            "title" to title,
            "content" to content,
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection(NOTES).add(note)
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun updateNote(noteId: String, title: String, content: String, onDone: (String?) -> Unit) {
        db.collection(NOTES).document(noteId).update(
            mapOf(
                "title" to title,
                "content" to content,
                "updatedAt" to System.currentTimeMillis()
            )
        )
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun deleteNote(noteId: String, onDone: (String?) -> Unit) {
        db.collection(NOTES).document(noteId).delete()
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun listenNotes(onResult: (List<Note>, String?) -> Unit): ListenerRegistration? {
        val uid = currentUserId() ?: return null
        return db.collection(NOTES).whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    onResult(emptyList(), friendly(error))
                    return@addSnapshotListener
                }
                val notes = ArrayList<Note>()
                for (doc in snapshot.documents) toNote(doc)?.let { notes.add(it) }
                notes.sortByDescending { it.updatedAt }
                onResult(notes, null)
            }
    }

    private fun toNote(doc: DocumentSnapshot): Note? = try {
        Note(
            id = doc.id,
            userId = doc.getString("userId") ?: "",
            title = doc.getString("title") ?: "",
            content = doc.getString("content") ?: "",
            createdAt = doc.getLong("createdAt") ?: 0L,
            updatedAt = doc.getLong("updatedAt") ?: 0L
        )
    } catch (e: Exception) {
        Log.e(TAG, "Could not read note ${doc.id}", e)
        null
    }

    // ----------------------------------------------------------------
    // Focus sessions — Use Case 4
    // ----------------------------------------------------------------

    fun addFocusSession(
        minutes: Int,
        start: Long,
        end: Long,
        completed: Boolean,
        onDone: (String?) -> Unit
    ) {
        val uid = currentUserId() ?: return onDone("You are not signed in")
        val session = hashMapOf(
            "userId" to uid,
            "durationMinutes" to minutes,
            "startTime" to start,
            "endTime" to end,
            "completed" to completed
        )
        db.collection(SESSIONS).add(session)
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun listenSessions(onResult: (List<FocusSession>, String?) -> Unit): ListenerRegistration? {
        val uid = currentUserId() ?: return null
        return db.collection(SESSIONS).whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    onResult(emptyList(), friendly(error))
                    return@addSnapshotListener
                }
                val sessions = ArrayList<FocusSession>()
                for (doc in snapshot.documents) toSession(doc)?.let { sessions.add(it) }
                onResult(sessions, null)
            }
    }

    private fun toSession(doc: DocumentSnapshot): FocusSession? = try {
        FocusSession(
            id = doc.id,
            userId = doc.getString("userId") ?: "",
            durationMinutes = (doc.getLong("durationMinutes") ?: 0L).toInt(),
            startTime = doc.getLong("startTime") ?: 0L,
            endTime = doc.getLong("endTime") ?: 0L,
            completed = doc.getBoolean("completed") ?: false
        )
    } catch (e: Exception) {
        Log.e(TAG, "Could not read focus session ${doc.id}", e)
        null
    }

    // ----------------------------------------------------------------
    // Totals for Home and Profile — Use Case 5
    // ----------------------------------------------------------------

    /** Watches all three collections and reports new totals after every change. */
    fun listenStats(onResult: (ActivityStats) -> Unit): List<ListenerRegistration> {
        val stats = ActivityStats()
        val tasks = listenTasks { list, error ->
            if (error == null) {
                stats.tasksDone = list.count { it.isDone }
                stats.tasksPending = list.size - stats.tasksDone
                onResult(stats)
            }
        }
        val notes = listenNotes { list, error ->
            if (error == null) {
                stats.notes = list.size
                onResult(stats)
            }
        }
        val sessions = listenSessions { list, error ->
            if (error == null) {
                val completed = list.filter { it.completed }
                stats.sessionsCompleted = completed.size
                stats.focusMinutes = completed.sumOf { it.durationMinutes }
                onResult(stats)
            }
        }
        return listOfNotNull(tasks, notes, sessions)
    }

    // ----------------------------------------------------------------

    /** Turns a Firebase exception into something readable on screen. */
    private fun friendly(e: Exception?): String {
        val message = e?.localizedMessage ?: "Something went wrong"
        return when {
            message.contains("password is invalid", true) ||
                message.contains("no user record", true) ||
                message.contains("credential is incorrect", true) ->
                "Email or password is incorrect"
            message.contains("email address is already in use", true) ->
                "That email is already registered"
            message.contains("badly formatted", true) ->
                "Please enter a valid email address"
            message.contains("network", true) ->
                "No internet connection"
            message.contains("PERMISSION_DENIED", true) ->
                "Firestore rules blocked this. Check firestore.rules."
            else -> message
        }
    }
}
