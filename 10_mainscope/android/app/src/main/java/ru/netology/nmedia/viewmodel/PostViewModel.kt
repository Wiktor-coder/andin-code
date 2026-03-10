package ru.netology.nmedia.viewmodel

import android.app.Application
import androidx.lifecycle.*
import kotlinx.coroutines.launch
import ru.netology.nmedia.db.AppDb
import ru.netology.nmedia.dto.Post
import ru.netology.nmedia.model.FeedModel
import ru.netology.nmedia.model.FeedModelState
import ru.netology.nmedia.repository.PostRepository
import ru.netology.nmedia.repository.PostRepositoryImpl
import ru.netology.nmedia.util.SingleLiveEvent

private val empty = Post(
    id = 0,
    content = "",
    author = "",
    authorAvatar = "",
    likedByMe = false,
    likes = 0,
    published = ""
)

class PostViewModel(application: Application) : AndroidViewModel(application) {
    // упрощённый вариант
    private val repository: PostRepository =
        PostRepositoryImpl(AppDb.getInstance(context = application).postDao())

    val data: LiveData<FeedModel> = repository.data.map(::FeedModel)
    private val _dataState = MutableLiveData<FeedModelState>()
    val dataState: LiveData<FeedModelState>
        get() = _dataState

    private val edited = MutableLiveData(empty)
    private val _postCreated = SingleLiveEvent<Unit>()
    val postCreated: LiveData<Unit>
        get() = _postCreated
//    private val _pendingLikeId = MutableLiveData<Long?>()
//    val pendingLikeId: LiveData<Long?> = _pendingLikeId
//    private val _pendingDislikeId = MutableLiveData<Long?>()
//    val pendingDislikeId: LiveData<Long?> = _pendingDislikeId

    private val _pendingRemoveId = MutableLiveData<Long?>()
    val pendingRemoveId: LiveData<Long?> = _pendingRemoveId
    private val _pendingSaveId = MutableLiveData<Long?>()
    val pendingSaveId: LiveData<Long?> = _pendingSaveId

    init {
        loadPosts()
    }

    fun loadPosts() = viewModelScope.launch {
        try {
            _dataState.value = FeedModelState(loading = true)
            repository.getAll()
            _dataState.value = FeedModelState()
        } catch (e: Exception) {
            _dataState.value = FeedModelState(error = true)
        }
    }

    fun refreshPosts() = viewModelScope.launch {
        try {
            _dataState.value = FeedModelState(refreshing = true)
            repository.getAll()
            _dataState.value = FeedModelState()
        } catch (e: Exception) {
            _dataState.value = FeedModelState(error = true)
        }
    }

    fun save() {
        edited.value?.let { post ->
            viewModelScope.launch {
                try {
                    repository.save(post)
                    _pendingSaveId.value = null
                    _postCreated.value = Unit
                } catch (e: Exception) {
                    _dataState.value = FeedModelState(error = true)
                    if (post.id <= 0) {
                        _pendingSaveId.value = post.id//.takeIf { it <= 0 }
                    }
                }
            }
        }
        edited.value = empty
    }

    fun edit(post: Post) {
        edited.value = post
    }

    fun changeContent(content: String) {
        val text = content.trim()
        if (edited.value?.content == text) return
        edited.value = edited.value?.copy(content = text)
    }

    fun likeById(id: Long) {
        viewModelScope.launch {
            try {
                repository.likeById(id)
//                _pendingLikeId.value = null
            } catch (e: Exception) {
                _dataState.value = FeedModelState(error = true)
//                _pendingLikeId.value = id
            }
        }
    }

    fun dislikeById(id: Long) {
        viewModelScope.launch {
            try {
                repository.dislikeById(id)
//                _pendingDislikeId.value = null
            } catch (e: Exception) {
                _dataState.value = FeedModelState(error = true)
//                _pendingDislikeId.value = id
            }
        }
    }

    fun removeById(id: Long) {
        viewModelScope.launch {
            try {
                repository.removeById(id)
                _pendingRemoveId.value = null
            } catch (e: Exception) {
                _dataState.value = FeedModelState(error = true)
                _pendingRemoveId.value = id
            }
        }
    }

    fun retryPendingAction() {
//        _pendingLikeId.value?.let { id ->
//            _pendingLikeId.value = null
//            likeById(id)
//        }
//        _pendingDislikeId.value?.let { id ->
//            _pendingDislikeId.value = null
//            dislikeById(id)
//        }
        _pendingRemoveId.value?.let { id ->
            _pendingRemoveId.value = null
            removeById(id)
        }
        _pendingSaveId.value?.let { localId ->
            _pendingSaveId.value = null
            viewModelScope.launch {
                try {
                    // получаем пост из БД
                    val entity = repository.getPostById(localId)
                    if (entity != null) {
                        repository.save(entity.toDto())

                    }
                } catch (e: Exception) {
                    _dataState.value = FeedModelState(error = true)
                    _pendingSaveId.value = localId
                }
            }
        }
    }
    // Опционально: метод для очистки старых pending-постов
    fun clearPendingPosts() {
        viewModelScope.launch {
            // Можно добавить метод в репозиторий для очистки старых/ошибочных постов
        }
    }
}
