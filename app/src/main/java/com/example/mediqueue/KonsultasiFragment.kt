package com.example.mediqueue

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import java.io.File
import java.util.Locale

class KonsultasiFragment :
    Fragment(R.layout.fragment_konsultasi) {

    private lateinit var chatContainer: LinearLayout
    private lateinit var scrollChat: ScrollView
    private lateinit var etChatMessage: EditText
    private lateinit var tvConsultationTimer: TextView
    private lateinit var btnSendMessage: TextView
    private lateinit var btnSendPhoto: TextView

    private var timerKonsultasi: CountDownTimer? = null

    private var timerSudahDimulai = false
    private var sesiSudahBerakhir = false
    private var sudahMengirimPesan = false

    private val durasiKonsultasi = 20 * 60 * 1000L

    private var namaDokter = ""
    private var spesialisDokter = ""
    private var inisialDokter = ""

    private val pilihFoto =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri: Uri? ->

            if (uri != null && isAdded && !sesiSudahBerakhir) {
                mulaiTimerJikaBelum()
                tambahFotoPasien(uri)
                sudahMengirimPesan = true
                jadwalkanBalasan(
                    "Foto sudah diterima dalam simulasi ini. Untuk pemeriksaan lebih lanjut, silakan buat reservasi."
                )
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        chatContainer =
            view.findViewById(R.id.chatContainer)

        scrollChat =
            view.findViewById(R.id.scrollChat)

        etChatMessage =
            view.findViewById(R.id.etChatMessage)

        tvConsultationTimer =
            view.findViewById(R.id.tvConsultationTimer)

        btnSendMessage =
            view.findViewById(R.id.btnSendMessage)

        btnSendPhoto =
            view.findViewById(R.id.btnSendPhoto)

        val btnBackConsultation =
            view.findViewById<TextView>(
                R.id.btnBackConsultation
            )

        tampilkanInformasiDokter(view)
        muatFotoProfilPasien(view)

        // TIMER BELUM DIMULAI
        tvConsultationTimer.text =
            "Konsultasi belum dimulai"

        // PESAN PEMBUKA DINAMIS
        chatContainer.removeAllViews()

        tambahPesanDokter(
            "Halo, saya $namaDokter, dokter spesialis $spesialisDokter. " +
                    "Silakan sampaikan pertanyaan atau keluhan Anda. " +
                    "Perlu diketahui, ini merupakan simulasi konsultasi."
        )

        btnBackConsultation.setOnClickListener {
            konfirmasiKeluar()
        }

        // TOMBOL KIRIM PESAN
        btnSendMessage.setOnClickListener {

            if (sesiSudahBerakhir) return@setOnClickListener

            val pesan = etChatMessage.text.toString().trim()

            if (pesan.isEmpty()) {
                tampilkanPesan("Pesan tidak boleh kosong")
                return@setOnClickListener
            }

            mulaiTimerJikaBelum()

            tambahPesanPasien(pesan)

            sudahMengirimPesan = true
            etChatMessage.text.clear()

            val balasan = tentukanBalasan(pesan)

            jadwalkanBalasan(balasan)
        }

        // TOMBOL KIRIM FOTO
        btnSendPhoto.setOnClickListener {

            if (sesiSudahBerakhir) return@setOnClickListener

            pilihFoto.launch("image/*")
        }

        // TOMBOL KEMBALI ANDROID
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    konfirmasiKeluar()
                }
            }
        )
    }

    // =====================================================
    // INFORMASI DOKTER DAN INISIAL DINAMIS
    // =====================================================

    private fun tampilkanInformasiDokter(view: View) {

        val tvDoctorName =
            view.findViewById<TextView>(R.id.tvDoctorName)

        val tvDoctorSpecialist =
            view.findViewById<TextView>(R.id.tvDoctorSpecialist)

        val tvDoctorInitial =
            view.findViewById<TextView>(R.id.tvDoctorInitial)

        namaDokter =
            arguments?.getString("doctor_name") ?: "Dokter"

        spesialisDokter =
            arguments?.getString("doctor_specialty") ?: "Umum"

        inisialDokter = namaDokter
            .replace(
                Regex("^dr\\.?\\s*", RegexOption.IGNORE_CASE),
                ""
            )
            .split("\\s+".toRegex())
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")

        if (inisialDokter.isBlank()) {
            inisialDokter = "DR"
        }

        tvDoctorName.text = namaDokter
        tvDoctorSpecialist.text = "Dokter Spesialis $spesialisDokter"
        tvDoctorInitial.text = inisialDokter
    }
    // =====================================================
    // TIMER 20 MENIT
    // DIMULAI SAAT PESAN PERTAMA DIKIRIM
    // =====================================================

    private fun mulaiTimerJikaBelum() {

        if (timerSudahDimulai || sesiSudahBerakhir) {
            return
        }

        timerSudahDimulai = true

        timerKonsultasi = object : CountDownTimer(
            durasiKonsultasi,
            1000L
        ) {

            override fun onTick(millisUntilFinished: Long) {

                if (!isAdded || view == null) return

                val totalDetik =
                    millisUntilFinished / 1000

                val menit = totalDetik / 60
                val detik = totalDetik % 60

                tvConsultationTimer.text = String.format(
                    Locale.getDefault(),
                    "Sisa waktu konsultasi %02d:%02d",
                    menit,
                    detik
                )

                // PERINGATAN SAAT TERSISA 5 MENIT
                if (millisUntilFinished <= 5 * 60 * 1000L) {

                    tvConsultationTimer.setTextColor(
                        Color.parseColor("#FFB4B4")
                    )

                } else {

                    tvConsultationTimer.setTextColor(
                        Color.WHITE
                    )
                }
            }

            override fun onFinish() {

                if (!isAdded || view == null) return

                sesiSudahBerakhir = true

                tvConsultationTimer.text =
                    "Waktu konsultasi habis"

                tvConsultationTimer.setTextColor(
                    Color.parseColor("#FFB4B4")
                )

                kunciKolomPesan()

                tambahPesanSistemDenganReservasi()
            }

        }.start()
    }

    // =====================================================
    // KUNCI KOLOM PESAN
    // =====================================================

    private fun kunciKolomPesan() {

        etChatMessage.isEnabled = false
        etChatMessage.isFocusable = false
        etChatMessage.hint = "Sesi konsultasi telah berakhir"

        btnSendMessage.isEnabled = false
        btnSendPhoto.isEnabled = false

        btnSendMessage.alpha = 0.4f
        btnSendPhoto.alpha = 0.4f
    }

    // =====================================================
    // BALASAN OTOMATIS BERDASARKAN KATA KUNCI
    // =====================================================

    private fun tentukanBalasan(pesan: String): String {

        val teks = pesan.lowercase(Locale.ROOT)

        return when {

            teks.contains("jadwal") ||
                    teks.contains("praktik") ||
                    teks.contains("praktek") -> {

                "Untuk informasi hari dan jam praktik $namaDokter, " +
                        "silakan lihat menu Jadwal Dokter pada aplikasi."
            }

            teks.contains("reservasi") ||
                    teks.contains("antre") ||
                    teks.contains("antrian") -> {

                "Kamu bisa membuat reservasi pemeriksaan melalui menu Reservasi Antrean."
            }

            else -> {

                "Pesanmu sudah diterima dalam simulasi ini. " +
                        "Untuk keluhan serius, silakan buat reservasi pemeriksaan."
            }
        }
    }

    // =====================================================
    // JADWALKAN BALASAN OTOMATIS
    // =====================================================
    private fun jadwalkanBalasan(pesan: String) {

        chatContainer.postDelayed({

            if (!isAdded || view == null || sesiSudahBerakhir) {
                return@postDelayed
            }

            tambahPesanDokter(pesan)

        }, 1500L)
    }


    // =====================================================
    // FOTO PROFIL PASIEN
    // =====================================================

    private fun muatFotoProfilPasien(view: View) {
        // Foto profil pasien tidak ditampilkan pada header chat.
        // Avatar pasien akan ditampilkan pada gelembung pesan jika diperlukan.
    }

    // =====================================================
    // PESAN PASIEN
    // =====================================================

    private fun tambahPesanPasien(pesan: String) {
        val baris = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }
        }

        val bubble = TextView(requireContext()).apply {
            text = pesan
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = buatBackground("#2260FF")
            maxWidth = dp(250)
        }

        baris.addView(bubble)
        baris.addView(buatAvatarPasien())

        chatContainer.addView(baris)
        scrollChat.post {
            scrollChat.fullScroll(View.FOCUS_DOWN)
        }
    }

    // =====================================================
    // PESAN DOKTER / BALASAN OTOMATIS
    // =====================================================

    private fun buatAvatarDokter(): TextView {
        return TextView(requireContext()).apply {
            text = inisialDokter
            gravity = Gravity.CENTER
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#2260FF"))

            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#EAF0FF"))
            }

            layoutParams = LinearLayout.LayoutParams(
                dp(34),
                dp(34)
            )
        }
    }


    private fun buatAvatarPasien(): View {
        val user = FirebaseAuth.getInstance().currentUser

        val fileFoto = user?.let {
            File(
                requireContext().filesDir,
                "profile_photo_${it.uid}.jpg"
            )
        }

        if (fileFoto != null && fileFoto.exists()) {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            BitmapFactory.decodeFile(
                fileFoto.absolutePath,
                options
            )

            options.inSampleSize = 2
            options.inJustDecodeBounds = false

            val bitmap = BitmapFactory.decodeFile(
                fileFoto.absolutePath,
                options
            )

            if (bitmap != null) {
                return ImageView(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        dp(34),
                        dp(34)
                    ).apply {
                        marginStart = dp(8)
                    }

                    scaleType = ImageView.ScaleType.CENTER_CROP

                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                    }

                    clipToOutline = true
                    contentDescription = "Foto profil pasien"

                    setImageBitmap(bitmap)
                }
            }
        }

        return TextView(requireContext()).apply {
            text = "P"
            gravity = Gravity.CENTER
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#285B52"))

            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#DDF5EE"))
            }

            layoutParams = LinearLayout.LayoutParams(
                dp(34),
                dp(34)
            ).apply {
                marginStart = dp(8)
            }
        }
    }


    private fun tambahPesanDokter(pesan: String) {

        val baris = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        }

        val isiPesan = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(10), dp(13), dp(10))
            background = buatBackground("#F1F6FF")

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(8)
            }
        }

        val label = TextView(requireContext()).apply {
            text = "Balasan otomatis"
            textSize = 10f
            setTextColor(Color.parseColor("#2260FF"))
            setTypeface(null, Typeface.BOLD)
        }

        val teks = TextView(requireContext()).apply {
            text = pesan
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            maxWidth = dp(245)
            setPadding(0, dp(5), 0, 0)
        }

        isiPesan.addView(label)
        isiPesan.addView(teks)

        // Avatar dokter menggunakan fungsi yang sudah dibuat.
        baris.addView(buatAvatarDokter())
        baris.addView(isiPesan)

        chatContainer.addView(baris)

        gulirKeBawah()
    }

    // =====================================================
    // FOTO YANG DIKIRIM PASIEN
    // UKURAN FOTO DIKECILKAN
    // =====================================================

    private fun tambahFotoPasien(uri: Uri) {

        try {

            val resolver = requireContext().contentResolver

            val ukuranFoto = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            }

            if (ukuranFoto == null) {
                tampilkanPesan("Foto tidak dapat dibuka")
                return
            }

            val lebarMaksimal = 900
            val faktor = minOf(
                1f,
                lebarMaksimal.toFloat() / ukuranFoto.width
            )

            val bitmapKecil = if (faktor < 1f) {
                Bitmap.createScaledBitmap(
                    ukuranFoto,
                    (ukuranFoto.width * faktor).toInt(),
                    (ukuranFoto.height * faktor).toInt(),
                    true
                )
            } else {
                ukuranFoto
            }

            val foto = ImageView(requireContext()).apply {

                setImageBitmap(bitmapKecil)

                scaleType = ImageView.ScaleType.CENTER_CROP

                layoutParams = LinearLayout.LayoutParams(
                    dp(210),
                    dp(180)
                )

                background = buatBackground("#DDF5EE")
                clipToOutline = true
                contentDescription = "Foto yang dikirim pasien"
            }

            val baris = LinearLayout(requireContext()).apply {

                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(12)
                }
            }

            baris.addView(foto)
            chatContainer.addView(baris)

            gulirKeBawah()

        } catch (e: Exception) {

            tampilkanPesan("Gagal menampilkan foto")
        }
    }

    // =====================================================
    // PESAN SISTEM SAAT WAKTU HABIS
    // =====================================================
    private fun tambahPesanSistemDenganReservasi() {

        val teks = TextView(requireContext()).apply {

            text = "Sesi konsultasi selesai. Terima kasih telah menggunakan layanan konsultasi."
            textSize = 14f
            setTextColor(Color.parseColor("#475569"))
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = buatBackground("#F1F5F9")
        }

        val wadah = LinearLayout(requireContext()).apply {

            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(10), dp(10), dp(10))

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        }

        wadah.addView(teks)
        chatContainer.addView(wadah)

        gulirKeBawah()
    }

    // =====================================================
    // KONFIRMASI KELUAR
    // =====================================================

    private fun konfirmasiKeluar() {

        if (!sudahMengirimPesan) {

            keluarDariKonsultasi()
            return
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Akhiri konsultasi?")
            .setMessage(
                "Isi chat tidak disimpan. Jika keluar sekarang, " +
                        "percakapan ini akan hilang."
            )
            .setNegativeButton("Lanjutkan konsultasi", null)
            .setPositiveButton("Akhiri") { _, _ ->
                keluarDariKonsultasi()
            }
            .show()
    }

    private fun keluarDariKonsultasi() {

        timerKonsultasi?.cancel()
        timerKonsultasi = null

        parentFragmentManager.popBackStack()
    }

    // =====================================================
    // BACKGROUND CHAT
    // =====================================================

    private fun buatBackground(warna: String): GradientDrawable {

        return GradientDrawable().apply {

            setColor(Color.parseColor(warna))
            cornerRadius = dp(18).toFloat()
        }
    }

    // =====================================================
    // GULIR KE PESAN TERBARU
    // =====================================================

    private fun gulirKeBawah() {

        scrollChat.post {
            scrollChat.fullScroll(View.FOCUS_DOWN)
        }
    }

    // =====================================================
    // TOMBOL BANTUAN
    // =====================================================

    private fun tampilkanPesan(pesan: String) {

        Toast.makeText(
            requireContext(),
            pesan,
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun dp(nilai: Int): Int {

        return (
                nilai * resources.displayMetrics.density
                ).toInt()
    }

    // =====================================================
    // HENTIKAN TIMER SAAT HALAMAN DITUTUP
    // =====================================================

    override fun onDestroyView() {

        timerKonsultasi?.cancel()
        timerKonsultasi = null

        super.onDestroyView()
    }
}
