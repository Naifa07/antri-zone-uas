package com.example.mediqueue

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class ItemNotifikasi(
    val pesan: String,
    val waktu: Long,
    val aktif: Boolean = false
)

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var bannerViewPager: ViewPager2
    private lateinit var dots: Array<TextView>

    private var reservationListener: ListenerRegistration? = null
    private var lastNotificationKey: String? = null
    private var reservationDocuments: List<DocumentSnapshot> = emptyList()

    private val sliderHandler = Handler(Looper.getMainLooper())

    private val sliderRunnable = object : Runnable {
        override fun run() {
            if (!isAdded || !::bannerViewPager.isInitialized) return

            val jumlahBanner = bannerViewPager.adapter?.itemCount ?: 0

            if (jumlahBanner > 1) {
                val halamanBerikutnya =
                    (bannerViewPager.currentItem + 1) % jumlahBanner

                bannerViewPager.setCurrentItem(halamanBerikutnya, true)
                sliderHandler.postDelayed(this, 3000)
            }
        }
    }

    private val pageChangeCallback =
        object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateDots(position)
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

// AMBIL DATA NAMA PASIEN
        val tvGreeting =
            view.findViewById<TextView>(R.id.tvGreeting)

        val tvPatientName =
            view.findViewById<TextView>(R.id.tvPatientName)

        val tvPatientPhoto =
            view.findViewById<TextView>(R.id.tvPatientPhoto)

        val currentUser = auth.currentUser

        if (currentUser != null) {
            db.collection("users")
                .document(currentUser.uid)
                .get()
                .addOnSuccessListener { document ->
                    if (!isAdded) return@addOnSuccessListener

                    val nama = document.getString("name")
                        ?.takeIf { it.isNotBlank() }
                        ?: "Pasien"

                    tvGreeting.text = "Halo, $nama"
                    tvPatientName.text = "Semoga lekas sehat"

                    // PERBARUI INISIAL FOTO PROFIL
                    tvPatientPhoto.text = nama.trim()
                        .firstOrNull()
                        ?.uppercase()
                        ?: "N"
                }
                .addOnFailureListener {
                    if (!isAdded) return@addOnFailureListener

                    tvGreeting.text = "Halo, Pasien!"
                    tvPatientName.text = "Semoga lekas sehat"
                    tvPatientPhoto.text = "N"
                }
        }


        // MUAT FOTO PROFIL
        muatFotoProfilLokal()

        // BANNER
        bannerViewPager =
            view.findViewById(R.id.bannerViewPager)

        bannerViewPager.adapter = BannerAdapter()

        dots = arrayOf(
            view.findViewById(R.id.dot1),
            view.findViewById(R.id.dot2),
            view.findViewById(R.id.dot3)
        )

        bannerViewPager.registerOnPageChangeCallback(pageChangeCallback)
        updateDots(0)

        // DAFTAR DOKTER
        val btnDoctors =
            view.findViewById<LinearLayout>(R.id.btnDoctors)

        btnDoctors.setOnClickListener {
            bukaDaftarDokter()
        }

        // JADWAL DOKTER
        val btnSchedule =
            view.findViewById<LinearLayout>(R.id.btnSchedule)

        btnSchedule.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(
                    R.id.fragmentContainer,
                    JadwalDokterFragment()
                )
                .addToBackStack("jadwal_dokter")
                .commit()
        }

        // RESERVASI ANTREAN
        val btnReservation =
            view.findViewById<LinearLayout>(R.id.btnReservation)

        btnReservation.setOnClickListener {
            bukaDaftarDokter(mode = "reservasi")
        }

        // RIWAYAT RESERVASI
        val btnHistory =
            view.findViewById<LinearLayout>(R.id.btnHistory)

        btnHistory.setOnClickListener {
            bukaRiwayatReservasi()
        }

        val tvSeeStatus = view.findViewById<TextView>(R.id.tvSeeStatus)

        tvSeeStatus.setOnClickListener {
            bukaRiwayatReservasi()
        }

        // TOMBOL RESERVASI PADA KARTU KOSONG
        val btnEmptyQueue =
            view.findViewById<Button>(R.id.btnEmptyQueue)

        btnEmptyQueue.setOnClickListener {
            bukaDaftarDokter(mode = "reservasi")
        }

        // KARTU ANTREAN AKTIF -> BUKA RIWAYAT
        val cardActiveQueue =
            view.findViewById<LinearLayout>(R.id.cardActiveQueue)

        cardActiveQueue.setOnClickListener {
            val layoutQueueDetails =
                view.findViewById<LinearLayout>(R.id.layoutQueueDetails)

            if (layoutQueueDetails.visibility == View.VISIBLE) {
                btnHistory.performClick()
            }
        }

        // TOMBOL NOTIFIKASI
        val btnNotification =
            view.findViewById<ImageButton>(R.id.btnNotification)

        btnNotification.setOnClickListener {
            tampilkanNotifikasiAntrean()
        }

        // PANTAU PERUBAHAN STATUS RESERVASI
        pantauStatusAntrean()

    }

    // ==========================================
    // FOTO PROFIL HOME
    // ==========================================

    private fun muatFotoProfilLokal() {
        val user = auth.currentUser ?: return

        val fileFoto = File(
            requireContext().filesDir,
            "profile_photo_${user.uid}.jpg"
        )

        if (!fileFoto.exists()) return

        try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            BitmapFactory.decodeFile(
                fileFoto.absolutePath,
                options
            )

            options.inSampleSize = hitungUkuranSampel(
                options.outWidth,
                options.outHeight
            )

            options.inJustDecodeBounds = false

            val bitmap = BitmapFactory.decodeFile(
                fileFoto.absolutePath,
                options
            )

            if (bitmap != null) {
                tampilkanFotoDiHome(bitmap)
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun tampilkanFotoDiHome(bitmap: Bitmap) {
        val root = view ?: return

        val fotoLama =
            root.findViewById<View>(R.id.tvPatientPhoto)
                ?: return

        val fotoBaru: ImageView

        if (fotoLama is ImageView) {
            fotoBaru = fotoLama
        } else {
            val parent = fotoLama.parent as? ViewGroup ?: return
            val posisi = parent.indexOfChild(fotoLama)
            val params = fotoLama.layoutParams

            fotoBaru = ImageView(requireContext()).apply {
                id = R.id.tvPatientPhoto
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundResource(R.drawable.bg_profile_circle)
                clipToOutline = true
                contentDescription = "Foto profil pasien"
            }

            parent.removeViewAt(posisi)
            parent.addView(fotoBaru, posisi, params)
        }

        fotoBaru.setImageBitmap(bitmap)
    }

    private fun hitungUkuranSampel(
        lebar: Int,
        tinggi: Int
    ): Int {
        var ukuranSampel = 1

        if (lebar <= 0 || tinggi <= 0) return ukuranSampel

        if (tinggi > 512 || lebar > 512) {
            val setengahTinggi = tinggi / 2
            val setengahLebar = lebar / 2

            while (
                setengahTinggi / ukuranSampel >= 512 &&
                setengahLebar / ukuranSampel >= 512
            ) {
                ukuranSampel *= 2
            }
        }

        return ukuranSampel
    }

    // ==========================================
    // PANTAU STATUS RESERVASI
    // ==========================================

    private fun pantauStatusAntrean() {
        val user = auth.currentUser ?: return

        reservationListener?.remove()

        reservationListener = db.collection("reservations")
            .whereEqualTo("patientId", user.uid)
            .addSnapshotListener { snapshots, error ->

                if (!isAdded) return@addSnapshotListener

                if (error != null) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal memantau status antrean",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@addSnapshotListener
                }

                val dokumen = snapshots?.documents ?: emptyList()
                reservationDocuments = dokumen

                val dokumenTerbaru = dokumen.maxByOrNull {
                    it.getTimestamp("createdAt")
                        ?.toDate()?.time ?: 0L
                }

                perbaruiKartuAntrean(dokumen)
                perbaruiIndikatorNotifikasi(dokumen)

                // TOAST SAAT STATUS BERUBAH
                if (dokumenTerbaru != null) {
                    val status =
                        dokumenTerbaru.getString("status") ?: "Menunggu"

                    val key = "${dokumenTerbaru.id}|$status"
                    val previousKey = lastNotificationKey

                    if (
                        previousKey != null &&
                        previousKey.substringBefore("|") == dokumenTerbaru.id &&
                        previousKey != key
                    ) {
                        Toast.makeText(
                            requireContext(),
                            "Status antrean diperbarui: $status",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    lastNotificationKey = key
                }
            }
    }

    // ==========================================
    // STATUS DAN WAKTU RESERVASI
    // ==========================================

    private fun statusReservasi(document: DocumentSnapshot): String {
        return (document.getString("status") ?: "Menunggu")
            .trim()
            .lowercase(Locale.ROOT)
    }

    private fun isReservasiAktif(document: DocumentSnapshot): Boolean {
        return statusReservasi(document) in listOf(
            "menunggu",
            "dikonfirmasi"
        )
    }

    private fun waktuReservasi(document: DocumentSnapshot): Long? {
        val tanggal = document.getString("date") ?: return null
        val jam = document.getString("time") ?: return null

        return try {
            val formatTanggal = SimpleDateFormat(
                "dd MMM yyyy",
                Locale("id", "ID")
            ).apply {
                isLenient = false
            }

            val formatJam = SimpleDateFormat(
                "HH.mm",
                Locale("id", "ID")
            ).apply {
                isLenient = false
            }

            val date = formatTanggal.parse(tanggal) ?: return null
            val time = formatJam.parse(jam) ?: return null

            val kalenderTanggal = Calendar.getInstance().apply {
                this.time = date
            }

            val kalenderJam = Calendar.getInstance().apply {
                this.time = time
            }

            kalenderTanggal.set(
                Calendar.HOUR_OF_DAY,
                kalenderJam.get(Calendar.HOUR_OF_DAY)
            )
            kalenderTanggal.set(
                Calendar.MINUTE,
                kalenderJam.get(Calendar.MINUTE)
            )
            kalenderTanggal.set(Calendar.SECOND, 0)
            kalenderTanggal.set(Calendar.MILLISECOND, 0)

            kalenderTanggal.timeInMillis

        } catch (e: Exception) {
            null
        }
    }

    private fun waktuPerubahan(document: DocumentSnapshot): Long {
        return document.getTimestamp("updatedAt")?.toDate()?.time
            ?: document.getTimestamp("cancelledAt")?.toDate()?.time
            ?: document.getTimestamp("createdAt")?.toDate()?.time
            ?: 0L
    }

    // ==========================================
    // KARTU ANTREAN AKTIF
    // ==========================================

    private fun perbaruiKartuAntrean(
        dokumen: List<DocumentSnapshot>
    ) {
        val root = view ?: return

        val kartu =
            root.findViewById<LinearLayout>(R.id.cardActiveQueue)
                ?: return

        val layoutEmpty =
            root.findViewById<LinearLayout>(R.id.layoutEmptyQueue)

        val layoutDetails =
            root.findViewById<LinearLayout>(R.id.layoutQueueDetails)

        val sekarang = System.currentTimeMillis()

        val antreanAktif = dokumen
            .filter { isReservasiAktif(it) }
            .filter {
                !it.getString("queueNumber").isNullOrEmpty()
            }
            .minByOrNull {
                val waktu = waktuReservasi(it)
                if (waktu != null && waktu >= sekarang) {
                    waktu
                } else {
                    Long.MAX_VALUE
                }
            } ?: dokumen
            .filter { isReservasiAktif(it) }
            .filter {
                !it.getString("queueNumber").isNullOrEmpty()
            }
            .maxByOrNull {
                it.getTimestamp("createdAt")?.toDate()?.time ?: 0L
            }

        if (antreanAktif == null) {
            layoutEmpty.visibility = View.VISIBLE
            layoutDetails.visibility = View.GONE

            kartu.isClickable = false
            kartu.isFocusable = false

            return
        }

        layoutEmpty.visibility = View.GONE
        layoutDetails.visibility = View.VISIBLE

        kartu.isClickable = true
        kartu.isFocusable = true

        root.findViewById<TextView>(R.id.tvActiveQueueNumber).text =
            antreanAktif.getString("queueNumber") ?: "-"

        root.findViewById<TextView>(R.id.tvActiveQueueDoctor).text =
            antreanAktif.getString("doctorName") ?: "-"

        val tanggal = antreanAktif.getString("date") ?: "-"
        val jam = antreanAktif.getString("time") ?: "-"

        root.findViewById<TextView>(R.id.tvActiveQueueInfo).text =
            "$tanggal • $jam"

        root.findViewById<TextView>(R.id.tvActiveQueueStatus).text =
            antreanAktif.getString("status") ?: "Menunggu"
    }

    // ==========================================
    // MEMBENTUK DAFTAR NOTIFIKASI
    // ==========================================

    private fun buatDaftarNotifikasi(
        dokumen: List<DocumentSnapshot>
    ): List<ItemNotifikasi> {

        val daftar = mutableListOf<ItemNotifikasi>()
        val sekarang = System.currentTimeMillis()

        val kalenderHariIni = Calendar.getInstance().apply {
            timeInMillis = sekarang
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val awalHariIni = kalenderHariIni.timeInMillis

        val awalBesok = Calendar.getInstance().apply {
            timeInMillis = awalHariIni
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

        val awalLusa = Calendar.getInstance().apply {
            timeInMillis = awalBesok
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

        dokumen.forEach { document ->

            val dokter = document.getString("doctorName") ?: "dokter"
            val nomor = document.getString("queueNumber") ?: "-"
            val tanggal = document.getString("date") ?: "-"
            val jam = document.getString("time") ?: "-"
            val status = statusReservasi(document)
            val waktuJanji = waktuReservasi(document)
            val waktuStatus = waktuPerubahan(document)

            when (status) {
                "menunggu" -> {
                    daftar.add(
                        ItemNotifikasi(
                            pesan = "Reservasi $nomor dengan $dokter pada $tanggal pukul $jam sudah tercatat.",
                            waktu = waktuStatus,
                            aktif = true
                        )
                    )
                }

                "dikonfirmasi" -> {
                    daftar.add(
                        ItemNotifikasi(
                            pesan = "Antrean $nomor dengan $dokter, $tanggal $jam sudah terkonfirmasi.",
                            waktu = waktuStatus,
                            aktif = true
                        )
                    )
                }

                "dibatalkan", "batal" -> {
                    daftar.add(
                        ItemNotifikasi(
                            pesan = "Reservasi $nomor sudah dibatalkan.",
                            waktu = waktuStatus
                        )
                    )
                }

                "selesai", "completed" -> {
                    daftar.add(
                        ItemNotifikasi(
                            pesan = "Check up dengan $dokter sudah selesai.",
                            waktu = waktuStatus
                        )
                    )
                }
            }

            // PENGINGAT H-1 DAN HARI-H UNTUK RESERVASI AKTIF
            if (
                isReservasiAktif(document) &&
                waktuJanji != null &&
                waktuJanji >= awalHariIni
            ) {
                val awalHariJanji = Calendar.getInstance().apply {
                    timeInMillis = waktuJanji
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                if (awalHariJanji == awalBesok) {
                    daftar.add(
                        ItemNotifikasi(
                            pesan = "Besok jadwal check up kamu dengan $dokter pukul $jam.",
                            waktu = awalBesok - 1L,
                            aktif = true
                        )
                    )
                }

                if (
                    awalHariJanji == awalHariIni &&
                    waktuJanji >= sekarang
                ) {
                    daftar.add(
                        ItemNotifikasi(
                            pesan = "Hari ini jadwal check up kamu dengan $dokter pukul $jam. Datang 30 menit lebih awal ya.",
                            waktu = awalHariIni,
                            aktif = true
                        )
                    )
                }
            }
        }

        // RESERVASI AKTIF TERDEKAT DITEMPATKAN DI ATAS
        val reservasiAktifTerdekat = dokumen
            .filter { isReservasiAktif(it) }
            .filter { waktuReservasi(it) != null }
            .filter { (waktuReservasi(it) ?: 0L) >= sekarang }
            .minByOrNull { waktuReservasi(it) ?: Long.MAX_VALUE }

        val nomorAktif = reservasiAktifTerdekat
            ?.getString("queueNumber")

        return daftar
            .distinctBy { it.pesan }
            .sortedWith(
                compareByDescending<ItemNotifikasi> {
                    it.aktif && nomorAktif != null &&
                            it.pesan.contains(nomorAktif)
                }.thenByDescending { it.waktu }
            )
            .take(5)
    }

    // ==========================================
    // TITIK MERAH NOTIFIKASI
    // ==========================================

    private fun perbaruiIndikatorNotifikasi(
        dokumen: List<DocumentSnapshot>
    ) {
        val root = view ?: return

        val titikMerah =
            root.findViewById<View>(R.id.viewNotifDot) ?: return

        val preferences = requireContext().getSharedPreferences(
            "antrizone_notification",
            android.content.Context.MODE_PRIVATE
        )

        val terakhirDibuka =
            preferences.getLong("lastSeenNotif", 0L)

        val adaNotifikasiBaru = buatDaftarNotifikasi(dokumen)
            .any { it.waktu > terakhirDibuka }

        titikMerah.visibility =
            if (adaNotifikasiBaru) View.VISIBLE else View.GONE
    }

    // ==========================================
    // DIALOG NOTIFIKASI
    // ==========================================


    private fun tampilkanNotifikasiAntrean() {
        if (!isAdded) return

        val preferences = requireContext().getSharedPreferences(
            "antrizone_notification",
            android.content.Context.MODE_PRIVATE
        )

        // SIMPAN WAKTU SAAT NOTIFIKASI DIBUKA
        preferences.edit()
            .putLong("lastSeenNotif", System.currentTimeMillis())
            .apply()

        view?.findViewById<View>(R.id.viewNotifDot)?.visibility =
            View.GONE

        val daftarNotifikasi =
            buatDaftarNotifikasi(reservationDocuments)

        if (daftarNotifikasi.isEmpty()) {
            AlertDialog.Builder(requireContext())
                .setTitle("Notifikasi Antri Zone")
                .setMessage(
                    "Belum ada notifikasi. Buat reservasi untuk mulai antre."
                )
                .setPositiveButton("Tutup", null)
                .show()

            return
        }

        // UKURAN DALAM DP
        fun dp(value: Int): Int {
            return (value * resources.displayMetrics.density).toInt()
        }

        // CONTAINER UTAMA
        val container = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }

        // DAFTAR NOTIFIKASI
        daftarNotifikasi.forEach { item ->

            val kartu = android.widget.LinearLayout(requireContext()).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))

                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(android.graphics.Color.rgb(245, 248, 255))
                    cornerRadius = dp(14).toFloat()
                    setStroke(
                        dp(1),
                        android.graphics.Color.rgb(225, 233, 245)
                    )
                }

                isClickable = true
                isFocusable = true
            }

            // LABEL AKTIF
            if (item.aktif) {
                val labelAktif = android.widget.TextView(requireContext()).apply {
                    text = "●  AKTIF"
                    textSize = 11f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setTextColor(android.graphics.Color.rgb(34, 96, 255))
                }

                kartu.addView(
                    labelAktif,
                    android.widget.LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }

            // ISI NOTIFIKASI
            val isiNotifikasi = android.widget.TextView(requireContext()).apply {
                text = item.pesan
                textSize = 14f
                setTextColor(android.graphics.Color.rgb(45, 55, 72))
                setLineSpacing(dp(4).toFloat(), 1f)

                if (item.aktif) {
                    setPadding(0, dp(8), 0, 0)
                }
            }

            kartu.addView(
                isiNotifikasi,
                android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            // JARAK ANTAR KARTU
            val params = android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }

            container.addView(kartu, params)
        }


    // SCROLL JIKA NOTIFIKASI BANYAK
        val scrollView = android.widget.ScrollView(requireContext()).apply {
            isFillViewport = false

            addView(
                container,
                android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }


        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Notifikasi Antri Zone")
            .setView(scrollView)
            .setPositiveButton("Tutup", null)
            .create()

        // KLIK NOTIFIKASI MEMBUKA RIWAYAT RESERVASI
        for (i in 0 until container.childCount) {
            container.getChildAt(i).setOnClickListener {
                dialog.dismiss()
                bukaRiwayatReservasi()
            }
        }

        dialog.show()
    }


    // ==========================================
    // NAVIGASI
    // ==========================================

    private fun bukaRiwayatReservasi() {
        parentFragmentManager.beginTransaction()
            .replace(
                R.id.fragmentContainer,
                RiwayatReservasiFragment()
            )
            .addToBackStack("riwayat_reservasi")
            .commit()
    }

    private fun bukaDaftarDokter(mode: String = "konsultasi") {
        val fragment = DaftarDokterFragment().apply {
            arguments = Bundle().apply {
                putString("mode", mode)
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

    // ==========================================
    // INDIKATOR BANNER
    // ==========================================

    private fun updateDots(position: Int) {
        dots.forEachIndexed { index, dot ->
            if (index == position) {
                dot.setBackgroundResource(
                    R.drawable.bg_banner_dot_active
                )
            } else {
                dot.setBackgroundResource(
                    R.drawable.bg_banner_dot_inactive
                )
            }
        }
    }

    // ==========================================
    // LIFECYCLE
    // ==========================================

    override fun onResume() {
        super.onResume()

        if (isAdded && view != null) {
            muatFotoProfilLokal()
            perbaruiIndikatorNotifikasi(reservationDocuments)
        }

        sliderHandler.removeCallbacks(sliderRunnable)
        sliderHandler.postDelayed(sliderRunnable, 3000)
    }

    override fun onPause() {
        super.onPause()
        sliderHandler.removeCallbacks(sliderRunnable)
    }

    override fun onDestroyView() {
        if (::bannerViewPager.isInitialized) {
            bannerViewPager.unregisterOnPageChangeCallback(
                pageChangeCallback
            )
        }

        reservationListener?.remove()
        reservationListener = null

        reservationDocuments = emptyList()
        lastNotificationKey = null

        sliderHandler.removeCallbacks(sliderRunnable)

        super.onDestroyView()
    }
}