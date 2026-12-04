package com.example.mediqueue

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var btnBack: View
    private lateinit var btnSettings: View
    private lateinit var tvPhoto: TextView
    private lateinit var tvProfileName: TextView

    private lateinit var etName: EditText
    private lateinit var etPhone: EditText
    private lateinit var etEmail: EditText
    private lateinit var etBirth: EditText

    private lateinit var rgGender: RadioGroup
    private lateinit var rbMale: RadioButton
    private lateinit var rbFemale: RadioButton
    private lateinit var tvGender: TextView

    private lateinit var tvNameError: TextView
    private lateinit var tvPhoneError: TextView
    private lateinit var tvSaveError: TextView

    private lateinit var layoutActions: View
    private lateinit var btnUpdate: Button
    private lateinit var btnCancel: Button
    private lateinit var btnLogout: Button

    private var isEditMode = false
    private var isSaving = false
    private var imageProfile: ImageView? = null

    private var savedName = ""
    private var savedPhone = ""
    private var savedBirth = ""
    private var savedGender = ""

    private val pilihFotoLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null && isAdded) {
                simpanFotoProfil(uri)
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        btnBack = view.findViewById(R.id.btnBackProfile)
        btnSettings = view.findViewById(R.id.btnProfileSettings)

        tvPhoto = view.findViewById(R.id.tvProfilePhoto)
        tvProfileName = view.findViewById(R.id.tvProfileName)

        etName = view.findViewById(R.id.etProfileName)
        etPhone = view.findViewById(R.id.etProfilePhone)
        etEmail = view.findViewById(R.id.etProfileEmail)
        etBirth = view.findViewById(R.id.etProfileBirth)

        rgGender = view.findViewById(R.id.rgProfileGender)
        tvGender = view.findViewById(R.id.tvProfileGender)
        rbMale = view.findViewById(R.id.rbProfileMale)
        rbFemale = view.findViewById(R.id.rbProfileFemale)

        tvNameError = view.findViewById(R.id.tvNameError)
        tvPhoneError = view.findViewById(R.id.tvPhoneError)
        tvSaveError = view.findViewById(R.id.tvProfileSaveError)

        layoutActions = view.findViewById(R.id.layoutProfileActions)
        btnUpdate = view.findViewById(R.id.btnUpdateProfile)
        btnCancel = view.findViewById(R.id.btnCancelProfile)
        btnLogout = view.findViewById(R.id.btnLogout)

        btnBack.setOnClickListener {
            activity?.findViewById<View>(R.id.navHome)?.performClick()
        }

        btnSettings.setOnClickListener {
            tampilkanMenuEdit()
        }

        btnUpdate.setOnClickListener {
            simpanDataPasien()
        }

        btnCancel.setOnClickListener {
            batalkanEdit()
        }

        btnLogout.setOnClickListener {
            konfirmasiLogout()
        }

        etBirth.setOnClickListener {
            if (isEditMode) {
                tampilkanDatePicker()
            }
        }

        aturKlikFoto()
        tampilkanFotoTersimpan()
        aturModeEdit(false)
        ambilDataProfil()
    }

    // MENU EDIT PROFILE
    private fun tampilkanMenuEdit() {
        if (isSaving) return

        val popup = PopupMenu(requireContext(), btnSettings)
        popup.menu.add("Edit Profile")

        popup.setOnMenuItemClickListener { item ->
            if (item.title == "Edit Profile") {
                aturModeEdit(true)
            }
            true
        }

        popup.show()
    }

    // MODE EDIT PROFILE
    private fun aturModeEdit(mode: Boolean) {
        isEditMode = mode

        etName.isEnabled = mode
        etName.isFocusable = mode
        etName.isFocusableInTouchMode = mode

        etPhone.isEnabled = mode
        etPhone.isFocusable = mode
        etPhone.isFocusableInTouchMode = mode

        // Email selalu terkunci
        etEmail.isEnabled = false
        etEmail.isFocusable = false
        etEmail.isFocusableInTouchMode = false
        etEmail.isClickable = false

        // Tanggal lahir hanya melalui DatePicker
        etBirth.isEnabled = mode
        etBirth.isFocusable = false
        etBirth.isClickable = mode

        // Gender: teks saat melihat profil, RadioButton saat edit
        tvGender.visibility = if (mode) View.GONE else View.VISIBLE
        rgGender.visibility = if (mode) View.VISIBLE else View.GONE

        rbMale.isEnabled = mode
        rbFemale.isEnabled = mode

        layoutActions.visibility =
            if (mode) View.VISIBLE else View.GONE

        btnUpdate.isEnabled = true
        btnUpdate.text = "Update Profile"
        btnCancel.isEnabled = true

        if (!mode) {
            hapusPesanError()
        }
    }

    // MEMUAT DATA PROFIL DARI FIRESTORE
    private fun ambilDataProfil() {
        val user = auth.currentUser ?: return

        db.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->

                if (!isAdded) return@addOnSuccessListener

                val namaPasien =
                    document.getString("name")
                        ?.takeIf { it.isNotBlank() }
                        ?: user.displayName
                        ?: "Nama Pasien"

                val nomorTelepon =
                    document.getString("phone") ?: ""

                val tanggalLahir =
                    document.getString("dateOfBirth") ?: ""

                val gender =
                    document.getString("gender") ?: ""

                val email =
                    user.email
                        ?: document.getString("email")
                        ?: ""

                etName.setText(namaPasien)
                etPhone.setText(nomorTelepon)
                etEmail.setText(email)
                etBirth.setText(tanggalLahir)

                when (gender) {
                    "Laki-laki" -> rbMale.isChecked = true
                    "Perempuan" -> rbFemale.isChecked = true
                    else -> rgGender.clearCheck()
                }

                tvGender.text = gender.ifBlank { "Belum diisi" }

                tvProfileName.text = namaPasien
                tvPhoto.text = ambilInisial(namaPasien)

                simpanSnapshotData()
            }
            .addOnFailureListener {
                if (!isAdded) return@addOnFailureListener

                Toast.makeText(
                    requireContext(),
                    "Gagal memuat data profil",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    // MENYIMPAN KONDISI DATA TERAKHIR
    private fun simpanSnapshotData() {
        savedName = etName.text.toString()
        savedPhone = etPhone.text.toString()
        savedBirth = etBirth.text.toString()
        savedGender = ambilGenderTerpilih()
    }

    // MEMBATALKAN EDIT
    private fun batalkanEdit() {
        if (isSaving) return

        etName.setText(savedName)
        etPhone.setText(savedPhone)
        etBirth.setText(savedBirth)

        when (savedGender) {
            "Laki-laki" -> rbMale.isChecked = true
            "Perempuan" -> rbFemale.isChecked = true
            else -> rgGender.clearCheck()
        }

        tvProfileName.text = savedName
        tvPhoto.text = ambilInisial(savedName)
        tvGender.text = savedGender.ifBlank { "Belum diisi" }

        hapusPesanError()
        aturModeEdit(false)
    }

    // MENGAMBIL GENDER YANG DIPILIH
    private fun ambilGenderTerpilih(): String {
        return when (rgGender.checkedRadioButtonId) {
            R.id.rbProfileMale -> "Laki-laki"
            R.id.rbProfileFemale -> "Perempuan"
            else -> ""
        }
    }

    // VALIDASI DAN SIMPAN DATA PROFIL
    private fun simpanDataPasien() {
        if (isSaving) return

        val user = auth.currentUser ?: return

        val nama = etName.text.toString().trim()
        val telepon = etPhone.text.toString().trim()
        val tanggalLahir = etBirth.text.toString().trim()
        val gender = ambilGenderTerpilih()

        hapusPesanError()

        if (nama.isEmpty()) {
            tampilkanError(tvNameError, "Nama tidak boleh kosong")
            etName.requestFocus()
            return
        }

        val polaTelepon = Regex("^(08[0-9]{8,11}|\\+628[0-9]{8,11})$")

        if (telepon.isEmpty()) {
            tampilkanError(
                tvPhoneError,
                "Nomor telepon tidak boleh kosong"
            )
            etPhone.requestFocus()
            return
        }

        if (!polaTelepon.matches(telepon)) {
            tampilkanError(
                tvPhoneError,
                "Gunakan nomor 08 atau +62 dengan format yang benar"
            )
            etPhone.requestFocus()
            return
        }

        isSaving = true
        btnUpdate.isEnabled = false
        btnCancel.isEnabled = false
        btnUpdate.text = "Menyimpan..."

        val dataProfil = hashMapOf(
            "name" to nama,
            "phone" to telepon,
            "dateOfBirth" to tanggalLahir,
            "gender" to gender
        )

        db.collection("users")
            .document(user.uid)
            .set(dataProfil, SetOptions.merge())
            .addOnSuccessListener {

                if (!isAdded) return@addOnSuccessListener

                tvProfileName.text = nama
                tvPhoto.text = ambilInisial(nama)
                tvGender.text = gender.ifBlank { "Belum diisi" }

                simpanSnapshotData()

                isSaving = false
                aturModeEdit(false)

                Toast.makeText(
                    requireContext(),
                    "Profil berhasil diperbarui",
                    Toast.LENGTH_LONG
                ).show()
            }
            .addOnFailureListener {

                if (!isAdded) return@addOnFailureListener

                isSaving = false
                btnUpdate.isEnabled = true
                btnCancel.isEnabled = true
                btnUpdate.text = "Update Profile"

                tampilkanError(
                    tvSaveError,
                    "Gagal menyimpan profil. Silakan coba lagi."
                )
            }
    }

    // MENAMPILKAN PESAN VALIDASI
    private fun tampilkanError(
        textView: TextView,
        pesan: String
    ) {
        textView.text = pesan
        textView.visibility = View.VISIBLE
    }

    private fun hapusPesanError() {
        tvNameError.visibility = View.GONE
        tvPhoneError.visibility = View.GONE
        tvSaveError.visibility = View.GONE

        tvNameError.text = ""
        tvPhoneError.text = ""
        tvSaveError.text = ""
    }

    // MENGAMBIL INISIAL NAMA
    private fun ambilInisial(nama: String): String {
        return nama.trim()
            .firstOrNull()
            ?.uppercase()
            ?: "N"
    }

    // DATE PICKER
    private fun tampilkanDatePicker() {
        val calendar = Calendar.getInstance()

        val dialog = DatePickerDialog(
            requireContext(),
            { _, year, month, day ->

                val tanggal = String.format(
                    "%02d/%02d/%04d",
                    day,
                    month + 1,
                    year
                )

                etBirth.setText(tanggal)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }

    // MEMBUAT FOTO PROFIL BISA DIKLIK
    private fun aturKlikFoto() {
        val photoContainer =
            tvPhoto.parent as? FrameLayout ?: return

        photoContainer.isClickable = true
        photoContainer.isFocusable = true

        photoContainer.setOnClickListener {
            pilihFotoLauncher.launch("image/*")
        }

        tvPhoto.setOnClickListener {
            pilihFotoLauncher.launch("image/*")
        }

        imageProfile?.setOnClickListener {
            pilihFotoLauncher.launch("image/*")
        }
    }

    // MEMUAT FOTO TERSIMPAN
    private fun tampilkanFotoTersimpan() {
        val user = auth.currentUser ?: return

        val fileFoto = File(
            requireContext().filesDir,
            "profile_photo_${user.uid}.jpg"
        )

        if (fileFoto.exists()) {
            val bitmap = BitmapFactory.decodeFile(
                fileFoto.absolutePath
            )

            if (bitmap != null) {
                tampilkanFoto(bitmap)
            }
        }
    }

    // MENYIMPAN FOTO KE PENYIMPANAN INTERNAL APLIKASI
    private fun simpanFotoProfil(uri: Uri) {
        try {
            val inputStream = requireContext()
                .contentResolver
                .openInputStream(uri)

            val bitmap = inputStream?.use {
                BitmapFactory.decodeStream(it)
            }

            if (bitmap == null) {
                Toast.makeText(
                    requireContext(),
                    "Foto tidak dapat dibuka",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            val user = auth.currentUser ?: return

            val fileFoto = File(
                requireContext().filesDir,
                "profile_photo_${user.uid}.jpg"
            )

            FileOutputStream(fileFoto).use { output ->
                bitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    90,
                    output
                )
            }

            tampilkanFoto(bitmap)

            Toast.makeText(
                requireContext(),
                "Foto profil berhasil diganti",
                Toast.LENGTH_SHORT
            ).show()

        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Gagal mengganti foto profil",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // MENAMPILKAN FOTO PADA LINGKARAN PROFIL
    private fun tampilkanFoto(bitmap: Bitmap) {
        val container =
            tvPhoto.parent as? FrameLayout ?: return

        if (imageProfile == null) {
            val foto = ImageView(requireContext()).apply {
                layoutParams = FrameLayout.LayoutParams(
                    dpToPx(90),
                    dpToPx(90),
                    Gravity.CENTER
                )

                scaleType = ImageView.ScaleType.CENTER_CROP

                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                }

                clipToOutline = true
                contentDescription = "Foto profil pasien"

                setOnClickListener {
                    pilihFotoLauncher.launch("image/*")
                }
            }

            imageProfile = foto
            container.addView(foto)
        }

        imageProfile?.setImageBitmap(bitmap)
        imageProfile?.visibility = View.VISIBLE
        tvPhoto.visibility = View.GONE
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    // LOGOUT
    private fun konfirmasiLogout() {
        AlertDialog.Builder(requireContext())
            .setTitle("Logout")
            .setMessage("Apakah kamu yakin ingin keluar dari akun?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Logout") { _, _ ->

                auth.signOut()

                val intent = Intent(
                    requireContext(),
                    LoginActivity::class.java
                )

                intent.flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK

                startActivity(intent)
                activity?.finish()
            }
            .show()
    }
}
