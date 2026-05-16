package com.vidyarthi.bus.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.vidyarthi.bus.databinding.ActivityAdminLoginBinding
import com.vidyarthi.bus.util.UserPreferences

class AdminLoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminLoginBinding

    // Default admin credentials — change before production
    private val ADMIN_EMAIL = "parudarshan1234@gmail.com"
    private val ADMIN_PASSWORD = "dar123bdb@"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Admin Login"

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter credentials.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (email == ADMIN_EMAIL && password == ADMIN_PASSWORD) {
                UserPreferences.setAdminSession(this, true)
                startActivity(Intent(this, AdminActivity::class.java))
                finish()
            } else {
                binding.etEmail.error = null
                binding.etPassword.error = "Invalid credentials"
                Toast.makeText(this, "Invalid credentials.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
