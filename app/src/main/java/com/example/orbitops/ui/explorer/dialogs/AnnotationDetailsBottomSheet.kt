package com.example.orbitops.ui.explorer.dialogs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.example.orbitops.ui.explorer.models.Annotation // Assuming this is the correct Annotation model
import com.example.orbitops.R

class AnnotationDetailsBottomSheet : BottomSheetDialogFragment() {

    private lateinit var annotation: Annotation

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            // TODO: Retrieve annotation from arguments. For now, using a placeholder if parcelable is not set up.
            // annotation = it.getParcelable("annotation_arg") ?: Annotation("0", "Error", "No data", 0f, 0f, 0L)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // TODO: Inflate a layout for the bottom sheet. Using a placeholder view for now.
        // return inflater.inflate(R.layout.bottom_sheet_annotation_details, container, false)
        return View(context) // Placeholder
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // TODO: Setup views with annotation details
    }

    companion object {
        fun newInstance(annotation: Annotation): AnnotationDetailsBottomSheet {
            val fragment = AnnotationDetailsBottomSheet()
            val args = Bundle()
            // TODO: Add annotation to bundle, preferably as Parcelable
            // args.putParcelable("annotation_arg", annotation)
            fragment.arguments = args
            return fragment
        }
    }
}
