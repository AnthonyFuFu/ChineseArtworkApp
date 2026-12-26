package com.anthonyfu.model

import kotlinx.serialization.Serializable

/** 登入中的帳號，會員與藝術家共用；圖片是後端的路徑，沒有時為 null。 */
@Serializable
data class Member(
    /** member 或 artist。 */
    val kind: String,
    val account: String,
    val name: String,
    val email: String,
    /** 藝術家的貢獻以姓名統計，不能自行改名。 */
    val canRename: Boolean,
    val avatarUrl: String? = null,
    val seals: Seals = Seals(),
) {
    val isArtist get() = kind == "artist"

    /** 會員與藝術家可能有相同的帳號名稱。 */
    val id get() = "$kind:$account"
}

@Serializable
data class Seals(val opening: String? = null, val corner: String? = null, val studio: String? = null, val name: String? = null) {
    operator fun get(kind: SealKind) = when (kind) {
        SealKind.OPENING -> opening
        SealKind.CORNER -> corner
        SealKind.STUDIO -> studio
        SealKind.NAME -> name
    }
}

/** 四種印章；slot 是後端 API 的名稱。 */
enum class SealKind(val slot: String, val label: String, val hint: String) {
    OPENING("opening", "引首章", "第 1、2 格之間的右側"),
    CORNER("corner", "壓角章", "倒數第 2、3 格之間的右側"),
    STUDIO("studio", "落款章", "齋號或字號，在落款的最後"),
    NAME("name", "姓名章", "在落款章的下方"),
}
