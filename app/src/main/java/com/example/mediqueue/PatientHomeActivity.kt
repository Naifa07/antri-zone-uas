package com.example.mediqueue

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth

class PatientHomeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var navHome: LinearLayout
    private lateinit var navConsultation: LinearLayout
    private lateinit var navCalendar: LinearLayout
    private lateinit var navProfile: LinearLayout

    private lateinit var backCallback: OnBackPressedCallback

    private var halamanAktif = "home"

    // Menyimpan riwayat halaman yang pernah dibuka
    private val riwayatHalaman = mutableListOf<String>()

    private val warnaAktif = Color.parseColor("#2260FF")
    private val warnaTidakAktif = Color.parseColor("#8291A8")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient_home)

        auth = FirebaseAuth.getInstance()

        if (auth.currentUser == null) {
            kembaliKeLogin()
            return
        }

        val rootPatientHome = findViewById<View>(R.id.rootPatientHome)
        val bottomNavigation = findViewById<View>(R.id.bottomNavigation)

        val initialTopPadding = rootPatientHome.paddingTop
        val initialBottomPadding = bottomNavigation.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(rootPatientHome) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or
                        WindowInsetsCompat.Type.navigationBars()
            )

            view.setPadding(
                view.paddingLeft,
                initialTopPadding + systemBars.top,
                view.paddingRight,
                view.paddingBottom
            )

            bottomNavigation.setPadding(
                bottomNavigation.paddingLeft,
                bottomNavigation.paddingTop,
                bottomNavigation.paddingRight,
                initialBottomPadding + systemBars.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(rootPatientHome)

        navHome = findViewById(R.id.navHome)
        navConsultation = findViewById(R.id.navConsultation)
        navCalendar = findViewById(R.id.navCalendar)
        navProfile = findViewById(R.id.navProfile)

        navHome.setOnClickListener {
            bukaFragment(HomeFragment(), "home")
        }

        navConsultation.setOnClickListener {
            bukaFragment(DaftarDokterFragment(), "consultation")
        }

        navCalendar.setOnClickListener {
            bukaFragment(KalenderFragment(), "calendar")
        }

        navProfile.setOnClickListener {
            bukaFragment(ProfileFragment(), "profile")
        }

        // Mengatur tombol Back HP
        backCallback = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {

                if (riwayatHalaman.isNotEmpty()) {

                    val halamanSebelumnya =
                        riwayatHalaman.removeAt(riwayatHalaman.lastIndex)

                    tampilkanHalaman(halamanSebelumnya)

                    backCallback.isEnabled = riwayatHalaman.isNotEmpty()
                }
            }
        }

        onBackPressedDispatcher.addCallback(this, backCallback)

        halamanAktif = savedInstanceState?.getString("active_page") ?: "home"

        if (savedInstanceState == null) {
            tampilkanFragment(HomeFragment(), "home")
        } else {
            val riwayatTersimpan =
                savedInstanceState.getStringArrayList("navigation_history")

            if (riwayatTersimpan != null) {
                riwayatHalaman.addAll(riwayatTersimpan)
            }

            aturNavigasiAktif(halamanAktif)
            backCallback.isEnabled = riwayatHalaman.isNotEmpty()
        }
    }

    // Membuka halaman sekaligus menyimpan riwayatnya
    private fun bukaFragment(fragment: Fragment, halaman: String) {

        if (halaman == halamanAktif) {
            return
        }

        riwayatHalaman.add(halamanAktif)

        tampilkanFragment(fragment, halaman)

        backCallback.isEnabled = riwayatHalaman.isNotEmpty()
    }

    // Menampilkan halaman ketika tombol Back ditekan
    private fun tampilkanHalaman(halaman: String) {

        val fragment = when (halaman) {
            "home" -> HomeFragment()
            "consultation" -> DaftarDokterFragment()
            "calendar" -> KalenderFragment()
            "profile" -> ProfileFragment()
            else -> HomeFragment()
        }

        tampilkanFragment(fragment, halaman)
    }

    // Menampilkan fragment tanpa menambah riwayat
    private fun tampilkanFragment(fragment: Fragment, halaman: String) {

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()

        halamanAktif = halaman
        aturNavigasiAktif(halaman)
    }

    private fun aturNavigasiAktif(halaman: String) {

        val menuNavigasi = listOf(
            navHome to "home",
            navConsultation to "consultation",
            navCalendar to "calendar",
            navProfile to "profile"
        )

        menuNavigasi.forEach { (menu, namaHalaman) ->

            val aktif = namaHalaman == halaman

            menu.setBackgroundResource(
                if (aktif) {
                    R.drawable.bg_nav_selected
                } else {
                    android.R.color.transparent
                }
            )

            for (i in 0 until menu.childCount) {

                val child = menu.getChildAt(i)

                when (child) {

                    is ImageView -> {
                        child.setColorFilter(
                            if (aktif) warnaAktif else warnaTidakAktif
                        )
                    }

                    is TextView -> {
                        child.setTextColor(
                            if (aktif) warnaAktif else warnaTidakAktif
                        )

                        child.setTypeface(
                            null,
                            if (aktif) Typeface.BOLD else Typeface.NORMAL
                        )
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {

        outState.putString("active_page", halamanAktif)

        outState.putStringArrayList(
            "navigation_history",
            ArrayList(riwayatHalaman)
        )

        super.onSaveInstanceState(outState)
    }

    private fun kembaliKeLogin() {

        val intent = Intent(this, LoginActivity::class.java)

        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
