package com.lsagwityi.kcaa

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ChangePasswordActivity :
    AppCompatActivity() {

    private lateinit var edtNewPassword: EditText

    private lateinit var edtConfirmPassword:
            EditText

    private lateinit var btnChangePassword:
            Button

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(savedInstanceState)

        val sharedPreferences =
            getSharedPreferences(
                "KCAA_PREFS",
                MODE_PRIVATE
            )

        val isLoggedIn =
            sharedPreferences.getBoolean(
                "isLoggedIn",
                false
            )

        val token =
            sharedPreferences.getString(
                "authToken",
                null
            )

        val mustChangePassword =
            sharedPreferences.getBoolean(
                "mustChangePassword",
                false
            )

        if (
            !isLoggedIn ||
            token.isNullOrBlank()
        ) {

            goToLogin()
            return
        }

        if (!mustChangePassword) {

            goToHome()
            return
        }

        setContentView(
            R.layout.xml_change_password
        )

        edtNewPassword =
            findViewById(
                R.id.edtNewPassword
            )

        edtConfirmPassword =
            findViewById(
                R.id.edtConfirmPassword
            )

        btnChangePassword =
            findViewById(
                R.id.btnChangePassword
            )

        btnChangePassword
            .setOnClickListener {

                changePassword(token)
            }
    }

    private fun changePassword(
        token: String
    ) {

        val newPassword =
            edtNewPassword.text
                .toString()
                .trim()

        val confirmPassword =
            edtConfirmPassword.text
                .toString()
                .trim()

        if (newPassword.isEmpty()) {

            edtNewPassword.error =
                "New password is required"

            edtNewPassword.requestFocus()
            return
        }

        if (newPassword.length < 6) {

            edtNewPassword.error =
                "Password must be at least 6 characters"

            edtNewPassword.requestFocus()
            return
        }

        val passwordPattern =
            Regex(
                "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d).{6,}$"
            )

        if (
            !passwordPattern.matches(
                newPassword
            )
        ) {

            edtNewPassword.error =
                "Include uppercase, lowercase, and a number"

            edtNewPassword.requestFocus()
            return
        }

        if (
            newPassword !=
            confirmPassword
        ) {

            edtConfirmPassword.error =
                "Passwords do not match"

            edtConfirmPassword
                .requestFocus()

            return
        }

        btnChangePassword.isEnabled =
            false

        val request =
            ChangeStudentPasswordRequest(
                newPassword = newPassword
            )

        ApiClient.apiService
            .changeTemporaryPassword(
                authorizationHeader =
                    "Bearer $token",
                request = request
            )
            .enqueue(
                object :
                    Callback<
                            ChangeStudentPasswordResponse
                            > {

                    override fun onResponse(
                        call:
                        Call<
                                ChangeStudentPasswordResponse
                                >,
                        response:
                        Response<
                                ChangeStudentPasswordResponse
                                >
                    ) {

                        btnChangePassword
                            .isEnabled = true

                        if (
                            response.isSuccessful &&
                            response.body() != null
                        ) {

                            val sharedPreferences =
                                getSharedPreferences(
                                    "KCAA_PREFS",
                                    MODE_PRIVATE
                                )

                            sharedPreferences
                                .edit()
                                .putBoolean(
                                    "mustChangePassword",
                                    false
                                )
                                .commit()

                            Toast.makeText(
                                this@ChangePasswordActivity,
                                "Password changed successfully.",
                                Toast.LENGTH_LONG
                            ).show()

                            KcaaNotificationHelper
                                .showSafetyNotification(
                                    this@ChangePasswordActivity
                                )

                            goToHome()

                        } else {

                            Toast.makeText(
                                this@ChangePasswordActivity,
                                "Unable to change password.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call:
                        Call<
                                ChangeStudentPasswordResponse
                                >,
                        throwable: Throwable
                    ) {

                        btnChangePassword
                            .isEnabled = true

                        Toast.makeText(
                            this@ChangePasswordActivity,
                            "Unable to connect to KCAA. Please try again.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
    }

    private fun goToHome() {

        val intent =
            Intent(
                this,
                HomeActivity::class.java
            )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    private fun goToLogin() {

        val intent =
            Intent(
                this,
                LoginActivity::class.java
            )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
    }
}