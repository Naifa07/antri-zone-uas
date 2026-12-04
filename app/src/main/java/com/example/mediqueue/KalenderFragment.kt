package com.example.mediqueue

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class KalenderFragment : Fragment(R.layout.fragment_kalender) {

    private lateinit var calendarGrid: GridLayout
    private lateinit var tvCalendarMonth: TextView
    private lateinit var upcomingScheduleContainer: LinearLayout
    private lateinit var tvCalendarSelectionInfo: TextView
    private lateinit var tvUpcomingTitle: TextView
    private lateinit var tvCalendarError: TextView
    private lateinit var btnReloadCalendar: TextView
    private lateinit var btnCreateReservation: TextView

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val calendar = Calendar.getInstance()
    private val locale = Locale("id", "ID")

    private var tanggalDipilih: String? = null
    private var listenerReservasi: ListenerRegistration? = null
    private var semuaJadwal = mutableListOf<JadwalKalender>()

    private val formatTanggal = SimpleDateFormat("dd MMMM yyyy", locale).apply {
        isLenient = false
    }

    private val formatBulan = SimpleDateFormat("MMMM yyyy", locale)
    private val formatJam = SimpleDateFormat("HH:mm", Locale.US)

    private data class JadwalKalender(
        val id: String,
        val dokter: String,
        val tanggal: String,
        val kunciTanggal: String,
        val jam: String,
        val status: String,
        val nomorAntrean: String
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        calendarGrid = view.findViewById(R.id.calendarGrid)
        tvCalendarMonth = view.findViewById(R.id.tvCalendarMonth)
        upcomingScheduleContainer =
            view.findViewById(R.id.upcomingScheduleContainer)

        tvCalendarSelectionInfo =
            view.findViewById(R.id.tvCalendarSelectionInfo)
        tvUpcomingTitle = view.findViewById(R.id.tvUpcomingTitle)
        tvCalendarError = view.findViewById(R.id.tvCalendarError)
        btnReloadCalendar = view.findViewById(R.id.btnReloadCalendar)
        btnCreateReservation = view.findViewById(R.id.btnCreateReservation)

        view.findViewById<TextView>(R.id.btnPreviousMonth)
            .setOnClickListener {
                calendar.add(Calendar.MONTH, -1)
                tampilkanKalender()
            }

        view.findViewById<TextView>(R.id.btnNextMonth)
            .setOnClickListener {
                calendar.add(Calendar.MONTH, 1)
                tampilkanKalender()
            }

        btnReloadCalendar.setOnClickListener {
            ambilDataReservasi()
        }

        btnCreateReservation.setOnClickListener {
            bukaDaftarDokter()
        }

        tampilkanKalender()
        ambilDataReservasi()
    }

    // =====================================================
    // REALTIME FIRESTORE
    // =====================================================

    private fun ambilDataReservasi() {
        listenerReservasi?.remove()
        listenerReservasi = null

        val user = auth.currentUser

        if (user == null) {
            tampilkanError("Silakan login terlebih dahulu.")
            semuaJadwal.clear()
            tanggalDipilih = null
            tampilkanKalender()
            tampilkanDaftarJadwal()
            return
        }

        tvCalendarError.visibility = View.GONE
        btnReloadCalendar.visibility = View.GONE

        listenerReservasi = db.collection("reservations")
            .whereEqualTo("patientId", user.uid)
            .addSnapshotListener { documents, error ->

                if (!isAdded || view == null) return@addSnapshotListener

                if (error != null || documents == null) {
                    tampilkanError("Gagal mengambil data reservasi.")
                    semuaJadwal.clear()
                    tampilkanKalender()
                    tampilkanDaftarJadwal()
                    return@addSnapshotListener
                }

                tvCalendarError.visibility = View.GONE
                btnReloadCalendar.visibility = View.GONE

                semuaJadwal.clear()

                for (document in documents) {
                    val status = document.getString("status") ?: "Menunggu"

                    // Kalender hanya menandai reservasi yang masih aktif.
                    if (
                        !status.equals("Menunggu", true) &&
                        !status.equals("Dikonfirmasi", true)
                    ) {
                        continue
                    }

                    val tanggal = document.getString("date") ?: continue
                    val tanggalDate = try {
                        formatTanggal.parse(tanggal)
                    } catch (e: Exception) {
                        null
                    } ?: continue

                    val kalenderTanggal = Calendar.getInstance().apply {
                        time = tanggalDate
                    }

                    val kunciTanggal = String.format(
                        Locale.US,
                        "%04d-%02d-%02d",
                        kalenderTanggal.get(Calendar.YEAR),
                        kalenderTanggal.get(Calendar.MONTH) + 1,
                        kalenderTanggal.get(Calendar.DAY_OF_MONTH)
                    )

                    val nomorAntrean =
                        document.getString("queueNumber")
                            ?: document.getString("nomorAntrean")
                            ?: document.getString("queue")
                            ?: "-"

                    semuaJadwal.add(
                        JadwalKalender(
                            id = document.id,
                            dokter = document.getString("doctorName") ?: "Dokter",
                            tanggal = tanggal,
                            kunciTanggal = kunciTanggal,
                            jam = document.getString("time") ?: "-",
                            status = status,
                            nomorAntrean = nomorAntrean
                        )
                    )
                }

                semuaJadwal.sortWith(
                    compareBy<JadwalKalender> { jadwal ->
                        try {
                            formatTanggal.parse(jadwal.tanggal)?.time
                                ?: Long.MAX_VALUE
                        } catch (e: Exception) {
                            Long.MAX_VALUE
                        }
                    }.thenBy { jadwal ->
                        urutanJam(jadwal.jam)
                    }
                )

                tampilkanKalender()
                tampilkanDaftarJadwal()
            }
    }

    private fun urutanJam(jam: String): Long {
        return try {
            formatJam.parse(jam)?.time ?: Long.MAX_VALUE
        } catch (e: Exception) {
            Long.MAX_VALUE
        }
    }

    private fun tampilkanError(pesan: String) {
        tvCalendarError.text = pesan
        tvCalendarError.visibility = View.VISIBLE
        btnReloadCalendar.visibility = View.VISIBLE
    }

    // =====================================================
    // KALENDER BULANAN
    // =====================================================

    private fun tampilkanKalender() {
        tvCalendarMonth.text = formatBulan.format(calendar.time)
            .replaceFirstChar { it.uppercase(locale) }

        calendarGrid.removeAllViews()

        val firstDay = calendar.clone() as Calendar
        firstDay.set(Calendar.DAY_OF_MONTH, 1)

        val jumlahHari = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val posisiAwal = firstDay.get(Calendar.DAY_OF_WEEK) - 1

        for (i in 0 until posisiAwal) {
            tambahTanggal("")
        }

        for (tanggal in 1..jumlahHari) {
            tambahTanggal(tanggal.toString())
        }
    }

    private fun tambahTanggal(teks: String) {
        val tv = TextView(requireContext()).apply {
            text = teks
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#334155"))
        }

        val params = GridLayout.LayoutParams().apply {
            width = 0
            height = dp(42)
            columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            setMargins(dp(2), dp(2), dp(2), dp(2))
        }

        tv.layoutParams = params

        if (teks.isNotEmpty()) {
            val tanggal = teks.toInt()

            val kalenderTanggal = calendar.clone() as Calendar
            kalenderTanggal.set(Calendar.DAY_OF_MONTH, tanggal)

            val kunciTanggal = String.format(
                Locale.US,
                "%04d-%02d-%02d",
                kalenderTanggal.get(Calendar.YEAR),
                kalenderTanggal.get(Calendar.MONTH) + 1,
                tanggal
            )

            val adaJadwal = semuaJadwal.any {
                it.kunciTanggal == kunciTanggal
            }

            val hariIni = Calendar.getInstance()
            val adalahHariIni =
                kalenderTanggal.get(Calendar.YEAR) == hariIni.get(Calendar.YEAR) &&
                        kalenderTanggal.get(Calendar.MONTH) == hariIni.get(Calendar.MONTH) &&
                        kalenderTanggal.get(Calendar.DAY_OF_MONTH) ==
                        hariIni.get(Calendar.DAY_OF_MONTH)

            val dipilih = tanggalDipilih == kunciTanggal

            when {
                dipilih -> {
                    tv.background = backgroundBulat("#2260FF")
                    tv.setTextColor(Color.WHITE)
                    tv.setTypeface(null, Typeface.BOLD)
                }

                adaJadwal -> {
                    tv.background = backgroundBulat("#2260FF")
                    tv.setTextColor(Color.WHITE)
                    tv.setTypeface(null, Typeface.BOLD)
                }

                adalahHariIni -> {
                    tv.background = backgroundBulat("#DCEBFF")
                    tv.setTextColor(Color.parseColor("#2260FF"))
                    tv.setTypeface(null, Typeface.BOLD)
                }

                else -> {
                    tv.background = backgroundBulat("#FFFFFF")
                }
            }

            tv.isClickable = true
            tv.setOnClickListener {
                if (tanggalDipilih == kunciTanggal) {
                    tanggalDipilih = null
                } else {
                    tanggalDipilih = kunciTanggal
                }

                tampilkanKalender()
                tampilkanDaftarJadwal()
            }
        }

        calendarGrid.addView(tv)
    }

    private fun backgroundBulat(warna: String): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(warna))
        }
    }

    // =====================================================
    // DAFTAR JADWAL
    // =====================================================

    private fun tampilkanDaftarJadwal() {
        upcomingScheduleContainer.removeAllViews()

        val hariIni = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val daftarTampil = semuaJadwal.filter { jadwal ->
            val tanggalDate = try {
                formatTanggal.parse(jadwal.tanggal)
            } catch (e: Exception) {
                null
            }

            if (tanggalDate == null) {
                false
            } else if (tanggalDipilih != null) {
                jadwal.kunciTanggal == tanggalDipilih
            } else {
                tanggalDate.time >= hariIni
            }
        }

        if (tanggalDipilih != null) {
            tvCalendarSelectionInfo.visibility = View.VISIBLE

            val tanggalTerpilih = try {
                val bagian = tanggalDipilih!!.split("-")
                Calendar.getInstance().apply {
                    set(
                        bagian[0].toInt(),
                        bagian[1].toInt() - 1,
                        bagian[2].toInt()
                    )
                }.time
            } catch (e: Exception) {
                null
            }

            tvCalendarSelectionInfo.text =
                if (tanggalTerpilih != null) {
                    "Jadwal pada ${formatTanggal.format(tanggalTerpilih)}"
                } else {
                    "Jadwal pada tanggal yang dipilih"
                }

            tvUpcomingTitle.text = "Jadwal Tanggal Dipilih"
        } else {
            tvCalendarSelectionInfo.visibility = View.GONE
            tvUpcomingTitle.text = "Jadwal Mendatang"
        }

        if (daftarTampil.isEmpty()) {
            val pesan = if (tanggalDipilih != null) {
                "Tidak ada jadwal di tanggal ini."
            } else {
                "Belum ada jadwal mendatang."
            }

            val kosong = TextView(requireContext()).apply {
                text = pesan
                textSize = 13f
                setTextColor(Color.parseColor("#8793A5"))
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(24), dp(16), dp(24))
            }

            upcomingScheduleContainer.addView(kosong)
            btnCreateReservation.visibility = View.VISIBLE
            return
        }

        btnCreateReservation.visibility = View.GONE

        for (jadwal in daftarTampil) {
            buatKartuJadwal(jadwal)
        }
    }

    // =====================================================
    // KARTU JADWAL
    // =====================================================

    private fun buatKartuJadwal(jadwal: JadwalKalender) {
        val kartu = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundResource(R.drawable.bg_schedule_card)

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }

            isClickable = true
            isFocusable = true
            setOnClickListener {
                bukaRiwayat()
            }
        }

        val tanggalDate = try {
            formatTanggal.parse(jadwal.tanggal)
        } catch (e: Exception) {
            null
        }

        val kalenderTanggal = Calendar.getInstance()
        if (tanggalDate != null) {
            kalenderTanggal.time = tanggalDate
        }

        val kotakTanggal = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundResource(R.drawable.bg_schedule_date)

            layoutParams = LinearLayout.LayoutParams(dp(58), dp(65))
        }

        val tvNomor = TextView(requireContext()).apply {
            text = kalenderTanggal.get(Calendar.DAY_OF_MONTH).toString()
            textSize = 22f
            setTextColor(Color.parseColor("#2260FF"))
            setTypeface(null, Typeface.BOLD)
        }

        val tvBulan = TextView(requireContext()).apply {
            text = SimpleDateFormat("MMM", locale)
                .format(kalenderTanggal.time).uppercase(locale)
            textSize = 11f
            setTextColor(Color.parseColor("#5484E8"))
            setTypeface(null, Typeface.BOLD)
        }

        kotakTanggal.addView(tvNomor)
        kotakTanggal.addView(tvBulan)

        val informasi = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginStart = dp(12)
                marginEnd = dp(6)
            }
        }

        val tvJudul = TextView(requireContext()).apply {
            text = jadwal.dokter
            textSize = 13f
            setTextColor(Color.parseColor("#26364D"))
            setTypeface(null, Typeface.BOLD)
        }

        val tvDetail = TextView(requireContext()).apply {
            text = "${jadwal.jam} · Antrean ${jadwal.nomorAntrean}"
            textSize = 11f
            setTextColor(Color.parseColor("#8290A3"))
            setPadding(0, dp(5), 0, 0)
        }

        informasi.addView(tvJudul)
        informasi.addView(tvDetail)

        val tvStatus = TextView(requireContext()).apply {
            text = jadwal.status
            textSize = 10f
            setTypeface(null, Typeface.BOLD)
            setTextColor(
                if (jadwal.status.equals("Dikonfirmasi", true)) {
                    Color.parseColor("#16845B")
                } else {
                    Color.parseColor("#2260FF")
                }
            )
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setBackgroundResource(R.drawable.bg_schedule_status)
        }

        kartu.addView(kotakTanggal)
        kartu.addView(informasi)
        kartu.addView(tvStatus)

        upcomingScheduleContainer.addView(kartu)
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
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack("daftar_dokter")
            .commit()
    }

    private fun bukaRiwayat() {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, RiwayatReservasiFragment())
            .addToBackStack("riwayat_reservasi")
            .commit()
    }

    // =====================================================
    // DP
    // =====================================================

    private fun dp(nilai: Int): Int {
        return (nilai * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        listenerReservasi?.remove()
        listenerReservasi = null
        super.onDestroyView()
    }
}
