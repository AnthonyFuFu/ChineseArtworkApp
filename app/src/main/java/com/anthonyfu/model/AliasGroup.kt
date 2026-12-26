package com.anthonyfu.model

import kotlinx.serialization.Serializable

/** 指同一段時間的雅稱。 */
@Serializable
data class AliasGroup(
    /** 農曆月份（一月），或季節、其他。 */
    val period: String,
    /** 所指的時間：一月、一月節氣、一月初一、春季。 */
    val title: String,
    val names: List<Alias>,
) {
    @Serializable
    data class Alias(val name: String, val note: String? = null)
}
