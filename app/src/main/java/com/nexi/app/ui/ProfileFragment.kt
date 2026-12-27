package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import com.google.firebase.firestore.ListenerRegistration
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Prefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Use Case 5 — account details, activity totals, settings and logout. */
class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var listeners: List<ListenerRegistration> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        FirebaseRepo.loadProfile { user ->
            if (user != null) {
                setText(R.id.tvName, user.name)
                setText(R.id.tvEmail, user.email)
                val joined = SimpleDateFormat("d MMMM yyyy", Locale.getDefault())
                    .format(Date(user.createdAt))
                setText(R.id.tvJoined, "Member since $joined")
            }
        }

        setUpSettings(view)

        view.findViewById<View>(R.id.btnFeedback).setOnClickListener {
            startActivity(Intent(requireContext(), FeedbackActivity::class.java))
        }
        view.findViewById<View>(R.id.btnLogout).setOnClickListener { confirmLogout() }
    }

    /** Shows the saved settings first, then saves every change the user makes. */
    private fun setUpSettings(view: View) {
        val prefs = Prefs(requireContext())

        val rgLength = view.findViewById<RadioGroup>(R.id.rgDefaultLength)
        rgLength.check(
            when (prefs.focusMinutes) {
                5 -> R.id.rbDef5
                15 -> R.id.rbDef15
                else -> R.id.rbDef25
            }
        )
        rgLength.setOnCheckedChangeListener { _, checkedId ->
            prefs.focusMinutes = when (checkedId) {
                R.id.rbDef5 -> 5
                R.id.rbDef15 -> 15
                else -> 25
            }
        }

        val swBanner = view.findViewById<SwitchCompat>(R.id.swBanner)
        swBanner.isChecked = prefs.showBanner
        swBanner.setOnCheckedChangeListener { _, checked -> prefs.showBanner = checked }
    }

    override fun onStart() {
        super.onStart()
        listeners = FirebaseRepo.listenStats { stats ->
            setText(R.id.tvStatTasksDone, "Tasks completed: ${stats.tasksDone}")
            setText(R.id.tvStatTasksPending, "Tasks pending: ${stats.tasksPending}")
            setText(R.id.tvStatNotes, "Notes saved: ${stats.notes}")
            setText(R.id.tvStatSessions, "Focus sessions completed: ${stats.sessionsCompleted}")
            setText(R.id.tvStatMinutes, "Total minutes focused: ${stats.focusMinutes}")
        }
    }

    override fun onStop() {
        listeners.forEach { it.remove() }
        super.onStop()
    }

    private fun setText(id: Int, text: String) {
        view?.findViewById<TextView>(id)?.text = text
    }

    private fun confirmLogout() {
        AlertDialog.Builder(requireContext())
            .setTitle("Log out")
            .setMessage("Log out of NEXI? Your data stays saved in your account.")
            .setPositiveButton("Log out") { _, _ ->
                FirebaseRepo.signOut()
                context?.toast("Logged out")
                val intent = Intent(requireContext(), LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
