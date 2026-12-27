package com.nexi.app.ui

import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.firebase.firestore.ListenerRegistration
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Prefs
import java.util.Locale

/** Use Case 4 — start, pause, resume, stop and complete a focus session. */
class FocusFragment : Fragment(R.layout.fragment_focus) {

    private lateinit var tvTimer: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvTotals: TextView
    private lateinit var rgLength: RadioGroup
    private lateinit var btnStartPause: Button

    private var timer: CountDownTimer? = null
    private var selectedMinutes = 25
    private var millisLeft = 25 * MINUTE
    private var running = false
    private var sessionStart = 0L // 0 means no session has been started
    private var listener: ListenerRegistration? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvTimer = view.findViewById(R.id.tvTimer)
        tvStatus = view.findViewById(R.id.tvStatus)
        tvTotals = view.findViewById(R.id.tvSessionTotals)
        rgLength = view.findViewById(R.id.rgLength)
        btnStartPause = view.findViewById(R.id.btnStartPause)

        rgLength.setOnCheckedChangeListener { _, checkedId ->
            if (sessionStart == 0L) {
                selectedMinutes = when (checkedId) {
                    R.id.rb5 -> 5
                    R.id.rb15 -> 15
                    else -> 25
                }
                millisLeft = selectedMinutes * MINUTE
                updateClock()
            }
        }
        btnStartPause.setOnClickListener { if (running) pauseTimer() else startTimer() }
        view.findViewById<View>(R.id.btnStop).setOnClickListener { confirmStop() }
        applyDefaultLength()
    }

    override fun onStart() {
        super.onStart()
        listener = FirebaseRepo.listenSessions { sessions, error ->
            val completed = sessions.filter { it.completed }
            tvTotals.text = error ?: ("${completed.size} completed sessions · " +
                "${completed.sumOf { it.durationMinutes }} minutes focused in total")
        }
    }

    override fun onStop() {
        listener?.remove()
        super.onStop()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        if (!hidden) applyDefaultLength()
    }

    override fun onDestroyView() {
        timer?.cancel()
        super.onDestroyView()
    }

    /** Uses the length saved in Settings, unless a session is already in progress. */
    private fun applyDefaultLength() {
        if (sessionStart != 0L || view == null) return
        rgLength.check(
            when (Prefs(requireContext()).focusMinutes) {
                5 -> R.id.rb5
                15 -> R.id.rb15
                else -> R.id.rb25
            }
        )
        updateClock()
    }

    private fun startTimer() {
        if (sessionStart == 0L) sessionStart = System.currentTimeMillis()
        running = true
        btnStartPause.text = "Pause"
        tvStatus.text = "Focusing"
        setLengthEnabled(false)

        timer = object : CountDownTimer(millisLeft, 1000) {
            override fun onTick(remaining: Long) {
                millisLeft = remaining
                updateClock()
            }

            override fun onFinish() = completeSession()
        }.start()
    }

    private fun pauseTimer() {
        timer?.cancel()
        running = false
        btnStartPause.text = "Resume"
        tvStatus.text = "Paused"
    }

    private fun confirmStop() {
        if (sessionStart == 0L) {
            context?.toast("No session running")
            return
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Stop session")
            .setMessage("End this session early? It will be saved as not completed.")
            .setPositiveButton("Stop") { _, _ ->
                // The session may have finished while this dialog was open.
                if (sessionStart != 0L) {
                    val focusedMinutes = ((selectedMinutes * MINUTE - millisLeft) / MINUTE).toInt()
                    saveSession(focusedMinutes, completed = false)
                    resetTimer()
                }
            }
            .setNegativeButton("Keep going", null)
            .show()
    }

    private fun completeSession() {
        val minutes = selectedMinutes
        saveSession(minutes, completed = true)
        resetTimer()
        AlertDialog.Builder(requireContext())
            .setTitle("Session complete")
            .setMessage("Well done. You focused for $minutes minutes.")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun saveSession(minutes: Int, completed: Boolean) {
        FirebaseRepo.addFocusSession(
            minutes, sessionStart, System.currentTimeMillis(), completed
        ) { error ->
            context?.toast(error ?: if (completed) "Session saved" else "Session stopped")
        }
    }

    private fun resetTimer() {
        timer?.cancel()
        timer = null
        running = false
        sessionStart = 0L
        millisLeft = selectedMinutes * MINUTE
        btnStartPause.text = "Start"
        tvStatus.text = "Ready"
        setLengthEnabled(true)
        updateClock()
    }

    private fun setLengthEnabled(enabled: Boolean) {
        for (i in 0 until rgLength.childCount) rgLength.getChildAt(i).isEnabled = enabled
    }

    private fun updateClock() {
        val seconds = millisLeft / 1000
        tvTimer.text = String.format(Locale.ENGLISH, "%02d:%02d", seconds / 60, seconds % 60)
    }

    companion object {
        private const val MINUTE = 60_000L
    }
}
