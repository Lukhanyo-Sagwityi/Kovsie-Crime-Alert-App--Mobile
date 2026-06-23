package com.lsagwityi.kcaa

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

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

        btnCreateAccount.setOnClickListener {
            registerStudent()
        }

        txtLogin.setOnClickListener {
            Toast.makeText(this, "Login page will open later", Toast.LENGTH_SHORT).show()
        }
        setupSmoothInputScrolling()
    }
    private fun setupSmoothInputScrolling() {
        val inputFields = listOf(
            edtName,
            edtSurname,
            edtStudentNumber,
            edtStudentEmail,
            edtIdNumber,
            edtLocation
        )

        inputFields.forEach { editText ->
            editText.setOnFocusChangeListener { view, hasFocus ->
                if (hasFocus) {
                    registerScrollView.postDelayed({
                        registerScrollView.smoothScrollTo(0, view.top - 40)
                    }, 250)
                }
            }
        }
    }
    private fun registerStudent() {
        val name = edtName.text.toString().trim()
        val surname = edtSurname.text.toString().trim()
        val studentNumber = edtStudentNumber.text.toString().trim()
        val studentEmail = edtStudentEmail.text.toString().trim()
        val idNumber = edtIdNumber.text.toString().trim()
        val location = edtLocation.text.toString().trim()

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

        Toast.makeText(this, "Registration details captured successfully", Toast.LENGTH_LONG).show()
    }
}