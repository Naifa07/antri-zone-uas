
package com.example.mediqueue

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class OnboardingAdapter(
    private val onLoginClick: () -> Unit,
    private val onRegisterClick: () -> Unit
) : RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder>() {

    inner class OnboardingViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView)

    override fun getItemCount(): Int = 2

    override fun getItemViewType(position: Int): Int = position

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): OnboardingViewHolder {

        val layout = if (viewType == 0) {
            R.layout.item_onboarding_first
        } else {
            R.layout.item_onboarding_second
        }

        val view = LayoutInflater.from(parent.context)
            .inflate(layout, parent, false)

        return OnboardingViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: OnboardingViewHolder,
        position: Int
    ) {
        if (position == 1) {
            holder.itemView.findViewById<Button>(
                R.id.btnOnboardingLogin
            ).setOnClickListener {
                onLoginClick()
            }

            holder.itemView.findViewById<Button>(
                R.id.btnOnboardingRegister
            ).setOnClickListener {
                onRegisterClick()
            }
        }
    }
}


