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

class PromoFreeDeliveryDialog : DialogFragment() {

    private var onOrderNowClickListener: (() -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_promo_free_delivery, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnClose = view.findViewById<Button>(R.id.btnCloseFreeDelivery)
        val btnOrderNow = view.findViewById<Button>(R.id.btnOrderNowFreeDelivery)

        btnClose.setOnClickListener {
            dismiss()
        }

        btnOrderNow.setOnClickListener {
            onOrderNowClickListener?.invoke()
            dismiss()
        }
    }

    fun setOnOrderNowClickListener(listener: () -> Unit) {
        onOrderNowClickListener = listener
    }

    companion object {
        fun newInstance(): PromoFreeDeliveryDialog {
            return PromoFreeDeliveryDialog()
        }
    }
}












