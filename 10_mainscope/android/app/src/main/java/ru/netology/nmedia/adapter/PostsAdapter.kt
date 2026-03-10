package ru.netology.nmedia.adapter

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import ru.netology.nmedia.BuildConfig
import ru.netology.nmedia.R
import ru.netology.nmedia.databinding.CardPostBinding
import ru.netology.nmedia.dto.Post
import ru.netology.nmedia.entity.SyncStatus
import ru.netology.nmedia.view.loadCircleCrop

interface OnInteractionListener {
    fun onLike(post: Post) {}
    fun onEdit(post: Post) {}
    fun onRemove(post: Post) {}
    fun onShare(post: Post) {}
}

class PostsAdapter(
    private val onInteractionListener: OnInteractionListener,
) : ListAdapter<Post, PostViewHolder>(PostDiffCallback()) {


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val binding = CardPostBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PostViewHolder(binding, onInteractionListener)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        val post = getItem(position)
        holder.bind(post)
    }
}

class PostViewHolder(
    private val binding: CardPostBinding,
    private val onInteractionListener: OnInteractionListener,
) : RecyclerView.ViewHolder(binding.root) {

    fun bind(post: Post) {
        Log.d("PostAdapter", "Binding post id=${post.id}, syncStatus=${post.syncStatus}")
//        binding.syncStatusIcon.isVisible = true

        binding.apply {
            author.text = post.author
            published.text = post.published
            content.text = post.content
            avatar.loadCircleCrop("${BuildConfig.BASE_URL}/avatars/${post.authorAvatar}")
            like.isChecked = post.likedByMe
            like.text = "${post.likes}"

            menu.setOnClickListener {
                PopupMenu(it.context, it).apply {
                    inflate(R.menu.options_post)
                    setOnMenuItemClickListener { item ->
                        when (item.itemId) {
                            R.id.remove -> {
                                onInteractionListener.onRemove(post)
                                true
                            }

                            R.id.edit -> {
                                onInteractionListener.onEdit(post)
                                true
                            }

                            else -> false
                        }
                    }
                }.show()
            }

            like.setOnClickListener {
                onInteractionListener.onLike(post)
            }

            share.setOnClickListener {
                onInteractionListener.onShare(post)
            }

            when (post.syncStatus) {
                SyncStatus.PENDING -> {
                    syncStatusIcon.setImageResource(R.drawable.outline_clock_arrow_up_24)
                    syncStatusIcon.isVisible = true
                }

                SyncStatus.ERROR -> {
                    syncStatusIcon.setImageResource(R.drawable.outline_clock_arrow_up_24)
                    syncStatusIcon.isVisible = true
                    blockInteraction(false,post.syncStatus)
                }

                SyncStatus.SYNCED -> {
                    syncStatusIcon.isVisible = false
                }
            }
        }
    }
    private fun CardPostBinding.blockInteraction(blocked: Boolean, syncStatus: SyncStatus) {
        val alpha = if (blocked) 0.5f else 1.0f

        like.isEnabled = !blocked
        like.alpha = alpha

        menu.isEnabled = !blocked
        menu.alpha = alpha

        if (blocked) {
            root.setOnClickListener {
                Toast.makeText(
                    it.context,
                    if (syncStatus == SyncStatus.PENDING)
                        R.string.hint_wait_sync
                    else
                        R.string.hint_sync_error,
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            root.setOnClickListener(null)
        }
    }
}

class PostDiffCallback : DiffUtil.ItemCallback<Post>() {
    override fun areItemsTheSame(oldItem: Post, newItem: Post): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Post, newItem: Post): Boolean {
        return oldItem == newItem
    }
}
