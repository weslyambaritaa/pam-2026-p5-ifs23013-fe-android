package org.delcom.pam_p5_ifs23013.network.todos.data

import kotlinx.serialization.Serializable

@Serializable
data class RequestUserChange (
    val name: String,
    val username: String,

    // [NEW] Tambahan properti untuk mengirimkan pembaruan informasi Tentang
    val about: String? = null
)

@Serializable
data class RequestUserChangePassword (
    val newPassword: String,
    val password: String
)