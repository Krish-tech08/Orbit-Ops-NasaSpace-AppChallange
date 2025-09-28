package com.example.orbitops.ui.explorer.dialogs

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.example.orbitops.R

class SearchDialogFragment(
    private val onSearch: (query: String, searchType: SearchType) -> Unit
) : DialogFragment() {

    enum class SearchType {
        AI, COORDINATE, TEXT
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        // TODO: Inflate and set up a custom layout for the search dialog
        // For now, using a simple AlertDialog as a placeholder
        return MaterialAlertDialogBuilder(requireContext())
            .setTitle("Search") // Placeholder title
            .setMessage("Search functionality to be implemented.") // Placeholder message
            .setPositiveButton("Search") { _, _ ->
                // TODO: Get actual query and type from dialog's input fields
                onSearch("Sample Query", SearchType.TEXT) // Placeholder callback
            }
            .setNegativeButton("Cancel", null)
            .create()
    }
}
