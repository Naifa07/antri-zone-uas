package com.example.mediqueue

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ReservasiFragment :
    Fragment(R.layout.fragment_reservasi) {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private var isSaving = false
    private var tanggalTerpilih = ""
    private var namaDokterTerpilih = ""
    private var spesialisTerpilih = ""

    private val batasKuota = 5

    private data class DataDokter(
        val spesialis: String,
        val hari: List<Int>,
        val jam: List<String>,
        val prefix: String
    )

    private val daftarDokter = mapOf(
        "dr. Maya Pratiwi, Sp.PD" to DataDokter(
            "Penyakit Dalam",
            listOf(Calendar.MONDAY, Calendar.THURSDAY),
            listOf("08.00 WIB", "09.00 WIB", "10.00 WIB", "11.00 WIB"),
            "A"
        ),

        "dr. Hendro, Sp.D.V.E" to DataDokter(
            "Kulit dan Kelamin",
            listOf(Calendar.TUESDAY, Calendar.FRIDAY),
            listOf("13.00 WIB", "14.00 WIB", "15.00 WIB", "16.00 WIB"),
            "B"
        ),

        "dr. Dani Hartono, Sp.OG" to DataDokter(
            "Kandungan",
            listOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.FRIDAY),
            listOf("09.00 WIB", "10.00 WIB", "11.00 WIB", "12.00 WIB"),
            "C"
        ),

        "dr. Aulia Rahman, Sp.A" to DataDokter(
            "Kesehatan Anak",
            listOf(Calendar.MONDAY, Calendar.TUESDAY),
            listOf("10.00 WIB", "11.00 WIB", "12.00 WIB", "13.00 WIB"),
            "D"
        ),

        "dr. Nina Wijaya, Sp.N" to DataDokter(
            "Saraf",
            listOf(Calendar.TUESDAY, Calendar.THURSDAY),
            listOf("14.00 WIB", "15.00 WIB", "16.00 WIB", "17.00 WIB"),
            "E"
        ),

        "dr. Fikri Maulana, Sp.JP" to DataDokter(
            "Jantung dan Pembuluh Darah",
            listOf(Calendar.WEDNESDAY, Calendar.FRIDAY),
            listOf("15.00 WIB", "16.00 WIB", "17.00 WIB", "18.00 WIB"),
            "F"
        )
    )

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val tvDoctor =
            view.findViewById<TextView>(R.id.tvReservationDoctor)

        val tvSpecialty =
            view.findViewById<TextView>(R.id.tvReservationSpecialty)

        val tvInitials =
            view.findViewById<TextView>(R.id.tvReservationInitials)

        val tvDate =
            view.findViewById<TextView>(R.id.tvReservationDate)

        val spinnerTime =
            view.findViewById<Spinner>(R.id.spinnerReservationTime)

        val etComplaint =
            view.findViewById<EditText>(R.id.etReservationComplaint)

        val etName =
            view.findViewById<EditText>(R.id.etPatientName)

        val etPhone =
            view.findViewById<EditText>(R.id.etPatientPhone)

        val rgGender =
            view.findViewById<RadioGroup>(R.id.rgPatientGender)

        val btnConfirm =
            view.findViewById<Button>(R.id.btnConfirmReservation)

        // Mengambil data dokter dari halaman sebelumnya
        namaDokterTerpilih =
            arguments?.getString("doctor_name")
                .orEmpty()
                .replace(",Sp.", ", Sp.")
                .trim()

        val dataDokterTerpilih = daftarDokter[namaDokterTerpilih]

        spesialisTerpilih = dataDokterTerpilih?.spesialis
            ?: arguments?.getString("doctor_specialty").orEmpty()

        // Menampilkan nama dan spesialis dokter
        tvDoctor.text = namaDokterTerpilih.ifBlank {
            "Belum memilih dokter"
        }

        tvSpecialty.text = spesialisTerpilih.ifBlank {
            "Silakan pilih dokter terlebih dahulu"
        }

        // Mengambil inisial otomatis dari nama dokter
        val namaTanpaGelar = namaDokterTerpilih
            .substringBefore(",")
            .removePrefix("dr.")
            .trim()

        val inisial = namaTanpaGelar
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") {
                it.first().uppercase()
            }

        tvInitials.text = inisial.ifBlank { "?" }

        // Membuat background inisial berbentuk lingkaran
        tvInitials.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#EAF0FF"))
        }

        // Memeriksa dokter yang dipilih
        if (namaDokterTerpilih.isBlank() ||
            !daftarDokter.containsKey(namaDokterTerpilih)
        ) {
            btnConfirm.isEnabled = false
            aturSpinner(
                spinnerTime,
                listOf("Pilih dokter terlebih dahulu")
            )
        } else {
            btnConfirm.isEnabled = true
            aturSpinner(
                spinnerTime,
                listOf("Pilih tanggal terlebih dahulu")
            )
        }

        ambilProfilPasien(etName, etPhone)

        tvDate.setOnClickListener {
            tampilkanKalender(tvDate, spinnerTime)
        }

        btnConfirm.setOnClickListener {
            if (isSaving) return@setOnClickListener

            val nama = etName.text.toString().trim()
            val telepon = etPhone.text.toString().trim()

            val gender = when (rgGender.checkedRadioButtonId) {
                R.id.rbMale -> "Laki-laki"
                R.id.rbFemale -> "Perempuan"
                else -> ""
            }

            val keluhan = etComplaint.text.toString().trim()
            val jam = spinnerTime.selectedItem?.toString().orEmpty()

            if (namaDokterTerpilih.isBlank() ||
                spesialisTerpilih.isBlank()
            ) {
                tampilkanPesan("Silakan pilih dokter terlebih dahulu")
                return@setOnClickListener
            }

            if (nama.isBlank()) {
                etName.error = "Nama lengkap harus diisi"
                etName.requestFocus()
                return@setOnClickListener
            }

            if (telepon.isBlank() || telepon.length < 9) {
                etPhone.error = "Masukkan nomor telepon yang valid"
                etPhone.requestFocus()
                return@setOnClickListener
            }

            if (gender.isBlank()) {
                tampilkanPesan("Silakan pilih jenis kelamin")
                return@setOnClickListener
            }

            if (tanggalTerpilih.isBlank()) {
                tampilkanPesan("Silakan pilih tanggal konsultasi")
                return@setOnClickListener
            }

            if (!tanggalSesuaiJadwalDokter(
                    tanggalTerpilih,
                    namaDokterTerpilih
                )
            ) {
                tampilkanPesan("Tanggal tidak sesuai jadwal praktik dokter")
                return@setOnClickListener
            }

            if (jam.isBlank() ||
                jam.startsWith("Pilih") ||
                jam.contains("(Penuh)")
            ) {
                tampilkanPesan("Silakan pilih jam yang masih tersedia")
                return@setOnClickListener
            }

            if (keluhan.isBlank()) {
                etComplaint.error = "Keluhan tidak boleh kosong"
                etComplaint.requestFocus()
                return@setOnClickListener
            }

            simpanReservasi(
                nama,
                telepon,
                gender,
                tanggalTerpilih,
                jam,
                keluhan,
                btnConfirm
            )
        }
    }

    private fun ambilProfilPasien(
        etName: EditText,
        etPhone: EditText
    ) {
        val user = auth.currentUser ?: return

        db.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->
                if (!isAdded) return@addOnSuccessListener

                val nama = document.getString("name").orEmpty()
                val telepon = document.getString("phone").orEmpty()

                if (etName.text.isNullOrBlank()) {
                    etName.setText(nama)
                }

                if (etPhone.text.isNullOrBlank()) {
                    etPhone.setText(telepon)
                }
            }
    }

    private fun tampilkanKalender(
        tvDate: TextView,
        spinner: Spinner
    ) {
        if (namaDokterTerpilih.isBlank()) {
            tampilkanPesan("Silakan pilih dokter terlebih dahulu")
            return
        }

        val kalender = Calendar.getInstance()

        val dialog = DatePickerDialog(
            requireContext(),
            { _, tahun, bulan, hari ->

                val tanggal = Calendar.getInstance().apply {
                    set(tahun, bulan, hari, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                val format = SimpleDateFormat(
                    "dd MMMM yyyy",
                    Locale("id", "ID")
                )

                val hasil = format.format(tanggal.time)

                if (!tanggalSesuaiJadwalDokter(
                        hasil,
                        namaDokterTerpilih
                    )
                ) {
                    tampilkanPesan(
                        "Dokter tidak praktik pada tanggal tersebut"
                    )
                    return@DatePickerDialog
                }

                tanggalTerpilih = hasil
                tvDate.text = hasil
                tvDate.setTextColor(Color.parseColor("#172B4D"))

                perbaruiPilihanJam(spinner)

            },
            kalender.get(Calendar.YEAR),
            kalender.get(Calendar.MONTH),
            kalender.get(Calendar.DAY_OF_MONTH)
        )

        // Batas tanggal dimulai dari tengah malam hari ini
        val batasTanggal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        dialog.datePicker.minDate = batasTanggal.timeInMillis
        dialog.show()
    }

    private fun tanggalSesuaiJadwalDokter(
        tanggal: String,
        namaDokter: String
    ): Boolean {
        return try {
            val format = SimpleDateFormat(
                "dd MMMM yyyy",
                Locale("id", "ID")
            )

            format.isLenient = false

            val date = format.parse(tanggal) ?: return false

            val kalender = Calendar.getInstance()
            kalender.time = date

            val hari = kalender.get(Calendar.DAY_OF_WEEK)
            val dataDokter = daftarDokter[namaDokter] ?: return false

            hari in dataDokter.hari

        } catch (e: Exception) {
            false
        }
    }

    private fun perbaruiPilihanJam(spinner: Spinner) {
        val dataDokter = daftarDokter[namaDokterTerpilih]
            ?: return

        val tanggal = tanggalTerpilih

        val tanggalObj = SimpleDateFormat(
            "dd MMMM yyyy",
            Locale("id", "ID")
        ).parse(tanggal) ?: return

        val sekarang = Calendar.getInstance()

        val tanggalDipilih = Calendar.getInstance().apply {
            time = tanggalObj
        }

        val daftarJam = dataDokter.jam

        val jamYangDitampilkan = daftarJam.filter { jam ->
            if (!isHariIni(tanggalDipilih, sekarang)) {
                true
            } else {
                val jamAngka = jam.substringBefore(" ").split(".")
                val jamPraktik = jamAngka[0].toInt()
                val menitPraktik = jamAngka[1].toInt()

                val waktuPraktik = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, jamPraktik)
                    set(Calendar.MINUTE, menitPraktik)
                    set(Calendar.SECOND, 0)
                }

                waktuPraktik.after(sekarang)
            }
        }

        if (jamYangDitampilkan.isEmpty()) {
            aturSpinner(
                spinner,
                listOf("Tidak ada jam tersisa hari ini")
            )
            return
        }

        aturSpinner(
            spinner,
            listOf("Memuat kuota...")
        )

        val kuotaPerJam = mutableMapOf<String, Int>()
        var jumlahSelesai = 0
        var terjadiKesalahan = false

        fun periksaHasil() {
            jumlahSelesai++

            if (jumlahSelesai != jamYangDitampilkan.size) {
                return
            }

            if (!isAdded || view == null || tanggalTerpilih != tanggal) {
                return
            }

            if (terjadiKesalahan) {
                aturSpinner(
                    spinner,
                    listOf("Gagal memuat kuota. Coba pilih tanggal lagi")
                )

                tampilkanPesan(
                    "Gagal mengambil informasi kuota. Periksa koneksi internet."
                )
                return
            }

            val daftarTerbaru = jamYangDitampilkan.map { jam ->
                val jumlahTerpakai = kuotaPerJam[jam] ?: 0

                if (jumlahTerpakai >= batasKuota) {
                    "$jam (Penuh)"
                } else {
                    jam
                }
            }

            aturSpinner(
                spinner,
                listOf("Pilih jam konsultasi") + daftarTerbaru
            )
        }

        jamYangDitampilkan.forEach { jam ->
            val id = buatId("$namaDokterTerpilih|$tanggal|$jam")

            db.collection("slot_counters")
                .document(id)
                .get()
                .addOnSuccessListener { document ->
                    kuotaPerJam[jam] =
                        document.getLong("count")?.toInt() ?: 0

                    periksaHasil()
                }
                .addOnFailureListener {
                    terjadiKesalahan = true
                    periksaHasil()
                }
        }
    }

    private fun isHariIni(
        tanggal: Calendar,
        sekarang: Calendar
    ): Boolean {
        return tanggal.get(Calendar.YEAR) == sekarang.get(Calendar.YEAR) &&
                tanggal.get(Calendar.DAY_OF_YEAR) ==
                sekarang.get(Calendar.DAY_OF_YEAR)
    }

    private fun aturSpinner(
        spinner: Spinner,
        daftar: List<String>
    ) {
        val adapter = object : ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_spinner_item,
            daftar
        ) {
            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                return super.getView(
                    position,
                    convertView,
                    parent
                ).apply {
                    (this as TextView).apply {
                        setTextColor(Color.parseColor("#172B4D"))
                        textSize = 14f
                        gravity = Gravity.CENTER_VERTICAL
                    }
                }
            }

            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                return super.getDropDownView(
                    position,
                    convertView,
                    parent
                ).apply {
                    (this as TextView).apply {
                        setTextColor(Color.parseColor("#172B4D"))
                        textSize = 14f
                        setBackgroundColor(Color.WHITE)

                        val padding =
                            (12 * resources.displayMetrics.density).toInt()

                        setPadding(padding, padding, padding, padding)
                    }
                }
            }
        }

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinner.adapter = adapter
        spinner.setPopupBackgroundDrawable(ColorDrawable(Color.WHITE))
        spinner.setSelection(0)
    }

    private fun simpanReservasi(
        nama: String,
        telepon: String,
        gender: String,
        tanggal: String,
        jam: String,
        keluhan: String,
        tombol: Button
    ) {
        val user = auth.currentUser

        if (user == null) {
            tampilkanPesan("Silakan login terlebih dahulu")
            return
        }

        val dataDokter = daftarDokter[namaDokterTerpilih] ?: return

        isSaving = true
        tombol.isEnabled = false
        tombol.text = "Menyimpan..."

        val reservationRef =
            db.collection("reservations").document()

        val slotId = buatId(
            "$namaDokterTerpilih|$tanggal|$jam"
        )

        val counterId = buatId(
            "$namaDokterTerpilih|$tanggal"
        )

        val guardId = buatId(
            "${user.uid}|$namaDokterTerpilih|$tanggal"
        )

        val slotRef = db.collection("slot_counters").document(slotId)
        val counterRef = db.collection("queue_counters").document(counterId)
        val guardRef = db.collection("reservation_guards").document(guardId)

        db.runTransaction { transaction ->

            val guard = transaction.get(guardRef)
            val slot = transaction.get(slotRef)
            val counter = transaction.get(counterRef)

            if (guard.getBoolean("active") == true) {
                throw IllegalStateException(
                    "Kamu sudah memiliki reservasi aktif dengan dokter ini pada tanggal tersebut."
                )
            }

            val jumlahTerpakai = slot.getLong("count") ?: 0L

            if (jumlahTerpakai >= batasKuota) {
                throw IllegalStateException(
                    "Maaf, kuota jam tersebut sudah penuh."
                )
            }

            val nomorBerikutnya =
                (counter.getLong("count") ?: 0L) + 1L

            val nomorAntrean =
                "${dataDokter.prefix}-${nomorBerikutnya.toString().padStart(3, '0')}"

            val dataReservasi = hashMapOf<String, Any>(
                "patientId" to user.uid,
                "patientName" to nama,
                "patientPhone" to telepon,
                "patientGender" to gender,
                "doctorName" to namaDokterTerpilih,
                "doctorSpecialty" to spesialisTerpilih,
                "date" to tanggal,
                "time" to jam,
                "complaint" to keluhan,
                "status" to "Dikonfirmasi",
                "queueNumber" to nomorAntrean,
                "createdAt" to FieldValue.serverTimestamp(),
                "slotCounterId" to slotId,
                "guardId" to guardId,
                "queueCounterId" to counterId
            )

            transaction.set(reservationRef, dataReservasi)

            transaction.set(
                slotRef,
                mapOf(
                    "count" to jumlahTerpakai + 1L,
                    "doctorName" to namaDokterTerpilih,
                    "date" to tanggal,
                    "time" to jam
                ),
                SetOptions.merge()
            )

            transaction.set(
                counterRef,
                mapOf(
                    "count" to nomorBerikutnya,
                    "doctorName" to namaDokterTerpilih,
                    "date" to tanggal
                ),
                SetOptions.merge()
            )

            transaction.set(
                guardRef,
                mapOf(
                    "active" to true,
                    "patientId" to user.uid,
                    "reservationId" to reservationRef.id
                ),
                SetOptions.merge()
            )

            nomorAntrean

        }.addOnSuccessListener { nomorAntrean ->

            if (!isAdded) return@addOnSuccessListener

            isSaving = false
            tombol.isEnabled = false
            tombol.text = "Reservasi Tersimpan"

            tampilkanPesan(
                "Reservasi berhasil! Nomor antrean: $nomorAntrean"
            )

        }.addOnFailureListener { error ->

            if (!isAdded) return@addOnFailureListener

            isSaving = false
            tombol.isEnabled = true
            tombol.text = "Konfirmasi Reservasi"

            val pesan = when {
                error.message?.contains("kuota", true) == true ->
                    "Kuota jam tersebut sudah penuh. Silakan pilih jam lain."

                error.message?.contains("reservasi aktif", true) == true ->
                    "Kamu sudah memiliki reservasi aktif dengan dokter ini pada tanggal tersebut."

                else ->
                    "Gagal menyimpan reservasi. Silakan coba kembali."
            }

            tampilkanPesan(pesan)
        }
    }

    private fun buatId(teks: String): String {
        val bytes = MessageDigest
            .getInstance("SHA-256")
            .digest(teks.toByteArray())

        return bytes.joinToString("") {
            "%02x".format(it)
        }
    }

    private fun tampilkanPesan(pesan: String) {
        Toast.makeText(
            requireContext(),
            pesan,
            Toast.LENGTH_LONG
        ).show()
    }
}
