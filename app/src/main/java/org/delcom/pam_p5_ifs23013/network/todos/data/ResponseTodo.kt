package org.delcom.pam_p5_ifs23013.network.todos.data

import kotlinx.serialization.Serializable

@Serializable
data class ResponseTodos (
    val todos: List<ResponseTodoData>
)

@Serializable
data class ResponseTodo (
    val todo: ResponseTodoData
)

@Serializable
data class ResponseTodoData(
    val id: String = "",
    val userId: String = "",
    val title: String,
    val description: String,
    val isDone: Boolean = false,
    val cover: String? = null,

    // [NEW] Menambahkan properti urgency yang dikirim dari backend
    val urgency: String = "low",

    val createdAt: String = "",
    var updatedAt: String = ""
)

@Serializable
data class ResponseTodoAdd (
    val todoId: String
)

// [NEW] Kelas untuk menampung data dari endpoint GET /todos/summary
@Serializable
data class ResponseTodoSummary(
    val summary: ResponseTodoSummaryData
)

@Serializable
data class ResponseTodoSummaryData(
    val total: Long = 0,
    val selesai: Long = 0,
    val belumSelesai: Long = 0
)