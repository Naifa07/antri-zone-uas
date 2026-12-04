package com.example.mediqueue

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment

class JadwalDokterFragment :
    Fragment(R.layout.fragment_jadwal_dokter) {

    private lateinit var dayViews: List<TextView>
    private lateinit var scheduleTitle: TextView
    private lateinit var closedMessage: TextView
    private lateinit var daftarDokter: List<Dokter>

    private data class Dokter(
        val nama: String,
        val spesialis: String,
        val hariPraktik: List<String>,
        val card: View,
        val button: Button
    )

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        scheduleTitle =
            view.findViewById(R.id.tvScheduleTitle)

        closedMessage =
            view.findViewById(R.id.tvClinicClosed)

        // FILTER HARI
        dayViews = listOf(
            view.findViewById(R.id.dayMonday),
            view.findViewById(R.id.dayTuesday),
            view.findViewById(R.id.dayWednesday),
            view.findViewById(R.id.dayThursday),
            view.findViewById(R.id.dayFriday),
            view.findViewById(R.id.daySaturday),
            view.findViewById(R.id.daySunday)
        )

        // DATA DOKTER DAN JADWAL PRAKTIK TERBARU
        daftarDokter = listOf(

            Dokter(
                nama = "dr. Maya Pratiwi, Sp.PD",
                spesialis = "Penyakit Dalam",
                hariPraktik = listOf("Senin", "Kamis"),
                card = view.findViewById(R.id.cardDoctorMaya),
                button = view.findViewById(R.id.btnScheduleMaya)
            ),

            Dokter(
                nama = "dr. Hendro, Sp.D.V.E",
                spesialis = "Kulit dan Kelamin",
                hariPraktik = listOf("Selasa", "Jumat"),
                card = view.findViewById(R.id.cardDoctorHendro),
                button = view.findViewById(R.id.btnScheduleHendro)
            ),

            Dokter(
                nama = "dr. Dani Hartono, Sp.OG",
                spesialis = "Kandungan",
                hariPraktik = listOf("Senin", "Rabu", "Jumat"),
                card = view.findViewById(R.id.cardDoctorDani),
                button = view.findViewById(R.id.btnScheduleDani)
            ),

            Dokter(
                nama = "dr. Aulia Rahman, Sp.A",
                spesialis = "Kesehatan Anak",
                hariPraktik = listOf("Senin", "Selasa"),
                card = view.findViewById(R.id.cardDoctorAulia),
                button = view.findViewById(R.id.btnScheduleAulia)
            ),

            Dokter(
                nama = "dr. Nina Wijaya, Sp.N",
                spesialis = "Saraf",
                hariPraktik = listOf("Selasa", "Kamis"),
                card = view.findViewById(R.id.cardDoctorNina),
                button = view.findViewById(R.id.btnScheduleNina)
            ),

            Dokter(
                nama = "dr. Fikri Maulana, Sp.JP",
                spesialis = "Jantung dan Pembuluh Darah",
                hariPraktik = listOf("Rabu", "Jumat"),
                card = view.findViewById(R.id.cardDoctorFikri),
                button = view.findViewById(R.id.btnScheduleFikri)
            )
        )

        // TOMBOL BUAT JANJI
        daftarDokter.forEach { dokter ->

            dokter.button.setOnClickListener {
                bukaReservasi(
                    dokter.nama,
                    dokter.spesialis
                )
            }
        }

        // KLIK FILTER HARI
        dayViews.forEach { hari ->
            hari.setOnClickListener {
                pilihHari(hari)
            }
        }

        // SENIN AKTIF SECARA DEFAULT
        pilihHari(dayViews[0])
    }

    // MEMILIH HARI
    private fun pilihHari(hariDipilih: TextView) {

        val hariAktif = hariDipilih.text.toString()

        // UBAH TAMPILAN FILTER
        dayViews.forEach { hari ->

            val aktif = hari == hariDipilih

            if (aktif) {
                hari.setBackgroundResource(
                    R.drawable.bg_schedule_day_selected
                )
                hari.setTextColor(Color.WHITE)
                hari.setTypeface(null, Typeface.BOLD)

            } else {
                hari.setBackgroundResource(
                    R.drawable.bg_schedule_day_unselected
                )
                hari.setTextColor(
                    Color.parseColor("#52647A")
                )
                hari.setTypeface(null, Typeface.NORMAL)
            }
        }

        terapkanFilter(hariAktif)
    }

    // MENAMPILKAN DOKTER SESUAI HARI
    private fun terapkanFilter(hariAktif: String) {

        val hariLibur =
            hariAktif == "Sabtu" || hariAktif == "Minggu"

        var jumlahDokter = 0

        daftarDokter.forEach { dokter ->

            val tampilkan =
                !hariLibur &&
                        hariAktif in dokter.hariPraktik

            dokter.card.visibility =
                if (tampilkan) View.VISIBLE
                else View.GONE

            if (tampilkan) {
                jumlahDokter++
            }
        }

        if (hariLibur) {

            scheduleTitle.text = "Tidak Ada Dokter"
            closedMessage.visibility = View.VISIBLE

        } else {

            closedMessage.visibility = View.GONE

            scheduleTitle.text =
                if (jumlahDokter > 0) {
                    "Jadwal Praktik Hari $hariAktif"
                } else {
                    "Tidak Ada Dokter Praktik"
                }
        }
    }

    // MEMBUKA HALAMAN RESERVASI
    private fun bukaReservasi(
        namaDokter: String,
        spesialis: String
    ) {

        val bundle = Bundle().apply {
            putString("doctor_name", namaDokter)
            putString("doctor_specialty", spesialis)
        }

        val fragment = ReservasiFragment().apply {
            arguments = bundle
        }

        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack("reservasi")
            .commit()
    }
}
