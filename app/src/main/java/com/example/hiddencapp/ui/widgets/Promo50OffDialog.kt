package com.example.hiddencapp.ui.widgets

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.DialogFragment
import com.example.hiddencapp.R

class Promo50OffDialog : DialogFragment() {

    private var onUseCodeClickListener: (() -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_promo_50_off, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnClose = view.findViewById<Button>(R.id.btnClose50Off)
        val btnUseCode = view.findViewById<Button>(R.id.btnUseCode50Off)

        btnClose.setOnClickListener {
            dismiss()
        }

        btnUseCode.setOnClickListener {
            onUseCodeClickListener?.invoke()
            dismiss()
        }
    }

    fun setOnUseCodeClickListener(listener: () -> Unit) {
        onUseCodeClickListener = listener
    }

    companion object {
        fun newInstance(): Promo50OffDialog {
            return Promo50OffDialog()
        }
    }
}












