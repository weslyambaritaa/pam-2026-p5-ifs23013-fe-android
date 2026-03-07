package org.delcom.pam_p5_ifs23013.ui.viewmodels

import android.util.Log
import androidx.annotation.Keep
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.delcom.pam_p5_ifs23013.network.todos.data.RequestUserChange
import org.delcom.pam_p5_ifs23013.network.todos.data.RequestUserChangePassword
import org.delcom.pam_p5_ifs23013.network.todos.data.RequestTodo
import org.delcom.pam_p5_ifs23013.network.todos.data.ResponseTodoData
import org.delcom.pam_p5_ifs23013.network.todos.data.ResponseTodoSummaryData // [NEW] Import untuk summary
import org.delcom.pam_p5_ifs23013.network.todos.data.ResponseUserData
import org.delcom.pam_p5_ifs23013.network.todos.service.ITodoRepository
import javax.inject.Inject

sealed interface ProfileUIState {
    data class Success(val data: ResponseUserData) : ProfileUIState
    data class Error(val message: String) : ProfileUIState
    object Loading : ProfileUIState
}

sealed interface TodosUIState {
    data class Success(val data: List<ResponseTodoData>) : TodosUIState
    data class Error(val message: String) : TodosUIState
    object Loading : TodosUIState
}

// [NEW] Sealed interface untuk menangani state dari Summary Todo
sealed interface TodoSummaryUIState {
    data class Success(val data: ResponseTodoSummaryData) : TodoSummaryUIState
    data class Error(val message: String) : TodoSummaryUIState
    object Loading : TodoSummaryUIState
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
    val summary: TodoSummaryUIState = TodoSummaryUIState.Loading, // [NEW] State untuk summary
    var todo: TodoUIState = TodoUIState.Loading,
    var todoAdd: TodoActionUIState = TodoActionUIState.Loading,
    var todoChange: TodoActionUIState = TodoActionUIState.Loading,
    var todoDelete: TodoActionUIState = TodoActionUIState.Loading,
    var todoChangeCover: TodoActionUIState = TodoActionUIState.Loading,
    var profileChange: TodoActionUIState = TodoActionUIState.Loading,
    var passwordChange: TodoActionUIState = TodoActionUIState.Loading,
    var photoChange: TodoActionUIState = TodoActionUIState.Loading
)

@HiltViewModel
@Keep
class TodoViewModel @Inject constructor(
    private val repository: ITodoRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(UIStateTodo())
    val uiState = _uiState.asStateFlow()

    fun getProfile(authToken: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    profile = ProfileUIState.Loading
                )
            }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.getUserMe(authToken)
                }.fold(
                    onSuccess = {
                        if (it.status == "success") {
                            ProfileUIState.Success(it.data!!.user)
                        } else {
                            ProfileUIState.Error(it.message)
                        }
                    },
                    onFailure = {
                        ProfileUIState.Error(it.message ?: "Unknown error")
                    }
                )

                it.copy(
                    profile = tmpState
                )
            }
        }
    }

    // [MODIFIED] Tambahkan parameter untuk filter dan pagination
    fun getAllTodos(
        authToken: String,
        search: String? = null,
        page: Int? = null,
        perPage: Int? = null,
        filter: String? = null,
        urgency: String? = null
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    todos = TodosUIState.Loading
                )
            }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.getTodos(authToken, search, page, perPage, filter, urgency)
                }.fold(
                    onSuccess = {
                        if (it.status == "success") {
                            TodosUIState.Success(it.data!!.todos)
                        } else {
                            TodosUIState.Error(it.message)
                        }
                    },
                    onFailure = {
                        TodosUIState.Error(it.message ?: "Unknown error")
                    }
                )

                it.copy(
                    todos = tmpState
                )
            }
        }
    }

    // [NEW] Fungsi untuk mengambil data Summary dari backend
    fun getTodosSummary(authToken: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    summary = TodoSummaryUIState.Loading
                )
            }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.getTodosSummary(authToken)
                }.fold(
                    onSuccess = {
                        if (it.status == "success") {
                            TodoSummaryUIState.Success(it.data!!.summary)
                        } else {
                            TodoSummaryUIState.Error(it.message)
                        }
                    },
                    onFailure = {
                        TodoSummaryUIState.Error(it.message ?: "Unknown error")
                    }
                )

                it.copy(
                    summary = tmpState
                )
            }
        }
    }

    // [MODIFIED] Tambahkan parameter file (opsional/nullable)
    fun postTodo(
        authToken: String,
        title: String,
        description: String,
        urgency: String = "low",
        file: MultipartBody.Part? = null
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(todoAdd = TodoActionUIState.Loading)
            }
            _uiState.update { state ->
                val tmpState = runCatching {
                    // Langkah 1: Kirim data teks Todo
                    val response = repository.postTodo(
                        authToken = authToken,
                        RequestTodo(
                            title = title,
                            description = description,
                            urgency = urgency
                        )
                    )

                    // Langkah 2: Jika berhasil buat Todo DAN ada file foto, langsung upload cover-nya
                    if (response.status == "success" && file != null) {
                        // AMAN: Mengambil ID Todo yang baru dibuat.
                        // (Asumsi data class ResponseTodoAdd memiliki struktur: val todo: ResponseTodoData)
                        val newTodoId = response.data?.todoId

                        if (newTodoId != null) {
                            repository.putTodoCover(
                                authToken = authToken,
                                todoId = newTodoId,
                                file = file
                            )
                        }
                    }

                    response // Kembalikan response awal
                }.fold(
                    onSuccess = {
                        if (it.status == "success") {
                            TodoActionUIState.Success(it.message)
                        } else {
                            TodoActionUIState.Error(it.message)
                        }
                    },
                    onFailure = {
                        TodoActionUIState.Error(it.message ?: "Unknown error")
                    }
                )

                state.copy(todoAdd = tmpState)
            }
        }
    }

    fun getTodoById(authToken: String, todoId: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    todo = TodoUIState.Loading
                )
            }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.getTodoById(authToken, todoId)
                }.fold(
                    onSuccess = {
                        if (it.status == "success") {
                            TodoUIState.Success(it.data!!.todo)
                        } else {
                            TodoUIState.Error(it.message)
                        }
                    },
                    onFailure = {
                        TodoUIState.Error(it.message ?: "Unknown error")
                    }
                )

                it.copy(
                    todo = tmpState
                )
            }
        }
    }

    fun putTodo(
        authToken: String,
        todoId: String,
        title: String,
        description: String,
        isDone: Boolean,
        urgency: String = "low" // [NEW] Parameter urgensi ditambahkan
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    todoChange = TodoActionUIState.Loading
                )
            }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.putTodo(
                        authToken = authToken,
                        todoId = todoId,
                        RequestTodo(
                            title = title,
                            description = description,
                            isDone = isDone,
                            urgency = urgency // [NEW] Kirim ke request
                        )
                    )
                }.fold(
                    onSuccess = {
                        if (it.status == "success") {
                            TodoActionUIState.Success(it.message)
                        } else {
                            TodoActionUIState.Error(it.message)
                        }
                    },
                    onFailure = {
                        TodoActionUIState.Error(it.message ?: "Unknown error")
                    }
                )

                it.copy(
                    todoChange = tmpState
                )
            }
        }
    }

    fun putTodoCover(
        authToken: String,
        todoId: String,
        file: MultipartBody.Part
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    todoChangeCover = TodoActionUIState.Loading
                )
            }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.putTodoCover(
                        authToken = authToken,
                        todoId = todoId,
                        file = file
                    )
                }.fold(
                    onSuccess = {
                        if (it.status == "success") {
                            TodoActionUIState.Success(it.message)
                        } else {
                            TodoActionUIState.Error(it.message)
                        }
                    },
                    onFailure = {
                        TodoActionUIState.Error(it.message ?: "Unknown error")
                    }
                )

                it.copy(
                    todoChangeCover = tmpState
                )
            }
        }
    }

    fun putUserMe(authToken: String, name: String, username: String, about: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(profileChange = TodoActionUIState.Loading) }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.putUserMe(authToken, RequestUserChange(name, username, about))
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                it.copy(profileChange = tmpState)
            }
        }
    }

    fun putUserMePassword(authToken: String, password: String, newPassword: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(passwordChange = TodoActionUIState.Loading) }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.putUserMePassword(authToken, RequestUserChangePassword(newPassword, password))
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                it.copy(passwordChange = tmpState)
            }
        }
    }

    fun putUserMePhoto(authToken: String, file: MultipartBody.Part) {
        viewModelScope.launch {
            _uiState.update { it.copy(photoChange = TodoActionUIState.Loading) }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.putUserMePhoto(authToken, file)
                }.fold(
                    onSuccess = { if (it.status == "success") TodoActionUIState.Success(it.message) else TodoActionUIState.Error(it.message) },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                it.copy(photoChange = tmpState)
            }
        }
    }



    fun deleteTodo(authToken: String, todoId: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    todoDelete = TodoActionUIState.Loading
                )
            }
            _uiState.update { it ->
                val tmpState = runCatching {
                    repository.deleteTodo(
                        authToken = authToken,
                        todoId = todoId
                    )
                }.fold(
                    onSuccess = {
                        if (it.status == "success") {
                            TodoActionUIState.Success(it.message)
                        } else {
                            TodoActionUIState.Error(it.message)
                        }
                    },
                    onFailure = {
                        TodoActionUIState.Error(it.message ?: "Unknown error")
                    }
                )

                it.copy(
                    todoDelete = tmpState
                )
            }
        }
    }
}

