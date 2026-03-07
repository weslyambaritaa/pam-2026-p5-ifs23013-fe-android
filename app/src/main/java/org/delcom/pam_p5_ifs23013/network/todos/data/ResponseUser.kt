package org.delcom.pam_p5_ifs23013.network.todos.data

import kotlinx.serialization.Serializable

@Serializable
data class ResponseUser (
    val user: ResponseUserData
)

@Serializable
data class ResponseUserData(
    val id: String,
    val name: String,
    val username: String,

    // [NEW] Tambahan properti untuk menampung URL foto profil dan informasi Tentang
    val photo: String? = null,
    val about: String? = null,

    val createdAt: String,
    val updatedAt: String
)