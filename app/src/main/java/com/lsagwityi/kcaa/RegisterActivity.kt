package com.lsagwityi.kcaa

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import android.text.Editable
import android.text.TextWatcher
import android.text.InputType

class RegisterActivity : AppCompatActivity() {

    private lateinit var edtName: EditText
    private lateinit var edtSurname: EditText
    private lateinit var edtStudentNumber: EditText
    private lateinit var edtStudentEmail: EditText
    private lateinit var edtIdNumber: EditText
    private lateinit var edtLocation: EditText
    private lateinit var btnCreateAccount: Button
    private lateinit var txtLogin: TextView
    private lateinit var registerScrollView: ScrollView
    private lateinit var edtPassword: EditText
    private lateinit var edtConfirmPassword: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.xml_register)

        edtName = findViewById(R.id.edtName)
        edtSurname = findViewById(R.id.edtSurname)
        edtStudentNumber = findViewById(R.id.edtStudentNumber)
        edtStudentEmail = findViewById(R.id.edtStudentEmail)
        edtIdNumber = findViewById(R.id.edtIdNumber)
        edtLocation = findViewById(R.id.edtLocation)
        btnCreateAccount = findViewById(R.id.btnCreateAccount)
        txtLogin = findViewById(R.id.txtLogin)
        registerScrollView= findViewById(R.id.registerScrollView)
        edtPassword = findViewById(R.id.edtPassword)
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword)

        btnCreateAccount.setOnClickListener {
            registerStudent()
        }

        txtLogin.setOnClickListener {
            val intent = Intent(this@RegisterActivity, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
        setupSmoothInputScrolling()
        setupPasswordToggles()

        edtStudentEmail.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}
            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {}
            override fun afterTextChanged(s: Editable?) {
                val email = s.toString()
                val pattern = Regex("^\\d{10}@ufs4life\\.ac\\.za$")

                if (email.isNotEmpty() && !pattern.matches(email)) {
                    edtStudentEmail.error = "Use format:xxxxxxxxxx@ufs4life.ac.za"
                }
            }
        })
    }
    private fun setupSmoothInputScrolling() {
        val inputFields = listOf(
            edtName,
            edtSurname,
            edtStudentNumber,
            edtStudentEmail,
            edtIdNumber,
            edtLocation,
            edtPassword,
            edtConfirmPassword
        )

        inputFields.forEach { editText ->
            editText.setOnFocusChangeListener { view, hasFocus ->
                if (hasFocus) {
                    registerScrollView.postDelayed({
                        val scrollOffset = if (
                            view.id == R.id.edtPassword ||
                            view.id == R.id.edtConfirmPassword
                        ) {
                            420
                        } else {
                            140
                        }

                        registerScrollView.smoothScrollTo(0, view.top - scrollOffset)
                    }, 300)
                }
            }
        }
    }
    private fun setupPasswordToggles() {
        var isPasswordVisible = false
        var isConfirmPasswordVisible = false

        edtPassword.setOnTouchListener { view, event ->
            val drawableEnd = 2

            if (event.action == android.view.MotionEvent.ACTION_UP) {
                val drawable = edtPassword.compoundDrawables[drawableEnd]

                if (drawable != null && event.rawX >= edtPassword.right - drawable.bounds.width() - edtPassword.paddingEnd) {
                    isPasswordVisible = !isPasswordVisible

                    edtPassword.inputType = if (isPasswordVisible) {
                        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    } else {
                        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    }

                    edtPassword.setSelection(edtPassword.text.length)
                    return@setOnTouchListener true
                }
            }

            false
        }

        edtConfirmPassword.setOnTouchListener { view, event ->
            val drawableEnd = 2

            if (event.action == android.view.MotionEvent.ACTION_UP) {
                val drawable = edtConfirmPassword.compoundDrawables[drawableEnd]

                if (drawable != null && event.rawX >= edtConfirmPassword.right - drawable.bounds.width() - edtConfirmPassword.paddingEnd) {
                    isConfirmPasswordVisible = !isConfirmPasswordVisible

                    edtConfirmPassword.inputType = if (isConfirmPasswordVisible) {
                        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    } else {
                        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    }

                    edtConfirmPassword.setSelection(edtConfirmPassword.text.length)
                    return@setOnTouchListener true
                }
            }

            false
        }
    }
    private fun registerStudent() {
        val name = edtName.text.toString().trim()
        val surname = edtSurname.text.toString().trim()
        val studentNumber = edtStudentNumber.text.toString().trim()
        val studentEmail = edtStudentEmail.text.toString().trim()
        val idNumber = edtIdNumber.text.toString().trim()
        val location = edtLocation.text.toString().trim()
        val password = edtPassword.text.toString().trim()
        val confirmPassword = edtConfirmPassword.text.toString().trim()

        if (name.isEmpty()) {
            edtName.error = "Name is required"
            edtName.requestFocus()
            return
        }

        if (surname.isEmpty()) {
            edtSurname.error = "Surname is required"
            edtSurname.requestFocus()
            return
        }

        if (studentNumber.isEmpty()) {
            edtStudentNumber.error = "Student number is required"
            edtStudentNumber.requestFocus()
            return
        }

        if (studentEmail.isEmpty()) {
            edtStudentEmail.error = "Student email is required"
            edtStudentEmail.requestFocus()
            return
        }

        if (idNumber.isEmpty()) {
            edtIdNumber.error = "ID number is required"
            edtIdNumber.requestFocus()
            return
        }

        if (location.isEmpty()) {
            edtLocation.error = "Location or residence is required"
            edtLocation.requestFocus()
            return
        }
        val studentEmailPattern = Regex("^\\d{10}@ufs4life\\.ac\\.za$")

        if (!studentEmailPattern.matches(studentEmail)) {
            edtStudentEmail.error = "Email must be 10 digits followed by @ufs4life.ac.za"
            edtStudentEmail.requestFocus()
            return
        }
        val emailStudentNumber = studentEmail.substringBefore("@")

        if (studentNumber != emailStudentNumber) {
            edtStudentEmail.error = "Email must start with your student number"
            edtStudentEmail.requestFocus()
            return
        }
        if (studentNumber.length != 10) {
            edtStudentNumber.error = "Student number must be 10 digits"
            edtStudentNumber.requestFocus()
            return
        }

        if (idNumber.length != 13) {
            edtIdNumber.error = "ID number must be 13 digits"
            edtIdNumber.requestFocus()
            return
        }

        if (password.isEmpty()) {
            edtPassword.error = "Password is required"
            edtPassword.requestFocus()
            return
        }

        if (password.length < 6) {
            edtPassword.error = "Password must be at least 6 characters"
            edtPassword.requestFocus()
            return
        }
        val passwordPattern = Regex("^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d).{6,}$")

        if (!passwordPattern.matches(password)) {
            edtPassword.error = "Password must include uppercase, lowercase, and a number"
            edtPassword.requestFocus()
            return
        }

        if (confirmPassword.isEmpty()) {
            edtConfirmPassword.error = "Please confirm your password"
            edtConfirmPassword.requestFocus()
            return
        }

        if (password != confirmPassword) {
            edtConfirmPassword.error = "Passwords do not match"
            edtConfirmPassword.requestFocus()
            return
        }

        btnCreateAccount.isEnabled = false

        val request = RegisterStudentRequest(
            studentNumber = studentNumber,
            firstName = name,
            surname = surname,
            studentEmail = studentEmail,
            idNumber = idNumber,
            residenceLocation = location,
            password = password
        )

        ApiClient.apiService.registerStudent(request).enqueue(object : retrofit2.Callback<Any> {
            override fun onResponse(
                call: retrofit2.Call<Any>,
                response: retrofit2.Response<Any>
            ) {
                btnCreateAccount.isEnabled = true

                if (response.isSuccessful) {
                    Toast.makeText(
                        this@RegisterActivity,
                        "Account created successfully. Please log in.",
                        Toast.LENGTH_LONG
                    ).show()

                    val intent = Intent(this@RegisterActivity, LoginActivity::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(
                        this@RegisterActivity,
                        "Registration failed. Email or student number may already exist.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            override fun onFailure(
                call: retrofit2.Call<Any>,
                t: Throwable
            ) {
                btnCreateAccount.isEnabled = true

                Toast.makeText(
                    this@RegisterActivity,
                    "Unable to create your account right now. Please check your internet connection and try again.",
                    Toast.LENGTH_LONG
                ).show()
            }
        })

    }
}