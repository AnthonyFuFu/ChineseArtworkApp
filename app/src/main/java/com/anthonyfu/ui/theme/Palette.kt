package com.anthonyfu.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** 一個色調的所有顏色；數值與網站、iOS App 相同，預設為橘色調（朱砂）。 */
@Immutable
data class Palette(
    val paper: Color = Color(0xfff4f1eb),
    val ink: Color = Color(0xff1d1d1f),
    val ink2: Color = Color(0xff4a4a4f),
    val ink3: Color = Color(0xff86868b),
    val seal: Color = Color(0xffb4412e),
    val sealStrong: Color = Color(0xff9a3424),
    val onSeal: Color = Color.White,
    val danger: Color = Color(0xffc0312b),
    val glow2: Color = Color(0xffb8893b),
    val glow3: Color = Color(0xff3f7f6e),
    val heroFrom: Color = Color(0xff2b2622),
    val heroTo: Color = Color(0xff14110f),
    val heroGlow1: Color = Color(0xffb8893b),
    val heroGlow2: Color = Color(0xffb4412e),
    val heroEdge: Color = Color.Transparent,
    val heroButton: Color = Color.White,
    val surface: Color = Color.White,
    val surfaceMuted: Color = Color(0xfff8f6f2),
    val surfaceSunken: Color = Color(0x0a000000),
    val hairline: Color = Color(0x14000000),
    val hairlineStrong: Color = Color(0x24000000),
    val isDark: Boolean = false,
)

/** 不隨色調改變的紙色與墨色。 */
object Pigment {
    val ink = Color(0xff1d1d1f)
    val slip = Color(0xfff7f3ea)
    val sheet = Color(0xfffbf8f1)

    /** 春聯紅紙與灑金。 */
    val festive = Color(0xffc9252b)
    val goldLeaf = Color(0xfff6cf6b)
}

/** 整個 App 的色調。 */
enum class Tone(val label: String, val pigment: String, val palette: Palette) {
    LIGHT("橘色調", "朱砂", Palette()),
    WHITE(
        "白色調", "素白",
        Palette(
            paper = Color(0xfff6f6f7), surfaceMuted = Color(0xfff7f7f8),
            seal = Color(0xff3d3d42), sealStrong = Color(0xff1f1f23),
            glow2 = Color(0xff9698a0), glow3 = Color(0xffaaacb4),
            heroFrom = Color(0xff36363b), heroTo = Color(0xff17171a),
            heroGlow1 = Color(0xff9698a2), heroGlow2 = Color(0xff60626c),
        ),
    ),
    BLUE(
        "藍色調", "靛青",
        Palette(
            paper = Color(0xffedf2f8), surfaceMuted = Color(0xfff3f7fb),
            seal = Color(0xff2b5f9e), sealStrong = Color(0xff204a7e),
            glow2 = Color(0xff569ccc), glow3 = Color(0xff606cbe),
            heroFrom = Color(0xff1d2a3c), heroTo = Color(0xff0d131c),
            heroGlow1 = Color(0xff5496c8), heroGlow2 = Color(0xff2b5faa),
        ),
    ),
    PURPLE(
        "紫色調", "藤紫",
        Palette(
            paper = Color(0xfff3f0f9), surfaceMuted = Color(0xfff8f6fc),
            seal = Color(0xff6f4fa8), sealStrong = Color(0xff573b89),
            glow2 = Color(0xffba78be), glow3 = Color(0xff6070c4),
            heroFrom = Color(0xff2a2338), heroTo = Color(0xff130f1b),
            heroGlow1 = Color(0xffb274ba), heroGlow2 = Color(0xff6848ac),
        ),
    ),
    PINK(
        "粉色調", "桃粉",
        Palette(
            paper = Color(0xfffbf0f3), surfaceMuted = Color(0xfffdf6f8),
            seal = Color(0xffb83b66), sealStrong = Color(0xff982c52),
            glow2 = Color(0xffe89c80), glow3 = Color(0xffb080c8),
            heroFrom = Color(0xff38232b), heroTo = Color(0xff1a0f14),
            heroGlow1 = Color(0xffe29284), heroGlow2 = Color(0xffb83b66),
        ),
    ),

    /** 主色石綠，漸層與光暈帶入石青。 */
    MINERAL(
        "石青石綠", "青綠山水",
        Palette(
            paper = Color(0xffebf3f0), surfaceMuted = Color(0xfff3f8f6),
            seal = Color(0xff1f7a68), sealStrong = Color(0xff1d5c86),
            glow2 = Color(0xff2a6f9e), glow3 = Color(0xffb8964a),
            heroFrom = Color(0xff17302f), heroTo = Color(0xff0b1719),
            heroGlow1 = Color(0xff266ca0), heroGlow2 = Color(0xff1f8068),
        ),
    ),

    /** 墨黑底、象牙白文字，金色只用在線條、強調與光暈。 */
    DARK(
        "黑金色調", "墨金",
        Palette(
            paper = Color(0xff141315), ink = Color(0xfff3ecdd), ink2 = Color(0xffcfc6b4), ink3 = Color(0xff9b9281),
            seal = Color(0xffc8ae78), sealStrong = Color(0xffe0c892), onSeal = Color(0xff1a1508),
            danger = Color(0xfff0907f), glow2 = Color(0xffa68a52), glow3 = Color(0xff7a6334),
            heroFrom = Color(0xff2a231a), heroTo = Color(0xff0d0c0e),
            heroGlow1 = Color(0xffa88a52), heroGlow2 = Color(0xff68522c),
            heroEdge = Color(0x66c8ae78), heroButton = Color(0xffc8ae78),
            surface = Color(0xff1d1b1e), surfaceMuted = Color(0xff252226), surfaceSunken = Color(0x0ff3ecdd),
            hairline = Color(0x2ec8ae78), hairlineStrong = Color(0x5cc8ae78), isDark = true,
        ),
    ),
}
