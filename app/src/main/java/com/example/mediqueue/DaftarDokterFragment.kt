package com.example.mediqueue

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment

class DaftarDokterFragment :
    Fragment(R.layout.fragment_daftar_dokter) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        aktifkanPencarian(view)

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

    // =====================================================
    // PENCARIAN DOKTER
    // =====================================================

    private data class ItemDokter(
        val kartu: View,
        val nama: String,
        val spesialis: String
    )

    private fun aktifkanPencarian(view: View) {

        val kolomCari =
            view.findViewById<EditText>(R.id.etSearchDoctor)

        val pesanKosong =
            view.findViewById<View>(R.id.layoutDoctorNotFound)

        val baris = listOf(
            view.findViewById<View>(R.id.rowDokter1),
            view.findViewById<View>(R.id.rowDokter2),
            view.findViewById<View>(R.id.rowDokter3)
        )

        // Urutannya sama dengan tampilan: dua kartu per baris.
        val daftarDokter = listOf(
            ItemDokter(
                view.findViewById<View>(R.id.cardMaya),
                "dr. Maya Pratiwi, Sp.PD",
                "Penyakit Dalam"
            ),
            ItemDokter(
                view.findViewById<View>(R.id.cardHendro),
                "dr. Hendro, Sp.D.V.E",
                "Kulit dan Kelamin"
            ),
            ItemDokter(
                view.findViewById<View>(R.id.cardDani),
                "dr. Dani Hartono, Sp.OG",
                "Kandungan"
            ),
            ItemDokter(
                view.findViewById<View>(R.id.cardAulia),
                "dr. Aulia Rahman, Sp.A",
                "Kesehatan Anak"
            ),
            ItemDokter(
                view.findViewById<View>(R.id.cardNina),
                "dr. Nina Wijaya, Sp.N",
                "Saraf"
            ),
            ItemDokter(
                view.findViewById<View>(R.id.cardFikri),
                "dr. Fikri Maulana, Sp.JP",
                "Jantung dan Pembuluh Darah"
            )
        )

        fun terapkanFilter(kataKunci: String) {

            val kunci = kataKunci.trim().lowercase()

            val cocok = daftarDokter.map { dokter ->
                kunci.isEmpty() ||
                        dokter.nama.lowercase().contains(kunci) ||
                        dokter.spesialis.lowercase().contains(kunci)
            }

            baris.forEachIndexed { indeks, barisDokter ->

                val kiri = cocok[indeks * 2]
                val kanan = cocok[indeks * 2 + 1]

                // Baris disembunyikan kalau kedua kartunya tidak cocok.
                barisDokter.visibility =
                    if (kiri || kanan) View.VISIBLE else View.GONE

                // INVISIBLE menjaga ukuran kartu tetap rapi di grid.
                daftarDokter[indeks * 2].kartu.visibility =
                    if (kiri) View.VISIBLE else View.INVISIBLE

                daftarDokter[indeks * 2 + 1].kartu.visibility =
                    if (kanan) View.VISIBLE else View.INVISIBLE
            }

            pesanKosong.visibility =
                if (cocok.any { it }) View.GONE else View.VISIBLE
        }

        kolomCari.doAfterTextChanged { teks ->
            terapkanFilter(teks?.toString().orEmpty())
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
