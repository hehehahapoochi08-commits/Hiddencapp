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

class PromoBuy1Get1Dialog : DialogFragment() {

    private var onShopNowClickListener: (() -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_promo_buy1get1, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnClose = view.findViewById<Button>(R.id.btnCloseBuy1Get1)
        val btnShopNow = view.findViewById<Button>(R.id.btnShopNowBuy1Get1)

        btnClose.setOnClickListener {
            dismiss()
        }

        btnShopNow.setOnClickListener {
            onShopNowClickListener?.invoke()
            dismiss()
        }
    }

    fun setOnShopNowClickListener(listener: () -> Unit) {
        onShopNowClickListener = listener
    }

    companion object {
        fun newInstance(): PromoBuy1Get1Dialog {
            return PromoBuy1Get1Dialog()
        }
    }
}












