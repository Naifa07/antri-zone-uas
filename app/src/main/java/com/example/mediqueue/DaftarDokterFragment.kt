package com.example.mediqueue

import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.fragment.app.Fragment

class DaftarDokterFragment :
    Fragment(R.layout.fragment_daftar_dokter) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val btnChooseMaya =
            view.findViewById<Button>(R.id.btnChooseMaya)

        val btnChooseHendro =
            view.findViewById<Button>(R.id.btnChooseHendro)

        val btnChooseDaniel =
            view.findViewById<Button>(R.id.btnChooseDaniel)

        val btnChooseAulia =
            view.findViewById<Button>(R.id.btnChooseAulia)

        val btnChooseNanda =
            view.findViewById<Button>(R.id.btnChooseNanda)

        val btnChooseFikri =
            view.findViewById<Button>(R.id.btnChooseFikri)

        // MENENTUKAN MODE
        val mode = arguments?.getString("mode") ?: "konsultasi"

        // MENGUBAH TULISAN TOMBOL
        val tulisanTombol =
            if (mode == "reservasi") "Pilih"
            else "Konsultasi"

        btnChooseMaya.text = tulisanTombol
        btnChooseHendro.text = tulisanTombol
        btnChooseDaniel.text = tulisanTombol
        btnChooseAulia.text = tulisanTombol
        btnChooseNanda.text = tulisanTombol
        btnChooseFikri.text = tulisanTombol

        // DOKTER MAYA
        btnChooseMaya.setOnClickListener {
            pilihDokter(
                "dr. Maya Pratiwi, Sp.PD",
                "Penyakit Dalam",
                mode
            )
        }

        // DOKTER HENDRO
        btnChooseHendro.setOnClickListener {
            pilihDokter(
                "dr. Hendro,Sp.D.V.E",
                "Kulit dan Kelamin",
                mode
            )
        }

        // DOKTER DANI
        btnChooseDaniel.setOnClickListener {
            pilihDokter(
                "dr. Dani Hartono,Sp.OG",
                "Kandungan",
                mode
            )
        }

        // DOKTER AULIA
        btnChooseAulia.setOnClickListener {
            pilihDokter(
                "dr. Aulia Rahman, Sp.A",
                "Kesehatan Anak",
                mode
            )
        }

        // DOKTER NINA
        btnChooseNanda.setOnClickListener {
            pilihDokter(
                "dr. Nina Wijaya, Sp.N",
                "Saraf",
                mode
            )
        }

        // DOKTER FIKRI
        btnChooseFikri.setOnClickListener {
            pilihDokter(
                "dr. Fikri Maulana, Sp.JP",
                "Jantung dan Pembuluh Darah",
                mode
            )
        }
    }

    // MEMILIH DOKTER
    private fun pilihDokter(
        namaDokter: String,
        spesialis: String,
        mode: String
    ) {

        val bundle = Bundle().apply {
            putString("doctor_name", namaDokter)
            putString("doctor_specialty", spesialis)
        }

        val fragmentTujuan =
            if (mode == "reservasi") {
                ReservasiFragment()
            } else {
                KonsultasiFragment()
            }

        fragmentTujuan.arguments = bundle

        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragmentTujuan)
            .addToBackStack(
                if (mode == "reservasi") "reservasi"
                else "konsultasi"
            )
            .commit()
    }
}
