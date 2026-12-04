package com.example.mediqueue

import android.os.Bundle
import android.content.Intent
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLoginSubmit)
        val tvGoRegister = findViewById<TextView>(R.id.tvGoRegister)
        val btnTogglePassword =
            findViewById<ImageButton>(R.id.btnTogglePassword)

        // VISIBILITY PASSWORD
        var isPasswordVisible = false

        btnTogglePassword.setOnClickListener {
            val cursorPosition = etPassword.selectionStart

            if (isPasswordVisible) {
                etPassword.transformationMethod =
                    PasswordTransformationMethod.getInstance()

                btnTogglePassword.setImageResource(
                    R.drawable.ic_visibility_off
                )

                btnTogglePassword.contentDescription =
                    "Tampilkan password"

                isPasswordVisible = false

            } else {
                etPassword.transformationMethod =
                    HideReturnsTransformationMethod.getInstance()

                btnTogglePassword.setImageResource(
                    R.drawable.ic_visibility
                )

                btnTogglePassword.contentDescription =
                    "Sembunyikan password"

                isPasswordVisible = true
            }

            etPassword.setSelection(
                cursorPosition.coerceAtMost(etPassword.text.length)
            )
        }

        tvGoRegister.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }

        btnLogin.setOnClickListener {

            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            when {
                email.isEmpty() -> {
                    etEmail.error = "Email wajib diisi"
                }

                password.isEmpty() -> {
                    etPassword.error = "Password wajib diisi"
                }

                else -> {
                    btnLogin.isEnabled = false

                    auth.signInWithEmailAndPassword(email, password)
                        .addOnSuccessListener { result ->

                            val uid = result.user?.uid

                            if (uid == null) {
                                btnLogin.isEnabled = true
                                auth.signOut()

                                Toast.makeText(
                                    this,
                                    "UID pengguna tidak ditemukan",
                                    Toast.LENGTH_SHORT
                                ).show()

                                return@addOnSuccessListener
                            }

                            db.collection("users")
                                .document(uid)
                                .get()
                                .addOnSuccessListener { document ->

                                    val role = document.getString("role")

                                    if (role == "patient") {

                                        Toast.makeText(
                                            this,
                                            "Login Pasien berhasil!",
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        startActivity(
                                            Intent(
                                                this,
                                                PatientHomeActivity::class.java
                                            )
                                        )

                                        finish()

                                    } else {
                                        auth.signOut()
                                        btnLogin.isEnabled = true

                                        Toast.makeText(
                                            this,
                                            "Akun pasien tidak ditemukan",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                                .addOnFailureListener { error ->
                                    auth.signOut()
                                    btnLogin.isEnabled = true

                                    Toast.makeText(
                                        this,
                                        "Gagal membaca profil: ${error.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                        }
                        .addOnFailureListener { error ->

                            btnLogin.isEnabled = true

                            Toast.makeText(
                                this,
                                "Login gagal: ${error.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }
        }
    }
}
