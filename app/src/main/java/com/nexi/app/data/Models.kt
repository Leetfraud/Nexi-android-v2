package com.nexi.app.data

/**
 * Model classes. Each one mirrors one Firestore collection, and `id` is the
 * Firestore document id.
 *
 * The brackets after the class name are the constructor. For every `var`,
 * Kotlin creates the getter and setter automatically (getTitle()/setTitle() in Java).
 */

data class User(
    var id: String = "",
    var name: String = "",
    var email: String = "",
    var createdAt: Long = 0L
)

data class Task(
    var id: String = "",
    var userId: String = "",
    var title: String = "",
    var description: String = "",
    var dueDate: String = "",
    var priority: String = "Medium",
    var isDone: Boolean = false,
    var createdAt: Long = 0L
)

data class Note(
    var id: String = "",
    var userId: String = "",
    var title: String = "",
    var content: String = "",
    var createdAt: Long = 0L,
    var updatedAt: Long = 0L
)

data class FocusSession(
    var id: String = "",
    var userId: String = "",
    var durationMinutes: Int = 0,
    var startTime: Long = 0L,
    var endTime: Long = 0L,
    var completed: Boolean = false
)

/** Totals shown on the dashboard and the profile screen. */
data class ActivityStats(
    var tasksPending: Int = 0,
    var tasksDone: Int = 0,
    var notes: Int = 0,
    var sessionsCompleted: Int = 0,
    var focusMinutes: Int = 0
)

/** One message in the Realtime Database, under feedback/{uid}. */
data class Feedback(
    var id: String = "",
    var message: String = "",
    var createdAt: Long = 0L
)
