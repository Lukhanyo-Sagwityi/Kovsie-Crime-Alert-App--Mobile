package com.lsagwityi.kcaa

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class CrimeMapActivity : AppCompatActivity() {

    private lateinit var txtBackHome: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.xml_crime_map)

        txtBackHome = findViewById(R.id.txtBackHome)

        txtBackHome.setOnClickListener {
            finish()
        }
    }
}