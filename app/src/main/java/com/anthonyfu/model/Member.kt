package com.anthonyfu.model

import kotlinx.serialization.Serializable

/** 個人資料。 */
@Serializable
data class Member(
    val displayName: String = "李小明",
    val fullName: String = "李小明",
    val email: String = "xiaoming.li@example.com",
    /** 256×256 JPEG 的 Base64；沒有則顯示名字首字。 */
    val avatar: String? = null,
)
