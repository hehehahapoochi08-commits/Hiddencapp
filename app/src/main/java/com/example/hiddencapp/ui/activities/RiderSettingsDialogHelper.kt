package com.example.hiddencapp.ui.activities

import android.content.Context
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.hiddencapp.databinding.DialogChangePasswordBinding

object RiderSettingsDialogHelper {
    fun showChangePasswordDialog(context: Context) {
        try {
            val dialogBinding = DialogChangePasswordBinding.inflate(android.view.LayoutInflater.from(context))
            val dialog = AlertDialog.Builder(context)
                .setView(dialogBinding.root)
                .setCancelable(true)
                .create()

            dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }
            dialogBinding.btnChange.setOnClickListener {
                val current = dialogBinding.etCurrentPassword.text?.toString()?.trim() ?: ""
                val newPass = dialogBinding.etNewPassword.text?.toString()?.trim() ?: ""
                val confirm = dialogBinding.etConfirmPassword.text?.toString()?.trim() ?: ""

                if (current.isEmpty()) {
                    dialogBinding.etCurrentPassword.error = "Enter current password"
                    return@setOnClickListener
                }
                if (newPass.length < 6) {
                    dialogBinding.etNewPassword.error = "Minimum 6 characters"
                    return@setOnClickListener
                }
                if (newPass != confirm) {
                    dialogBinding.etConfirmPassword.error = "Passwords do not match"
                    return@setOnClickListener
                }

                val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                val user = auth.currentUser
                val email = user?.email
                if (user == null || email.isNullOrEmpty()) {
                    Toast.makeText(context, "Not logged in", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                dialogBinding.btnChange.isEnabled = false
                dialogBinding.btnChange.text = "Changing..."

                val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, current)
                user.reauthenticate(credential)
                    .addOnSuccessListener {
                        user.updatePassword(newPass)
                            .addOnSuccessListener {
                                Toast.makeText(context, "Password updated", Toast.LENGTH_SHORT).show()
                                dialog.dismiss()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Failed to update: ${e.message}", Toast.LENGTH_LONG).show()
                                dialogBinding.btnChange.isEnabled = true
                                dialogBinding.btnChange.text = "Change"
                            }
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(context, "Re-authentication failed: ${e.message}", Toast.LENGTH_LONG).show()
                        dialogBinding.btnChange.isEnabled = true
                        dialogBinding.btnChange.text = "Change"
                    }
            }

            dialog.show()
        } catch (e: Exception) {
            android.util.Log.e("RiderSettings", "Error showing dialog: ${e.message}", e)
            Toast.makeText(context, "Unable to open change password dialog", Toast.LENGTH_SHORT).show()
        }
    }
}


