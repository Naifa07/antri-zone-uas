package com.example.mediqueue

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RiwayatReservasiFragment :
    Fragment(R.layout.fragment_riwayat_reservasi) {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var reservationListContainer: LinearLayout
    private lateinit var layoutEmptyHistory: LinearLayout
    private lateinit var tvHistoryCount: TextView
    private lateinit var btnBuatReservasi: TextView

    private val pembatalanDiproses = mutableSetOf<String>()
    private val penghapusanDiproses = mutableSetOf<String>()

    private val localeIndonesia = Locale("id", "ID")

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        reservationListContainer =
            view.findViewById(R.id.reservationListContainer)

        layoutEmptyHistory =
            view.findViewById(R.id.layoutEmptyHistory)

        tvHistoryCount =
            view.findViewById(R.id.tvHistoryCount)

        btnBuatReservasi =
            view.findViewById(R.id.btnBuatReservasi)

        // Tombol membuat reservasi baru.
        btnBuatReservasi.setOnClickListener {
            bukaDaftarDokter()
        }

        ambilRiwayatReservasi()
    }

    // =====================================================
    // NAVIGASI
    // =====================================================

    private fun bukaDaftarDokter() {

        val fragment = DaftarDokterFragment().apply {
            arguments = Bundle().apply {
                putString("mode", "reservasi")
            }
        }

        parentFragmentManager.beginTransaction()
            .replace(
                R.id.fragmentContainer,
                fragment
            )
            .addToBackStack("daftar_dokter")
            .commit()
    }

    private fun pesanLagi(
        dokter: String,
        spesialis: String
    ) {

        val bundle = Bundle().apply {
            putString("doctor_name", dokter)
            putString("doctor_specialty", spesialis)
        }

        val fragment = ReservasiFragment().apply {
            arguments = bundle
        }

        parentFragmentManager.beginTransaction()
            .replace(
                R.id.fragmentContainer,
                fragment
            )
            .addToBackStack("reservasi")
            .commit()
    }

    // =====================================================
    // AMBIL DATA RESERVASI
    // =====================================================

    private fun ambilRiwayatReservasi() {

        val user = auth.currentUser

        if (user == null) {

            reservationListContainer.removeAllViews()
            layoutEmptyHistory.visibility = View.GONE

            tampilkanError("Silakan login terlebih dahulu.")
            tvHistoryCount.text = "0 Reservasi"

            return
        }

        tampilkanLoading()

        db.collection("reservations")
            .whereEqualTo("patientId", user.uid)
            .get()
            .addOnSuccessListener { documents ->

                if (!isAdded) return@addOnSuccessListener

                reservationListContainer.removeAllViews()
                layoutEmptyHistory.visibility = View.GONE

                if (documents.isEmpty) {

                    tvHistoryCount.text = "0 Reservasi"
                    layoutEmptyHistory.visibility = View.VISIBLE

                    return@addOnSuccessListener
                }

                val daftarAktif = mutableListOf<DocumentSnapshot>()
                val daftarSelesai = mutableListOf<DocumentSnapshot>()

                for (document in documents.documents) {

                    val status =
                        document.getString("status") ?: "Dikonfirmasi"

                    val waktuJanji = ambilWaktuJanji(
                        document.getString("date") ?: "",
                        document.getString("time") ?: ""
                    )

                    val sudahLewat =
                        waktuJanji != null && waktuJanji.before(Date())

                    when {

                        status.equals("Dibatalkan", true) -> {
                            daftarSelesai.add(document)
                        }

                        status.equals("Dikonfirmasi", true) &&
                                (waktuJanji == null || !sudahLewat) -> {
                            daftarAktif.add(document)
                        }

                        status.equals("Dikonfirmasi", true) && sudahLewat -> {
                            daftarSelesai.add(document)
                        }

                        else -> {
                            daftarSelesai.add(document)
                        }
                    }
                }

                // Aktif: jadwal terdekat di urutan pertama.
                daftarAktif.sortBy { document ->

                    ambilWaktuJanji(
                        document.getString("date") ?: "",
                        document.getString("time") ?: ""
                    )?.time ?: Long.MAX_VALUE
                }

                // Selesai / Dibatalkan: jadwal terbaru di urutan pertama.
                daftarSelesai.sortByDescending { document ->

                    ambilWaktuJanji(
                        document.getString("date") ?: "",
                        document.getString("time") ?: ""
                    )?.time
                        ?: document.getTimestamp("createdAt")
                            ?.toDate()?.time
                        ?: 0L
                }

                tvHistoryCount.text =
                    "${documents.size()} Reservasi"

                // BAGIAN AKTIF

                if (daftarAktif.isNotEmpty()) {

                    tambahJudulBagian("Aktif")

                    daftarAktif.forEach { document ->

                        tampilkanKartuReservasi(
                            document = document,
                            statusTampilan = "Dikonfirmasi",
                            aktif = true
                        )
                    }
                }

                // BAGIAN SELESAI / DIBATALKAN

                if (daftarSelesai.isNotEmpty()) {

                    tambahJudulBagian("Selesai / Dibatalkan")

                    daftarSelesai.forEach { document ->

                        val statusAsli =
                            document.getString("status") ?: "Dikonfirmasi"

                        val statusTampilan = when {

                            statusAsli.equals("Dibatalkan", true) ->
                                "Dibatalkan"

                            statusAsli.equals("Dikonfirmasi", true) ->
                                "Selesai"

                            else ->
                                statusAsli
                        }

                        tampilkanKartuReservasi(
                            document = document,
                            statusTampilan = statusTampilan,
                            aktif = false
                        )
                    }
                }

            }
            .addOnFailureListener { error ->

                if (!isAdded) return@addOnFailureListener

                reservationListContainer.removeAllViews()
                layoutEmptyHistory.visibility = View.GONE

                tvHistoryCount.text = "Gagal memuat reservasi"

                tampilkanError(
                    error.message ?: "Terjadi kesalahan."
                )
            }
    }

    // =====================================================
    // LOADING
    // =====================================================

    private fun tampilkanLoading() {

        reservationListContainer.removeAllViews()
        layoutEmptyHistory.visibility = View.GONE

        val loading = ProgressBar(requireContext())

        val params = LinearLayout.LayoutParams(
            dp(40),
            dp(40)
        ).apply {
            gravity = Gravity.CENTER
            topMargin = dp(30)
            bottomMargin = dp(30)
        }

        reservationListContainer.addView(
            loading,
            params
        )
    }

    // =====================================================
    // ERROR DAN COBA LAGI
    // =====================================================

    private fun tampilkanError(pesan: String) {

        layoutEmptyHistory.visibility = View.GONE

        val teksError = buatTeks(
            "Gagal memuat riwayat reservasi.\n$pesan",
            14f,
            Color.parseColor("#64748B")
        )

        teksError.gravity = Gravity.CENTER

        reservationListContainer.addView(teksError)

        val tombolCobaLagi = buatTombol(
            "Coba Lagi",
            "#2260FF",
            Color.WHITE
        )

        tombolCobaLagi.setOnClickListener {
            ambilRiwayatReservasi()
        }

        reservationListContainer.addView(
            tombolCobaLagi,
            buatLayoutTombol()
        )
    }

    // =====================================================
    // JUDUL BAGIAN
    // =====================================================

    private fun tambahJudulBagian(judul: String) {

        val teks = buatTeks(
            judul,
            17f,
            Color.parseColor("#172B4D"),
            true
        )

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(12)
            bottomMargin = dp(10)
        }

        reservationListContainer.addView(
            teks,
            params
        )
    }

    // =====================================================
    // KARTU RESERVASI
    // =====================================================

    private fun tampilkanKartuReservasi(
        document: DocumentSnapshot,
        statusTampilan: String,
        aktif: Boolean
    ) {

        val documentId = document.id

        val dokter =
            document.getString("doctorName") ?: "-"

        val spesialis =
            document.getString("doctorSpecialty") ?: "-"

        val tanggal =
            document.getString("date") ?: "-"

        val jam =
            document.getString("time") ?: "-"

        val keluhan =
            document.getString("complaint") ?: "-"

        val nomorAntrean =
            document.getString("queueNumber") ?: "-"

        val warnaBiru = Color.parseColor("#2260FF")
        val warnaTeks = Color.parseColor("#172B4D")
        val warnaAbu = Color.parseColor("#64748B")

        val kartu = LinearLayout(requireContext()).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(16),
                dp(16),
                dp(16),
                dp(16)
            )

            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(18).toFloat()
                setStroke(
                    dp(1),
                    Color.parseColor("#E7EDF6")
                )
            }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(14)
            }
        }

        // NOMOR ANTREAN DAN INFORMASI DOKTER

        val barisAtas = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val teksNomor = TextView(requireContext()).apply {

            text = nomorAntrean
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(warnaBiru)
            gravity = Gravity.CENTER

            setPadding(
                dp(10),
                dp(12),
                dp(10),
                dp(12)
            )

            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EAF0FF"))
                cornerRadius = dp(12).toFloat()
            }

            minWidth = dp(76)
        }

        barisAtas.addView(teksNomor)

        val informasiDokter = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        informasiDokter.addView(
            buatTeks(
                dokter,
                16f,
                warnaBiru,
                true
            )
        )

        informasiDokter.addView(
            buatTeks(
                spesialis,
                13f,
                warnaAbu
            )
        )

        barisAtas.addView(
            informasiDokter,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        kartu.addView(barisAtas)

        // GARIS PEMBATAS

        val garis = View(requireContext()).apply {
            setBackgroundColor(
                Color.parseColor("#EDF1F7")
            )
        }

        kartu.addView(
            garis,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(12)
                bottomMargin = dp(8)
            }
        )

        // DETAIL RESERVASI

        kartu.addView(
            buatTeks(
                "Tanggal: $tanggal",
                14f,
                warnaTeks
            )
        )

        kartu.addView(
            buatTeks(
                "Jam konsultasi: $jam",
                14f,
                warnaTeks
            )
        )

        val teksKeluhan = buatTeks(
            "Keluhan: $keluhan",
            14f,
            warnaTeks
        ).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }

        kartu.addView(teksKeluhan)

        // WARNA STATUS

        val warnaStatus = when (statusTampilan.lowercase()) {

            "dikonfirmasi" ->
                Color.parseColor("#2260FF")

            "selesai" ->
                Color.parseColor("#16A36A")

            "dibatalkan" ->
                Color.parseColor("#64748B")

            else ->
                warnaAbu
        }

        val warnaLatarStatus = when (statusTampilan.lowercase()) {

            "dikonfirmasi" ->
                Color.parseColor("#EAF0FF")

            "selesai" ->
                Color.parseColor("#E8F8F0")

            "dibatalkan" ->
                Color.parseColor("#F1F3F5")

            else ->
                Color.parseColor("#F1F6FF")
        }

        val teksStatus = TextView(requireContext()).apply {

            text = "Status: $statusTampilan"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(warnaStatus)

            setPadding(
                dp(10),
                dp(7),
                dp(10),
                dp(7)
            )

            background = GradientDrawable().apply {
                setColor(warnaLatarStatus)
                cornerRadius = dp(10).toFloat()
            }
        }

        kartu.addView(
            teksStatus,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
        )

        // TOMBOL BATALKAN UNTUK RESERVASI AKTIF

        if (aktif) {

            // TOMBOL UBAH KELUHAN (UPDATE)

            val tombolUbah = buatTombol(
                "Ubah Keluhan",
                "#EAF0FF",
                Color.parseColor("#2260FF")
            )

            tombolUbah.setOnClickListener {
                dialogUbahKeluhan(documentId, keluhan)
            }

            kartu.addView(
                tombolUbah,
                buatLayoutTombol()
            )

            val tombolBatal = buatTombol(
                "Batalkan Reservasi",
                "#FFF0F0",
                Color.parseColor("#DC3545")
            )

            tombolBatal.setOnClickListener {

                konfirmasiPembatalan(
                    documentId = documentId,
                    nomorAntrean = nomorAntrean,
                    dokter = dokter,
                    tanggal = tanggal,
                    jam = jam
                )
            }

            kartu.addView(
                tombolBatal,
                buatLayoutTombol()
            )

        } else {

            // TOMBOL PESAN LAGI

            val tombolPesanLagi = buatTombol(
                "Pesan Lagi",
                "#2260FF",
                Color.WHITE
            )

            tombolPesanLagi.setOnClickListener {
                pesanLagi(dokter, spesialis)
            }

            kartu.addView(
                tombolPesanLagi,
                buatLayoutTombol()
            )

            // TOMBOL HAPUS (DELETE)

            val tombolHapus = buatTombol(
                "Hapus Reservasi",
                "#FFF0F0",
                Color.parseColor("#DC3545")
            )

            tombolHapus.setOnClickListener {
                konfirmasiHapus(
                    documentId = documentId,
                    nomorAntrean = nomorAntrean,
                    dokter = dokter,
                    tanggal = tanggal
                )
            }

            kartu.addView(
                tombolHapus,
                buatLayoutTombol()
            )
        }

        reservationListContainer.addView(kartu)
    }

    // =====================================================
    // KONFIRMASI PEMBATALAN
    // =====================================================

    private fun konfirmasiPembatalan(
        documentId: String,
        nomorAntrean: String,
        dokter: String,
        tanggal: String,
        jam: String
    ) {

        AlertDialog.Builder(requireContext())
            .setTitle("Batalkan Reservasi?")
            .setMessage(
                "Batalkan reservasi $nomorAntrean dengan $dokter " +
                        "pada $tanggal, $jam?"
            )
            .setNegativeButton("Kembali", null)
            .setPositiveButton("Batalkan") { _, _ ->
                batalkanReservasi(documentId)
            }
            .show()
    }

    // =====================================================
    // PEMBATALAN DENGAN TRANSAKSI FIRESTORE
    // =====================================================

    private fun batalkanReservasi(documentId: String) {

        if (!pembatalanDiproses.add(documentId)) {
            return
        }

        val reservationRef = db.collection("reservations")
            .document(documentId)

        db.runTransaction { transaction ->

            val reservationSnapshot =
                transaction.get(reservationRef)

            val status =
                reservationSnapshot.getString("status") ?: ""

            if (!status.equals("Dikonfirmasi", true)) {
                throw IllegalStateException(
                    "Reservasi ini sudah tidak aktif."
                )
            }

            val slotCounterId =
                reservationSnapshot.getString("slotCounterId")

            val guardId =
                reservationSnapshot.getString("guardId")

            val slotRef = if (!slotCounterId.isNullOrBlank()) {
                db.collection("slot_counters")
                    .document(slotCounterId)
            } else {
                null
            }

            val guardRef = if (!guardId.isNullOrBlank()) {
                db.collection("reservation_guards")
                    .document(guardId)
            } else {
                null
            }

            // BACA SEMUA DOKUMEN SEBELUM MENULIS.

            val slotSnapshot = slotRef?.let {
                transaction.get(it)
            }

            if (guardRef != null) {
                transaction.get(guardRef)
            }

            // UPDATE STATUS RESERVASI.

            transaction.update(
                reservationRef,
                "status",
                "Dibatalkan"
            )

            // KEMBALIKAN SLOT.

            if (
                slotRef != null &&
                slotSnapshot != null &&
                slotSnapshot.exists()
            ) {

                val jumlahSlot =
                    slotSnapshot.getLong("count") ?: 0L

                transaction.update(
                    slotRef,
                    "count",
                    (jumlahSlot - 1L).coerceAtLeast(0L)
                )
            }

            // NONAKTIFKAN GUARD.

            if (guardRef != null) {

                transaction.set(
                    guardRef,
                    mapOf("active" to false),
                    SetOptions.merge()
                )
            }

            // queue_counters TIDAK DIUBAH.

            null

        }.addOnSuccessListener {

            pembatalanDiproses.remove(documentId)

            if (!isAdded) return@addOnSuccessListener

            tampilkanPesan(
                "Reservasi berhasil dibatalkan"
            )

            ambilRiwayatReservasi()

        }.addOnFailureListener { error ->

            pembatalanDiproses.remove(documentId)

            if (!isAdded) return@addOnFailureListener

            tampilkanPesan(
                "Gagal membatalkan: ${error.message}"
            )
        }
    }

    // =====================================================
    // UBAH KELUHAN (UPDATE)
    // =====================================================

    private fun dialogUbahKeluhan(
        documentId: String,
        keluhanSekarang: String
    ) {

        val kolomKeluhan = EditText(requireContext()).apply {

            hint = "Tuliskan keluhan atau keperluan"

            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                    InputType.TYPE_TEXT_FLAG_CAP_SENTENCES

            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP or Gravity.START

            if (keluhanSekarang != "-") {
                setText(keluhanSekarang)
                setSelection(text.length)
            }
        }

        val pembungkus = LinearLayout(requireContext()).apply {

            setPadding(dp(20), dp(8), dp(20), 0)

            addView(
                kolomKeluhan,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Ubah Keluhan")
            .setView(pembungkus)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", null)
            .create()

        // Tombol Simpan diatur manual supaya dialog tidak menutup
        // kalau isian belum valid.
        dialog.setOnShowListener {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val keluhanBaru =
                        kolomKeluhan.text.toString().trim()

                    if (keluhanBaru.isEmpty()) {
                        kolomKeluhan.error =
                            "Keluhan tidak boleh kosong"
                        return@setOnClickListener
                    }

                    if (keluhanBaru.length > 300) {
                        kolomKeluhan.error =
                            "Maksimal 300 karakter"
                        return@setOnClickListener
                    }

                    dialog.dismiss()

                    if (keluhanBaru != keluhanSekarang) {
                        simpanKeluhan(documentId, keluhanBaru)
                    }
                }
        }

        dialog.show()
    }

    private fun simpanKeluhan(
        documentId: String,
        keluhanBaru: String
    ) {

        val reservationRef = db.collection("reservations")
            .document(documentId)

        db.runTransaction { transaction ->

            val status = transaction.get(reservationRef)
                .getString("status") ?: ""

            if (!status.equals("Dikonfirmasi", true)) {
                throw IllegalStateException(
                    "Reservasi ini sudah tidak aktif."
                )
            }

            transaction.update(
                reservationRef,
                "complaint",
                keluhanBaru
            )

            null

        }.addOnSuccessListener {

            if (!isAdded) return@addOnSuccessListener

            tampilkanPesan("Keluhan berhasil diperbarui")

            ambilRiwayatReservasi()

        }.addOnFailureListener { error ->

            if (!isAdded) return@addOnFailureListener

            tampilkanPesan(
                "Gagal memperbarui keluhan: ${error.message}"
            )
        }
    }

    // =====================================================
    // HAPUS RESERVASI (DELETE)
    // =====================================================

    private fun konfirmasiHapus(
        documentId: String,
        nomorAntrean: String,
        dokter: String,
        tanggal: String
    ) {

        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Reservasi?")
            .setMessage(
                "Reservasi $nomorAntrean dengan $dokter " +
                        "pada $tanggal akan dihapus permanen " +
                        "dan tidak bisa dikembalikan."
            )
            .setNegativeButton("Kembali", null)
            .setPositiveButton("Hapus") { _, _ ->
                hapusReservasi(documentId)
            }
            .show()
    }

    private fun hapusReservasi(documentId: String) {

        if (!penghapusanDiproses.add(documentId)) {
            return
        }

        val reservationRef = db.collection("reservations")
            .document(documentId)

        db.runTransaction { transaction ->

            val snapshot = transaction.get(reservationRef)

            val status = snapshot.getString("status") ?: ""

            val waktuJanji = ambilWaktuJanji(
                snapshot.getString("date") ?: "",
                snapshot.getString("time") ?: ""
            )

            val masihAktif =
                status.equals("Dikonfirmasi", true) &&
                        (waktuJanji == null ||
                                !waktuJanji.before(Date()))

            // Reservasi aktif memegang nomor antrean dan kuota,
            // jadi harus dibatalkan dulu sebelum boleh dihapus.
            if (masihAktif) {
                throw IllegalStateException(
                    "Batalkan reservasi ini dulu sebelum menghapus."
                )
            }

            transaction.delete(reservationRef)

            null

        }.addOnSuccessListener {

            penghapusanDiproses.remove(documentId)

            if (!isAdded) return@addOnSuccessListener

            tampilkanPesan("Reservasi berhasil dihapus")

            ambilRiwayatReservasi()

        }.addOnFailureListener { error ->

            penghapusanDiproses.remove(documentId)

            if (!isAdded) return@addOnFailureListener

            tampilkanPesan(
                "Gagal menghapus: ${error.message}"
            )
        }
    }

    // =====================================================
    // PARSING TANGGAL DAN JAM
    // =====================================================

    private fun ambilWaktuJanji(
        tanggal: String,
        jam: String
    ): Date? {

        if (
            tanggal.isBlank() ||
            tanggal == "-" ||
            jam.isBlank() ||
            jam == "-"
        ) {
            return null
        }

        return try {

            val jamBersih = jam
                .replace("WIB", "", ignoreCase = true)
                .trim()
                .replace(":", ".")

            val format = SimpleDateFormat(
                "dd MMMM yyyy HH.mm",
                localeIndonesia
            ).apply {
                isLenient = false
            }

            format.parse("$tanggal $jamBersih")

        } catch (e: Exception) {
            null
        }
    }

    // =====================================================
    // KOMPONEN BANTUAN
    // =====================================================

    private fun buatTeks(
        isi: String,
        ukuran: Float,
        warna: Int,
        tebal: Boolean = false
    ): TextView {

        return TextView(requireContext()).apply {

            text = isi
            textSize = ukuran
            setTextColor(warna)

            if (tebal) {
                setTypeface(null, Typeface.BOLD)
            }

            setPadding(
                0,
                dp(4),
                0,
                dp(4)
            )
        }
    }

    private fun buatTombol(
        isi: String,
        warnaLatar: String,
        warnaTeks: Int
    ): TextView {

        return TextView(requireContext()).apply {

            text = isi
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(warnaTeks)

            setPadding(
                dp(12),
                dp(12),
                dp(12),
                dp(12)
            )

            background = GradientDrawable().apply {
                setColor(Color.parseColor(warnaLatar))
                cornerRadius = dp(12).toFloat()
            }

            isClickable = true
            isFocusable = true
        }
    }

    private fun buatLayoutTombol(): LinearLayout.LayoutParams {

        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(12)
        }
    }

    private fun dp(nilai: Int): Int {

        return (
                nilai * resources.displayMetrics.density
                ).toInt()
    }

    private fun tampilkanPesan(pesan: String) {

        Toast.makeText(
            requireContext(),
            pesan,
            Toast.LENGTH_SHORT
        ).show()
    }
}
