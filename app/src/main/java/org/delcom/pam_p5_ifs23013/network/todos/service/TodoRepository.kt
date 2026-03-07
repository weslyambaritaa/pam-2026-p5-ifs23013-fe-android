package org.delcom.pam_p5_ifs23013.network.todos.service

import okhttp3.MultipartBody
import org.delcom.pam_p5_ifs23013.helper.SuspendHelper
import org.delcom.pam_p5_ifs23013.network.data.ResponseMessage
import org.delcom.pam_p5_ifs23013.network.todos.data.*

class TodoRepository(private val apiService: TodoApiService) : ITodoRepository {

    // Auth ...
    override suspend fun postRegister(request: RequestAuthRegister) = SuspendHelper.safeApiCall { apiService.postRegister(request) }
    override suspend fun postLogin(request: RequestAuthLogin) = SuspendHelper.safeApiCall { apiService.postLogin(request) }
    override suspend fun postLogout(request: RequestAuthLogout) = SuspendHelper.safeApiCall { apiService.postLogout(request) }
    override suspend fun postRefreshToken(request: RequestAuthRefreshToken) = SuspendHelper.safeApiCall { apiService.postRefreshToken(request) }

    // Users ...
    override suspend fun getUserMe(authToken: String) = SuspendHelper.safeApiCall { apiService.getUserMe("Bearer $authToken") }
    override suspend fun putUserMe(authToken: String, request: RequestUserChange) = SuspendHelper.safeApiCall { apiService.putUserMe("Bearer $authToken", request) }
    override suspend fun putUserMePassword(authToken: String, request: RequestUserChangePassword) = SuspendHelper.safeApiCall { apiService.putUserMePassword("Bearer $authToken", request) }
    override suspend fun putUserMePhoto(authToken: String, file: MultipartBody.Part) = SuspendHelper.safeApiCall { apiService.putUserMePhoto("Bearer $authToken", file) }

    // Todos ...
    override suspend fun getTodos(
        authToken: String, search: String?, page: Int, perPage: Int, isDone: Boolean?, urgency: String?
    ): ResponseMessage<ResponseTodos?> {
        return SuspendHelper.safeApiCall { apiService.getTodos("Bearer $authToken", search, page, perPage, isDone, urgency) }
    }

    override suspend fun getTodoStats(token: String): ResponseMessage<ResponseTodoStats?> {
        // Ubah todoApiService menjadi apiService
        return apiService.getTodoStats(token)
    }

    override suspend fun postTodo(authToken: String, request: RequestTodo) = SuspendHelper.safeApiCall { apiService.postTodo("Bearer $authToken", request) }
    override suspend fun getTodoById(authToken: String, todoId: String) = SuspendHelper.safeApiCall { apiService.getTodoById("Bearer $authToken", todoId) }
    override suspend fun putTodo(authToken: String, todoId: String, request: RequestTodo) = SuspendHelper.safeApiCall { apiService.putTodo("Bearer $authToken", todoId, request) }
    override suspend fun putTodoCover(authToken: String, todoId: String, file: MultipartBody.Part) = SuspendHelper.safeApiCall { apiService.putTodoCover("Bearer $authToken", todoId, file) }
    override suspend fun deleteTodo(authToken: String, todoId: String) = SuspendHelper.safeApiCall { apiService.deleteTodo("Bearer $authToken", todoId) }
}