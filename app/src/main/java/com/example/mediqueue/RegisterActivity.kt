package com.example.mediqueue

import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etName = findViewById<EditText>(R.id.etName)
        val etEmail = findViewById<EditText>(R.id.etRegEmail)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val etPassword = findViewById<EditText>(R.id.etRegPassword)

        val btnTogglePassword =
            findViewById<ImageButton>(R.id.btnTogglePassword)

        val btnRegister =
            findViewById<Button>(R.id.btnRegisterSubmit)

        val tvGoLogin =
            findViewById<TextView>(R.id.tvGoLogin)

        // FITUR LIHAT / SEMBUNYIKAN PASSWORD
        var isPasswordVisible = false

        btnTogglePassword.setOnClickListener {
            val posisiKursor = etPassword.selectionStart

            if (isPasswordVisible) {
                etPassword.transformationMethod =
                    PasswordTransformationMethod.getInstance()

                btnTogglePassword.setImageResource(
                    R.drawable.ic_visibility_off
                )
            } else {
                etPassword.transformationMethod =
                    HideReturnsTransformationMethod.getInstance()

                btnTogglePassword.setImageResource(
                    R.drawable.ic_visibility
                )
            }

            isPasswordVisible = !isPasswordVisible

            etPassword.setSelection(
                posisiKursor.coerceAtMost(etPassword.text.length)
            )
        }

        // KEMBALI KE LOGIN
        tvGoLogin.setOnClickListener {
            finish()
        }

        // PROSES PENDAFTARAN
        btnRegister.setOnClickListener {

            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val password = etPassword.text.toString()

            when {
                name.isEmpty() -> {
                    etName.error = "Nama lengkap wajib diisi"
                }

                email.isEmpty() -> {
                    etEmail.error = "Email wajib diisi"
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = "Format email tidak valid"
                }

                phone.isEmpty() -> {
                    etPhone.error = "Nomor HP wajib diisi"
                }

                phone.length < 10 -> {
                    etPhone.error = "Nomor HP minimal 10 digit"
                }

                password.isEmpty() -> {
                    etPassword.error = "Password wajib diisi"
                }

                password.length < 6 -> {
                    etPassword.error = "Password minimal 6 karakter"
                }

                else -> {
                    btnRegister.isEnabled = false
                    btnRegister.text = "Mendaftar..."

                    auth.createUserWithEmailAndPassword(
                        email,
                        password
                    )
                        .addOnSuccessListener { result ->

                            val uid = result.user?.uid

                            if (uid == null) {
                                btnRegister.isEnabled = true
                                btnRegister.text = "Daftar"

                                Toast.makeText(
                                    this,
                                    "Gagal mendapatkan UID pengguna",
                                    Toast.LENGTH_SHORT
                                ).show()

                                return@addOnSuccessListener
                            }

                            val userData = hashMapOf(
                                "uid" to uid,
                                "name" to name,
                                "email" to email,
                                "phone" to phone,
                                "role" to "patient"
                            )

                            simpanProfilKeFirestore(
                                uid,
                                userData,
                                btnRegister
                            )
                        }
                        .addOnFailureListener { error ->

                            btnRegister.isEnabled = true
                            btnRegister.text = "Daftar"

                            Toast.makeText(
                                this,
                                "Pendaftaran gagal: ${error.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }
        }
    }

    // MENYIMPAN DATA PASIEN KE FIRESTORE
    private fun simpanProfilKeFirestore(
        uid: String,
        userData: HashMap<String, String>,
        tombol: Button
    ) {
        db.collection("users")
            .document(uid)
            .set(userData)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Pendaftaran berhasil! Silakan login.",
                    Toast.LENGTH_LONG
                ).show()

                auth.signOut()
                finish()
            }
            .addOnFailureListener { error ->

                tombol.isEnabled = true
                tombol.text = "Daftar"

                AlertDialog.Builder(this)
                    .setTitle("Profil Belum Tersimpan")
                    .setMessage(
                        "Akun berhasil dibuat, tetapi data profil " +
                                "belum berhasil disimpan.\n\n" +
                                "Pesan: ${error.message}\n\n" +
                                "Apakah kamu ingin mencoba menyimpan kembali?"
                    )
                    .setCancelable(false)
                    .setPositiveButton("Coba Lagi") { _, _ ->

                        tombol.isEnabled = false
                        tombol.text = "Menyimpan..."

                        simpanProfilKeFirestore(
                            uid,
                            userData,
                            tombol
                        )
                    }
                    .setNegativeButton("Nanti") { _, _ ->
                        auth.signOut()
                        finish()
                    }
                    .show()
            }
    }
}
