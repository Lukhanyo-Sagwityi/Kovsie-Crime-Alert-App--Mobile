package com.lsagwityi.kcaa

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {

    private lateinit var loginScrollView: ScrollView
    private lateinit var edtLoginEmail: EditText
    private lateinit var edtLoginPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var txtForgotPassword: TextView
    private lateinit var txtRegister: TextView

    private val notificationPermissionRequestCode = 3001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.xml_login)

        requestNotificationPermissionIfNeeded()

        loginScrollView = findViewById(R.id.loginScrollView)
        edtLoginEmail = findViewById(R.id.edtLoginEmail)
        edtLoginPassword = findViewById(R.id.edtLoginPassword)
        btnLogin = findViewById(R.id.btnLogin)
        txtForgotPassword = findViewById(R.id.txtForgotPassword)
        txtRegister = findViewById(R.id.txtRegister)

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

        val mustChangePassword =
            sharedPreferences.getBoolean(
                "mustChangePassword",
                false
            )

        if (isLoggedIn) {

            if (mustChangePassword) {

                val intent =
                    Intent(
                        this,
                        ChangePasswordActivity::class.java
                    )

                intent.flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK

                startActivity(intent)
                finish()
                return
            }

            KcaaNotificationHelper
                .showSafetyNotification(this)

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
            return
        }

        btnLogin.setOnClickListener {
            loginStudent()
        }

        txtForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }

        txtRegister.setOnClickListener {
            val intent =
                Intent(
                    this,
                    RegisterActivity::class.java
                )

            startActivity(intent)
        }

        setupSmoothInputScrolling()
        setupPasswordToggle()
    }

    private fun setupSmoothInputScrolling() {

        val inputFields =
            listOf(
                edtLoginEmail,
                edtLoginPassword
            )

        inputFields.forEach { editText ->

            editText.setOnFocusChangeListener {
                    view,
                    hasFocus ->

                if (hasFocus) {

                    loginScrollView.postDelayed({

                        val scrollOffset =
                            if (
                                view.id ==
                                R.id.edtLoginPassword
                            ) {
                                260
                            } else {
                                120
                            }

                        loginScrollView.smoothScrollTo(
                            0,
                            view.top - scrollOffset
                        )

                    }, 250)
                }
            }
        }
    }

    private fun showForgotPasswordDialog() {

        AlertDialog.Builder(this)
            .setTitle("Forgot Password?")
            .setMessage(
                """
                Student passwords are reset by an authorised KCAA administrator.

                Please contact campus security or a KCAA administrator and provide your registered student email.

                The administrator will generate a temporary password for you.

                Sign in using the temporary password. You will then be required to create your own new password before continuing.
                """.trimIndent()
            )
            .setPositiveButton(
                "OK",
                null
            )
            .show()
    }

    private fun loginStudent() {

        val email =
            edtLoginEmail.text
                .toString()
                .trim()

        val password =
            edtLoginPassword.text
                .toString()
                .trim()

        if (email.isEmpty()) {

            edtLoginEmail.error =
                "Student email is required"

            edtLoginEmail.requestFocus()
            return
        }

        val studentEmailPattern =
            Regex(
                "^\\d{10}@ufs4life\\.ac\\.za$"
            )

        if (!studentEmailPattern.matches(email)) {

            edtLoginEmail.error =
                "Email must be 10 digits followed by @ufs4life.ac.za"

            edtLoginEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {

            edtLoginPassword.error =
                "Password is required"

            edtLoginPassword.requestFocus()
            return
        }

        btnLogin.isEnabled = false

        val request =
            LoginStudentRequest(
                studentEmail = email,
                password = password
            )

        ApiClient.apiService
            .loginStudent(request)
            .enqueue(
                object : Callback<AuthResponse> {

                    override fun onResponse(
                        call: Call<AuthResponse>,
                        response: Response<AuthResponse>
                    ) {

                        btnLogin.isEnabled = true

                        if (
                            response.isSuccessful &&
                            response.body() != null
                        ) {

                            val loginResponse =
                                response.body()!!

                            val sharedPreferences =
                                getSharedPreferences(
                                    "KCAA_PREFS",
                                    MODE_PRIVATE
                                )

                            val fullName =
                                "${loginResponse.firstName} ${loginResponse.surname}"

                            sharedPreferences
                                .edit()
                                .putBoolean(
                                    "isLoggedIn",
                                    true
                                )
                                .putString(
                                    "authToken",
                                    loginResponse.token
                                )
                                .putInt(
                                    "studentId",
                                    loginResponse.studentId
                                )
                                .putString(
                                    "registeredEmail",
                                    loginResponse.studentEmail
                                )
                                .putString(
                                    "studentName",
                                    fullName
                                )
                                .putString(
                                    "firstName",
                                    loginResponse.firstName
                                )
                                .putString(
                                    "surname",
                                    loginResponse.surname
                                )
                                .putString(
                                    "studentNumber",
                                    loginResponse.studentNumber
                                )
                                .putString(
                                    "residenceLocation",
                                    loginResponse.residenceLocation
                                )
                                .putString(
                                    "studentRole",
                                    "Student"
                                )
                                .putBoolean(
                                    "mustChangePassword",
                                    loginResponse.mustChangePassword
                                )
                                .commit()

                            Toast.makeText(
                                this@LoginActivity,
                                "Login successful",
                                Toast.LENGTH_SHORT
                            ).show()

                            if (
                                loginResponse
                                    .mustChangePassword
                            ) {

                                val intent =
                                    Intent(
                                        this@LoginActivity,
                                        ChangePasswordActivity::class.java
                                    )

                                intent.flags =
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_CLEAR_TASK

                                startActivity(intent)
                                finish()

                            } else {

                                KcaaNotificationHelper
                                    .showSafetyNotification(
                                        this@LoginActivity
                                    )

                                val intent =
                                    Intent(
                                        this@LoginActivity,
                                        HomeActivity::class.java
                                    )

                                intent.flags =
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_CLEAR_TASK

                                startActivity(intent)
                                finish()
                            }

                        } else {

                            Toast.makeText(
                                this@LoginActivity,
                                "Invalid email or password.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call: Call<AuthResponse>,
                        t: Throwable
                    ) {

                        btnLogin.isEnabled = true

                        Toast.makeText(
                            this@LoginActivity,
                            "Unable to connect to KCAA right now. Please check your internet connection and try again.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
    }

    private fun setupPasswordToggle() {

        var isPasswordVisible = false

        edtLoginPassword.setOnTouchListener {
                _,
                event ->

            val drawableEnd = 2

            if (
                event.action ==
                android.view.MotionEvent.ACTION_UP
            ) {

                val drawable =
                    edtLoginPassword
                        .compoundDrawables[
                        drawableEnd
                    ]

                if (
                    drawable != null &&
                    event.rawX >=
                    edtLoginPassword.right -
                    drawable.bounds.width() -
                    edtLoginPassword.paddingEnd
                ) {

                    isPasswordVisible =
                        !isPasswordVisible

                    edtLoginPassword.inputType =
                        if (isPasswordVisible) {

                            InputType.TYPE_CLASS_TEXT or
                                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD

                        } else {

                            InputType.TYPE_CLASS_TEXT or
                                    InputType.TYPE_TEXT_VARIATION_PASSWORD
                        }

                    edtLoginPassword.setSelection(
                        edtLoginPassword
                            .text
                            .length
                    )

                    return@setOnTouchListener true
                }
            }

            false
        }
    }

    private fun requestNotificationPermissionIfNeeded() {

        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {

            val permissionGranted =
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) ==
                        PackageManager.PERMISSION_GRANTED

            if (!permissionGranted) {

                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(
                        Manifest.permission.POST_NOTIFICATIONS
                    ),
                    notificationPermissionRequestCode
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {

        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (
            requestCode ==
            notificationPermissionRequestCode
        ) {

            if (
                grantResults.isNotEmpty() &&
                grantResults[0] ==
                PackageManager.PERMISSION_GRANTED
            ) {

                KcaaNotificationHelper
                    .showSafetyNotification(this)

            } else {

                Toast.makeText(
                    this,
                    "Notification permission is needed for quick panic access",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}