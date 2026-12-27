package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo

/** Holds the bottom navigation bar and the five main fragments. */
class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (!FirebaseRepo.isSignedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        bottomNav = findViewById(R.id.bottomNav)
        bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }
        if (savedInstanceState == null) showTab(R.id.nav_home)

        // Back goes to Home first, and leaves the app only from Home.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (bottomNav.selectedItemId != R.id.nav_home) openTab(R.id.nav_home) else finish()
            }
        })
    }

    /** Lets a fragment switch to another tab. */
    fun openTab(itemId: Int) {
        bottomNav.selectedItemId = itemId
    }

    /**
     * Fragments are hidden instead of replaced, so the focus timer keeps running
     * while the user looks at another tab.
     */
    private fun showTab(itemId: Int) {
        val tag = when (itemId) {
            R.id.nav_tasks -> "tasks"
            R.id.nav_notes -> "notes"
            R.id.nav_focus -> "focus"
            R.id.nav_profile -> "profile"
            else -> "home"
        }
        val transaction = supportFragmentManager.beginTransaction()
        for (fragment in supportFragmentManager.fragments) transaction.hide(fragment)

        val existing = supportFragmentManager.findFragmentByTag(tag)
        if (existing != null) transaction.show(existing)
        else transaction.add(R.id.fragmentContainer, createFragment(tag), tag)
        transaction.commit()
    }

    private fun createFragment(tag: String): Fragment = when (tag) {
        "tasks" -> TasksFragment()
        "notes" -> NotesFragment()
        "focus" -> FocusFragment()
        "profile" -> ProfileFragment()
        else -> HomeFragment()
    }
}
