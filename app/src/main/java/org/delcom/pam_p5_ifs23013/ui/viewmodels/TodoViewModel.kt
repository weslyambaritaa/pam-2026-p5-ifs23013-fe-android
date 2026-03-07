package org.delcom.pam_p5_ifs23013.ui.viewmodels

import androidx.annotation.Keep
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import org.delcom.pam_p5_ifs23013.network.todos.data.RequestTodo
import org.delcom.pam_p5_ifs23013.network.todos.data.RequestUserChange
import org.delcom.pam_p5_ifs23013.network.todos.data.RequestUserChangePassword
import org.delcom.pam_p5_ifs23013.network.todos.data.ResponseTodoData
import org.delcom.pam_p5_ifs23013.network.todos.data.ResponseTodoStats
import org.delcom.pam_p5_ifs23013.network.todos.data.ResponseUserData
import org.delcom.pam_p5_ifs23013.network.todos.service.ITodoRepository
import javax.inject.Inject

sealed interface ProfileUIState {
    data class Success(val data: ResponseUserData) : ProfileUIState
    data class Error(val message: String) : ProfileUIState
    object Loading : ProfileUIState
}

sealed interface TodosUIState {
    data class Success(val data: List<ResponseTodoData>, val isLastPage: Boolean) : TodosUIState
    data class Error(val message: String) : TodosUIState
    object Loading : TodosUIState
}

sealed interface StatsUIState {
    data class Success(val data: ResponseTodoStats) : StatsUIState
    data class Error(val message: String) : StatsUIState
    object Loading : StatsUIState
}

sealed interface TodoUIState {
    data class Success(val data: ResponseTodoData) : TodoUIState
    data class Error(val message: String) : TodoUIState
    object Loading : TodoUIState
}

sealed interface TodoActionUIState {
    data class Success(val message: String) : TodoActionUIState
    data class Error(val message: String) : TodoActionUIState
    object Loading : TodoActionUIState
}

data class UIStateTodo(
    val profile: ProfileUIState = ProfileUIState.Loading,
    val todos: TodosUIState = TodosUIState.Loading,
    val stats: StatsUIState = StatsUIState.Loading,
    var todo: TodoUIState = TodoUIState.Loading,
    var todoAdd: TodoActionUIState = TodoActionUIState.Loading,
    var todoChange: TodoActionUIState = TodoActionUIState.Loading,
    var todoDelete: TodoActionUIState = TodoActionUIState.Loading,
    var todoChangeCover: TodoActionUIState = TodoActionUIState.Loading,
    var userChange: TodoActionUIState = TodoActionUIState.Loading,
    var userPhotoChange: TodoActionUIState = TodoActionUIState.Loading
)

@HiltViewModel
@Keep
class TodoViewModel @Inject constructor(
    private val repository: ITodoRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(UIStateTodo())
    val uiState = _uiState.asStateFlow()

    // Pagination Variables
    private var currentPage = 1
    private val perPage = 10
    private var isLastPage = false
    private var _todosList = mutableListOf<ResponseTodoData>()

    // Filter Variables
    private var currentSearch: String? = null
    private var currentIsDone: Boolean? = null
    private var currentUrgency: String? = null
    private var isLoadingPagination = false

    fun getProfile(authToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(profile = ProfileUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.getUserMe(authToken)
                }.fold(
                    onSuccess = { if (it.status == "success") ProfileUIState.Success(it.data!!.user) else ProfileUIState.Error(it.message) },
                    onFailure = { ProfileUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(profile = tmpState)
            }
        }
    }

    fun putUserMe(authToken: String, name: String, username: String, about: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(userChange = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putUserMe(authToken, RequestUserChange(name, username, about))
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(userChange = tmpState)
            }
        }
    }

    // Tambahan Fitur Update Password
    fun putUserMePassword(authToken: String, password: String, newPassword: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(userChange = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putUserMePassword(authToken, RequestUserChangePassword(newPassword, password))
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(userChange = tmpState)
            }
        }
    }

    fun putUserMePhoto(authToken: String, file: MultipartBody.Part) {
        viewModelScope.launch {
            _uiState.update { it.copy(userPhotoChange = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putUserMePhoto(authToken, file)
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(userPhotoChange = tmpState)
            }
        }
    }

    fun getTodoStats(authToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(stats = StatsUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.getTodoStats(authToken)
                }.fold(
                    onSuccess = {
                        // Perbaikan: unpack response message
                        if (it.status == "success" && it.data != null) {
                            StatsUIState.Success(it.data)
                        } else {
                            StatsUIState.Error(it.message)
                        }
                    },
                    onFailure = { StatsUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(stats = tmpState)
            }
        }
    }

    // Refresh atau Inisiasi Load
    fun getAllTodos(
        authToken: String,
        search: String? = null,
        isDone: Boolean? = null,
        urgency: String? = null,
        isRefresh: Boolean = true
    ) {
        if (isRefresh) {
            currentPage = 1
            isLastPage = false
            _todosList.clear()
            currentSearch = search
            currentIsDone = isDone
            currentUrgency = urgency
        }

        if (isLoadingPagination || isLastPage) return

        viewModelScope.launch {
            if (isRefresh) _uiState.update { it.copy(todos = TodosUIState.Loading) }
            isLoadingPagination = true

            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.getTodos(authToken, currentSearch, currentPage, perPage, currentIsDone, currentUrgency)
                }.fold(
                    onSuccess = {
                        if (it.status == "success") {
                            val newTodos = it.data!!.todos
                            if (newTodos.size < perPage) {
                                isLastPage = true
                            }
                            _todosList.addAll(newTodos)
                            currentPage++
                            TodosUIState.Success(_todosList.toList(), isLastPage)
                        } else {
                            TodosUIState.Error(it.message)
                        }
                    },
                    onFailure = {
                        TodosUIState.Error(it.message ?: "Unknown error")
                    }
                )
                isLoadingPagination = false
                state.copy(todos = tmpState)
            }
        }
    }

    // Memuat page selanjutnya saat discroll kebawah
    fun loadNextPage(authToken: String) {
        if (!isLastPage && !isLoadingPagination) {
            getAllTodos(authToken, currentSearch, currentIsDone, currentUrgency, false)
        }
    }

    fun postTodo(authToken: String, title: String, description: String, urgency: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(todoAdd = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.postTodo(authToken, RequestTodo(title, description, false, urgency))
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todoAdd = tmpState)
            }
        }
    }

    fun getTodoById(authToken: String, todoId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(todo = TodoUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.getTodoById(authToken, todoId)
                }.fold(
                    onSuccess = { if (it.status == "success") TodoUIState.Success(it.data!!.todo) else TodoUIState.Error(it.message) },
                    onFailure = { TodoUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todo = tmpState)
            }
        }
    }

    fun putTodo(authToken: String, todoId: String, title: String, description: String, isDone: Boolean, urgency: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(todoChange = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putTodo(authToken, todoId, RequestTodo(title, description, isDone, urgency))
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todoChange = tmpState)
            }
        }
    }

    fun putTodoCover(authToken: String, todoId: String, file: MultipartBody.Part) {
        viewModelScope.launch {
            _uiState.update { it.copy(todoChangeCover = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putTodoCover(authToken, todoId, file)
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todoChangeCover = tmpState)
            }
        }
    }

    fun deleteTodo(authToken: String, todoId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(todoDelete = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.deleteTodo(authToken, todoId)
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todoDelete = tmpState)
            }
        }
    }

    fun resetActionStates() {
        _uiState.update {
            it.copy(
                todoAdd = TodoActionUIState.Loading,
                todoChange = TodoActionUIState.Loading,
                todoDelete = TodoActionUIState.Loading,
                todoChangeCover = TodoActionUIState.Loading,
                userChange = TodoActionUIState.Loading,
                userPhotoChange = TodoActionUIState.Loading
            )
        }
    }
}