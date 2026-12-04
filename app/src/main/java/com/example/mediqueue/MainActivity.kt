package com.example.mediqueue

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.BounceInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val viewPager = findViewById<ViewPager2>(R.id.viewPager)
        val dotFirst = findViewById<View>(R.id.dotFirst)
        val dotSecond = findViewById<View>(R.id.dotSecond)

        viewPager.adapter = OnboardingAdapter(
            onLoginClick = {
                startActivity(Intent(this, LoginActivity::class.java))
            },
            onRegisterClick = {
                startActivity(Intent(this, RegisterActivity::class.java))
            }
        )

        updateIndicator(0, dotFirst, dotSecond)

        viewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    updateIndicator(position, dotFirst, dotSecond)
                }
            }
        )

        viewPager.post {
            val recyclerView = viewPager.getChildAt(0) as RecyclerView

            recyclerView.post {
                val firstPage =
                    recyclerView.findViewHolderForAdapterPosition(0)?.itemView

                if (firstPage != null) {
                    showAntriZoneAnimation(firstPage)
                }
            }
        }
    }

    private fun showAntriZoneAnimation(page: View) {

        val logoGroup = page.findViewById<View>(R.id.logoGroup)
        val logoPin = page.findViewById<ImageView>(R.id.logoPin)
        val ripple = page.findViewById<View>(R.id.rippleZone)
        val rippleCenter = page.findViewById<View>(R.id.logoRippleCenter)
        val heartbeat = page.findViewById<ImageView>(R.id.heartbeatLine)
        val background = page.findViewById<View>(R.id.logoBackground)

        val brandText = page.findViewById<View>(R.id.brandTextContainer)
        val textAntri = page.findViewById<TextView>(R.id.textAntri)
        val textZone = page.findViewById<TextView>(R.id.textZone)
        val taglineFirst = page.findViewById<TextView>(R.id.taglineFirst)
        val taglineSecond = page.findViewById<TextView>(R.id.taglineSecond)

        val density = resources.displayMetrics.density

        // RESET ANIMASI
        logoGroup.translationX = 0f

        logoPin.setImageResource(R.drawable.ic_pin_blue)
        logoPin.translationY = -300f * density

        ripple.alpha = 0f
        ripple.scaleX = 0.5f
        ripple.scaleY = 0.5f

        rippleCenter.alpha = 0f

        heartbeat.setImageResource(R.drawable.ic_heartbeat_white)
        heartbeat.alpha = 0f
        heartbeat.scaleX = 0f

        background.alpha = 0f
        background.scaleX = 0.2f
        background.scaleY = 0.2f

        // RESET TULISAN
        brandText.alpha = 1f
        brandText.visibility = View.INVISIBLE

        textAntri.alpha = 0f
        textAntri.scaleX = 0.5f
        textAntri.scaleY = 0.5f

        textZone.alpha = 0f
        textZone.scaleX = 0.5f
        textZone.scaleY = 0.5f

        taglineFirst.alpha = 0f
        taglineFirst.translationX = 50f

        taglineSecond.alpha = 0f
        taglineSecond.translationX = 50f

        // 1. PIN JATUH
        val pinFall = ObjectAnimator.ofFloat(
            logoPin,
            View.TRANSLATION_Y,
            0f
        ).apply {
            duration = 1010
            interpolator = BounceInterpolator()
        }

        // 2. RIPPLE TOSKA
        val rippleAppear = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(
                    ripple, View.ALPHA, 0f, 1f
                ),
                ObjectAnimator.ofFloat(
                    ripple, View.SCALE_X, 0.5f, 1.2f
                ),
                ObjectAnimator.ofFloat(
                    ripple, View.SCALE_Y, 0.5f, 1.1f
                ),
                ObjectAnimator.ofFloat(
                    rippleCenter, View.ALPHA, 0f, 1f
                )
            )

            duration = 1000
            interpolator = DecelerateInterpolator()
        }

        // 3. GARIS DETAK JANTUNG MUNCUL
        val heartbeatAppear = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(
                    heartbeat, View.ALPHA, 0f, 1f
                ),
                ObjectAnimator.ofFloat(
                    heartbeat, View.SCALE_X, 0f, 1f
                )
            )

            duration = 650
            interpolator = DecelerateInterpolator()
        }

        // 4. BACKGROUND BIRU MUNCUL
        val backgroundAppear = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(
                    background, View.ALPHA, 0f, 1f
                ),
                ObjectAnimator.ofFloat(
                    background, View.SCALE_X, 0.2f, 1f
                ),
                ObjectAnimator.ofFloat(
                    background, View.SCALE_Y, 0.2f, 1f
                )
            )

            duration = 500
            interpolator = DecelerateInterpolator()
        }

        // 5. PERUBAHAN WARNA PIN DAN GARIS
        val colorChange = ObjectAnimator.ofFloat(
            heartbeat,
            View.ALPHA,
            1f,
            0f
        ).apply {

            duration = 250

            addListener(object : AnimatorListenerAdapter() {

                override fun onAnimationEnd(animation: Animator) {

                    logoPin.setImageResource(R.drawable.ic_pin_white)
                    heartbeat.setImageResource(R.drawable.ic_heartbeat_blue)

                    heartbeat.alpha = 0f

                    heartbeat.animate()
                        .alpha(1f)
                        .setDuration(300)
                        .start()
                }
            })
        }

        // 6. LOGO BERGESER SEDIKIT KE KIRI
        val shiftLogo = ObjectAnimator.ofFloat(
            logoGroup,
            View.TRANSLATION_X,
            0f,
            -60f * density
        ).apply {
            duration = 550
            interpolator = DecelerateInterpolator()
        }

        // 7. JUDUL MUNCUL DARI DALAM
        val titleAppear = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(
                    textAntri, View.SCALE_X, 0.5f, 1f
                ),
                ObjectAnimator.ofFloat(
                    textAntri, View.SCALE_Y, 0.5f, 1f
                ),
                ObjectAnimator.ofFloat(
                    textZone, View.SCALE_X, 0.5f, 1f
                ),
                ObjectAnimator.ofFloat(
                    textZone, View.SCALE_Y, 0.5f, 1f
                ),
                ObjectAnimator.ofFloat(
                    textAntri, View.ALPHA, 0f, 1f
                ),
                ObjectAnimator.ofFloat(
                    textZone, View.ALPHA, 0f, 1f
                )
            )

            duration = 750
            interpolator = DecelerateInterpolator()

            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationStart(animation: Animator) {
                    brandText.visibility = View.VISIBLE
                }
            })
        }

        // 8. TAGLINE MUNCUL DARI SAMPING
        val taglineAppear = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(
                    taglineFirst, View.TRANSLATION_X, 50f, 0f
                ),
                ObjectAnimator.ofFloat(
                    taglineSecond, View.TRANSLATION_X, 50f, 0f
                ),
                ObjectAnimator.ofFloat(
                    taglineFirst, View.ALPHA, 0f, 1f
                ),
                ObjectAnimator.ofFloat(
                    taglineSecond, View.ALPHA, 0f, 1f
                )
            )

            duration = 750
            interpolator = DecelerateInterpolator()
        }

        // URUTAN SELURUH ANIMASI
        AnimatorSet().apply {
            playSequentially(
                pinFall,
                rippleAppear,
                heartbeatAppear,
                backgroundAppear,
                colorChange,
                shiftLogo,
                titleAppear,
                taglineAppear
            )

            // CEK SESI LOGIN SETELAH ANIMASI SELESAI
            addListener(object : AnimatorListenerAdapter() {

                override fun onAnimationEnd(animation: Animator) {
                    if (FirebaseAuth.getInstance().currentUser != null) {
                        bukaHalamanHome()
                    }
                }
            })

            start()
        }
    }

    // PINDAH KE HALAMAN HOME PASIEN
    private fun bukaHalamanHome() {
        val intent = Intent(this, PatientHomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }

    private fun updateIndicator(
        position: Int,
        dotFirst: View,
        dotSecond: View
    ) {
        dotFirst.setBackgroundResource(
            if (position == 0)
                R.drawable.bg_dot_active
            else
                R.drawable.bg_dot_inactive
        )

        dotSecond.setBackgroundResource(
            if (position == 1)
                R.drawable.bg_dot_active
            else
                R.drawable.bg_dot_inactive
        )
    }

    private fun Int.dp(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}
