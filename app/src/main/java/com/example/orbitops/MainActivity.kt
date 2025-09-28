package com.example.orbitops

import android.os.Bundle
import android.view.WindowInsets
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.orbitops.databinding.ActivityMainBinding
import com.example.orbitops.fragment.DiscoveriesFragment
import com.example.orbitops.fragment.ExplorerFragment
import com.example.orbitops.fragment.HomeFragment
import com.example.orbitops.fragment.ProfileFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var activeFragment: Fragment? = null

    // Cache fragment instances
    private val fragments: Map<Int, Fragment> = mapOf(
        R.id.nav_home to HomeFragment(),
        R.id.nav_explorer to ExplorerFragment(),
        R.id.nav_discoveries to DiscoveriesFragment(),
        R.id.nav_profile to ProfileFragment()
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Opt into edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNavigation()
        handleInsetsForBottomNav()

        if (savedInstanceState == null) {
            val ft = supportFragmentManager.beginTransaction()
            fragments.forEach { (id, fragment) ->
                ft.add(R.id.fragment_container, fragment, id.toString())
                if (id != R.id.nav_home) ft.hide(fragment)
            }
            ft.commit()
            activeFragment = fragments[R.id.nav_home]
        } else {
            fragments.forEach { (_, fragment) ->
                if (fragment.isAdded && fragment.isVisible) {
                    activeFragment = fragment
                }
            }
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val selectedFragment = fragments[item.itemId]
            if (selectedFragment != null && activeFragment != selectedFragment) {
                val transaction = supportFragmentManager.beginTransaction()
                val currentItemId = binding.bottomNavigation.selectedItemId

                if (item.itemId > currentItemId) {
                    transaction.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                } else {
                    transaction.setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
                }

                activeFragment?.let { transaction.hide(it) }
                transaction.show(selectedFragment)
                transaction.commit()
                activeFragment = selectedFragment
            }
            true
        }
    }

    /**
     * Handles gesture navigation bar insets dynamically for responsive bottom nav.
     */
    private fun handleInsetsForBottomNav() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNavigationContainer) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            // Apply bottom system bar insets (for gesture navigation)
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                systemBars.bottom
            )

            // Return insets with bottom consumed
            WindowInsetsCompat.Builder(insets)
                .setInsets(WindowInsetsCompat.Type.systemBars(),
                    androidx.core.graphics.Insets.of(
                        systemBars.left,
                        systemBars.top,
                        systemBars.right,
                        0 // Bottom consumed
                    ))
                .build()
        }

        // Handle fragment container insets separately
        ViewCompat.setOnApplyWindowInsetsListener(binding.fragmentContainer) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            // Apply top system bar insets (status bar) to fragment container
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                0 // Bottom handled by bottom nav container
            )

            insets
        }
    }
}