package org.delcom.pam_p5_ifs23013.network.todos.data

import kotlinx.serialization.Serializable

@Serializable
data class RequestTodo (
    val title: String,
    val description: String,
    val isDone: Boolean = false,

    // [NEW] Tambahan properti untuk mengirimkan data level urgensi ke server
    val urgency: String = "low"
)