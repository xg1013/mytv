package com.mytv.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class EpgProgram(
    val channel: String,
    val title: String,
    val start: Long,
    val stop: Long,
    val description: String? = null
)
