package com.example.orbitops

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class MessageAdapter(private val messages: List<Message>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_TYPE_USER = 1
        private const val VIEW_TYPE_STELLA = 2
        private const val VIEW_TYPE_STELLA_TYPING = 3
    }

    inner class UserMessageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val messageText: TextView = view.findViewById(R.id.userMessageText)
    }

    inner class StellaMessageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val messageText: TextView = view.findViewById(R.id.stellaMessageText)
        val messageImage: ImageView = view.findViewById(R.id.stellaMessageImage)
    }

    inner class StellaTypingViewHolder(view: View) : RecyclerView.ViewHolder(view)

    override fun getItemViewType(position: Int): Int {
        return when (messages[position].sender) {
            "User" -> VIEW_TYPE_USER
            "Stella" -> VIEW_TYPE_STELLA
            "Stella-Typing" -> VIEW_TYPE_STELLA_TYPING
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_USER -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message_user, parent, false)
                UserMessageViewHolder(view)
            }
            VIEW_TYPE_STELLA -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message_stella, parent, false)
                StellaMessageViewHolder(view)
            }
            VIEW_TYPE_STELLA_TYPING -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message_stella_typing, parent, false)
                StellaTypingViewHolder(view)
            }
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = messages[position]
        when (holder.itemViewType) {
            VIEW_TYPE_USER -> {
                val userHolder = holder as UserMessageViewHolder
                userHolder.messageText.text = message.text
            }
            VIEW_TYPE_STELLA -> {
                val stellaHolder = holder as StellaMessageViewHolder
                stellaHolder.messageText.text = message.text

                // --- FIX: Logic to show or hide the image view ---
                if (message.imageUrl != null) {
                    stellaHolder.messageImage.visibility = View.VISIBLE
                    Glide.with(holder.itemView.context)
                        .load(message.imageUrl)
                        .into(stellaHolder.messageImage)
                } else {
                    stellaHolder.messageImage.visibility = View.GONE
                }
            }
            VIEW_TYPE_STELLA_TYPING -> {
            }
        }
    }

    override fun getItemCount() = messages.size
}
