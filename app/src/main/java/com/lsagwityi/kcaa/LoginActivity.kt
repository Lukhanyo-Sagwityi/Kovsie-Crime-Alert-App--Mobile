package com.lsagwityi.kcaa
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    private lateinit var loginScrollView: ScrollView
    private lateinit var edtLoginEmail: EditText
    private lateinit var edtLoginPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var txtForgotPassword: TextView
    private lateinit var txtRegister: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.xml_login)

        loginScrollView = findViewById(R.id.loginScrollView)
        edtLoginEmail = findViewById(R.id.edtLoginEmail)
        edtLoginPassword = findViewById(R.id.edtLoginPassword)
        btnLogin = findViewById(R.id.btnLogin)
        txtForgotPassword = findViewById(R.id.txtForgotPassword)
        txtRegister = findViewById(R.id.txtRegister)

        val sharedPreferences = getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)
        val isLoggedIn = sharedPreferences.getBoolean("isLoggedIn", false)

        if (isLoggedIn) {
            val intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        btnLogin.setOnClickListener {
            loginStudent()
        }

        txtForgotPassword.setOnClickListener {
            Toast.makeText(this, "Forgot password will be added later", Toast.LENGTH_SHORT).show()
        }

        txtRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
        setupSmoothInputScrolling()
    }
    private fun setupSmoothInputScrolling() {
        val inputFields = listOf(edtLoginEmail, edtLoginPassword
        )

        inputFields.forEach { editText ->
            editText.setOnFocusChangeListener { view, hasFocus ->
                if (hasFocus) {
                    loginScrollView.postDelayed({
                        loginScrollView.smoothScrollTo(0, view.top - 40)
                    }, 250)
                }
            }
        }
    }
    private fun loginStudent() {
        val email = edtLoginEmail.text.toString().trim()
        val password = edtLoginPassword.text.toString().trim()

        if (email.isEmpty()) {
            edtLoginEmail.error = "Student email is required"
            edtLoginEmail.requestFocus()
            return
        }

        val studentEmailPattern = Regex("^\\d{10}@ufs4life\\.ac\\.za$")

        if (!studentEmailPattern.matches(email)) {
            edtLoginEmail.error = "Email must be 10 digits followed by @ufs4life.ac.za"
            edtLoginEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            edtLoginPassword.error = "Password is required"
            edtLoginPassword.requestFocus()
            return
        }
        val sharedPreferences = getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)

        val hasRegistered = sharedPreferences.getBoolean("hasRegistered", false)
        val registeredEmail = sharedPreferences.getString("registeredEmail", "")
        val registeredPassword = sharedPreferences.getString("registeredPassword", "")

        if (!hasRegistered) {
            Toast.makeText(this, "No account found. Please register first.", Toast.LENGTH_LONG).show()
            return
        }

        if (email != registeredEmail) {
            edtLoginEmail.error = "This email is not registered"
            edtLoginEmail.requestFocus()
            return
        }

        if (password != registeredPassword) {
            edtLoginPassword.error = "Incorrect password"
            edtLoginPassword.requestFocus()
            return
        }

        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()

        sharedPreferences.edit()
            .putBoolean("isLoggedIn", true)
            .commit()

        val intent = Intent(this, HomeActivity::class.java)
        startActivity(intent)
        finish()
    }
}