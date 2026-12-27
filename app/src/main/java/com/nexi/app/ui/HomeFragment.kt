package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.google.firebase.firestore.ListenerRegistration
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Prefs
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Home dashboard: greeting, picture, live totals and shortcuts. */
class HomeFragment : Fragment(R.layout.fragment_home) {

    private var listeners: List<ListenerRegistration> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.tvDate).text =
            SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())

        // The name arrives with the Intent after sign up, and from Firestore after login.
        showGreeting(requireActivity().intent.getStringExtra(Extras.USER_NAME).orEmpty())
        FirebaseRepo.loadProfile { user -> if (user != null) showGreeting(user.name) }

        // Online image, with a local image while loading or when offline
        Glide.with(this)
            .load(BANNER_URL)
            .placeholder(R.drawable.img_banner)
            .error(R.drawable.img_banner)
            .centerCrop()
            .into(view.findViewById<ImageView>(R.id.imgBanner))

        view.findViewById<View>(R.id.cardAddTask).setOnClickListener {
            startActivity(Intent(requireContext(), TaskFormActivity::class.java))
        }
        view.findViewById<View>(R.id.cardAddNote).setOnClickListener {
            startActivity(Intent(requireContext(), NoteFormActivity::class.java))
        }
        view.findViewById<View>(R.id.cardFocus).setOnClickListener {
            (requireActivity() as MainActivity).openTab(R.id.nav_focus)
        }
        view.findViewById<View>(R.id.cardFeedback).setOnClickListener {
            startActivity(Intent(requireContext(), FeedbackActivity::class.java))
        }
    }

    override fun onStart() {
        super.onStart()
        applyBannerSetting()
        listeners = FirebaseRepo.listenStats { stats ->
            setText(R.id.tvPendingCount, stats.tasksPending.toString())
            setText(R.id.tvDoneCount, stats.tasksDone.toString())
            setText(R.id.tvNotesCount, stats.notes.toString())
            setText(R.id.tvFocusCount, stats.sessionsCompleted.toString())
        }
    }

    override fun onStop() {
        listeners.forEach { it.remove() }
        super.onStop()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        if (!hidden) applyBannerSetting()
    }

    private fun applyBannerSetting() {
        view?.findViewById<View>(R.id.cardBanner)?.visibility =
            if (Prefs(requireContext()).showBanner) View.VISIBLE else View.GONE
    }

    private fun showGreeting(name: String) {
        val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
        val firstName = name.trim().substringBefore(" ")
        setText(R.id.tvGreeting, if (firstName.isEmpty()) greeting else "$greeting, $firstName")
    }

    private fun setText(id: Int, text: String) {
        view?.findViewById<TextView>(id)?.text = text
    }

    companion object {
        private const val BANNER_URL = "https://picsum.photos/id/180/900/400"
    }
}
