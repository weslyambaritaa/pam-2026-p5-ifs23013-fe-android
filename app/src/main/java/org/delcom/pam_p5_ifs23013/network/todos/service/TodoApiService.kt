package org.delcom.pam_p5_ifs23013.network.todos.service

import okhttp3.MultipartBody
import org.delcom.pam_p5_ifs23013.network.data.ResponseMessage
import org.delcom.pam_p5_ifs23013.network.todos.data.*
import retrofit2.http.*

interface TodoApiService {
    // Auth
    @POST("auth/register")
    suspend fun postRegister(@Body request: RequestAuthRegister): ResponseMessage<ResponseAuthRegister?>

    @POST("auth/login")
    suspend fun postLogin(@Body request: RequestAuthLogin): ResponseMessage<ResponseAuthLogin?>

    @POST("auth/logout")
    suspend fun postLogout(@Body request: RequestAuthLogout): ResponseMessage<String?>

    @POST("auth/refresh-token")
    suspend fun postRefreshToken(@Body request: RequestAuthRefreshToken): ResponseMessage<ResponseAuthLogin?>

    // Users
    @GET("users/me")
    suspend fun getUserMe(@Header("Authorization") authToken: String): ResponseMessage<ResponseUser?>

    @PUT("users/me")
    suspend fun putUserMe(@Header("Authorization") authToken: String, @Body request: RequestUserChange): ResponseMessage<String?>

    @PUT("users/me/password")
    suspend fun putUserMePassword(@Header("Authorization") authToken: String, @Body request: RequestUserChangePassword): ResponseMessage<String?>

    @Multipart
    @PUT("users/me/photo")
    suspend fun putUserMePhoto(@Header("Authorization") authToken: String, @Part file: MultipartBody.Part): ResponseMessage<String?>

    // Todos
    @GET("todos")
    suspend fun getTodos(
        @Header("Authorization") authToken: String,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 10,
        @Query("isDone") isDone: Boolean? = null,
        @Query("urgency") urgency: String? = null
    ): ResponseMessage<ResponseTodos?>

    @GET("api/todos/stats") // Pastikan string url ini disesuaikan dengan yang sebelumnya sudah ada
    suspend fun getTodoStats(
        @Header("Authorization") token: String
    ): ResponseMessage<ResponseTodoStats?>
    @POST("todos")
    suspend fun postTodo(@Header("Authorization") authToken: String, @Body request: RequestTodo): ResponseMessage<ResponseTodoAdd?>

    @GET("todos/{todoId}")
    suspend fun getTodoById(@Header("Authorization") authToken: String, @Path("todoId") todoId: String): ResponseMessage<ResponseTodo?>

    @PUT("todos/{todoId}")
    suspend fun putTodo(@Header("Authorization") authToken: String, @Path("todoId") todoId: String, @Body request: RequestTodo): ResponseMessage<String?>

    @Multipart
    @PUT("todos/{todoId}/cover")
    suspend fun putTodoCover(@Header("Authorization") authToken: String, @Path("todoId") todoId: String, @Part file: MultipartBody.Part): ResponseMessage<String?>

    @DELETE("todos/{todoId}")
    suspend fun deleteTodo(@Header("Authorization") authToken: String, @Path("todoId") todoId: String): ResponseMessage<String?>


}