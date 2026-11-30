package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.BrushedBrass
import com.example.ui.theme.CobaltSlate
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.TerracottaRed

enum class GameId {
    TIC_TAC_TOE,
    CONNECT_FOUR,
    CHECKERS,
    CHESS,
    REVERSI,
    BATTLESHIP,
    DOTS_AND_BOXES,
    MANKALA,
    GOMOKU,
    NIM,
    HEX,
    DOMINO,
    MEMORY_DUEL,
    MINESWEEPER_DUEL,
    DICE_DUEL,
    AIR_HOCKEY,
    TABLE_TENNIS,
    FINGER_SOCCER,
    ARTILLERY_DUEL,
    REFLEX_DUEL
}

enum class GameCategory(val labelUz: String) {
    ALL("Barchasi"),
    BOARD("Stol oʻyinlari"),
    STRATEGY("Strategiya"),
    ARCADE("Tezkor va Sport")
}

enum class BackdropStyle(@DrawableRes val drawableRes: Int) {
    WOOD_BOARD(R.drawable.img_bg_wood_board),
    EMERALD_FELT(R.drawable.img_bg_emerald_felt),
    SLATE_ARENA(R.drawable.img_bg_slate_arena),
    TURF_PITCH(R.drawable.img_bg_turf_pitch)
}

data class GameInfo(
    val id: GameId,
    val titleUz: String,
    val shortTagUz: String,
    val descriptionUz: String,
    val category: GameCategory,
    val backdrop: BackdropStyle,
    val accentColor: Color
)

object GameCatalog {
    val allGames: List<GameInfo> = listOf(
        GameInfo(
            id = GameId.TIC_TAC_TOE,
            titleUz = "X va O",
            shortTagUz = "Klassik • 3x3 / 5x5",
            descriptionUz = "Yogʻoch taxtada X va O belgilarini ketma-ket joylashtirib, raqibdan oldin chiziq hosil qiling.",
            category = GameCategory.BOARD,
            backdrop = BackdropStyle.WOOD_BOARD,
            accentColor = TerracottaRed
        ),
        GameInfo(
            id = GameId.CONNECT_FOUR,
            titleUz = "Toʻrtta Ketma-Ket",
            shortTagUz = "Mantiqiy • 7x6",
            descriptionUz = "Toshlarni ustunlarga tashlab gorizontal, vertikal yoki diagonal boʻylab 4 ta ketma-ketlik yigʻing.",
            category = GameCategory.BOARD,
            backdrop = BackdropStyle.WOOD_BOARD,
            accentColor = BrushedBrass
        ),
        GameInfo(
            id = GameId.CHECKERS,
            titleUz = "Shashka",
            shortTagUz = "Klassik • 8x8",
            descriptionUz = "Raqib donalarini sakrab yengib, damka darajasiga yeting va taxtani egallang.",
            category = GameCategory.BOARD,
            backdrop = BackdropStyle.WOOD_BOARD,
            accentColor = TerracottaRed
        ),
        GameInfo(
            id = GameId.CHESS,
            titleUz = "Shaxmat",
            shortTagUz = "Turnir • 8x8",
            descriptionUz = "Toʻliq shaxmat qoidalari bilan shohni himoya qiling va raqibga mot qoʻying.",
            category = GameCategory.STRATEGY,
            backdrop = BackdropStyle.WOOD_BOARD,
            accentColor = EspressoAccent
        ),
        GameInfo(
            id = GameId.REVERSI,
            titleUz = "Reversi",
            shortTagUz = "Strategiya • 8x8",
            descriptionUz = "Yashil movut stolda raqib toshlarini oʻrab olib, oʻz rangingizga aylantiring.",
            category = GameCategory.STRATEGY,
            backdrop = BackdropStyle.EMERALD_FELT,
            accentColor = ForestEmerald
        ),
        GameInfo(
            id = GameId.BATTLESHIP,
            titleUz = "Dengiz Jangi",
            shortTagUz = "Taktika • Flot",
            descriptionUz = "Kemalaringizni yashirin joylashtiring va koordinatalar boʻyicha raqib flotini choʻktiring.",
            category = GameCategory.STRATEGY,
            backdrop = BackdropStyle.SLATE_ARENA,
            accentColor = CobaltSlate
        ),
        GameInfo(
            id = GameId.DOTS_AND_BOXES,
            titleUz = "Nuqtalar va Chiziqlar",
            shortTagUz = "Zehniy • Katak",
            descriptionUz = "Nuqtalarni chiziqlar bilan tutashtirib kvadrat yoping va qoʻshimcha yurish oling.",
            category = GameCategory.BOARD,
            backdrop = BackdropStyle.SLATE_ARENA,
            accentColor = CobaltSlate
        ),
        GameInfo(
            id = GameId.MANKALA,
            titleUz = "Mankala",
            shortTagUz = "Qadimiy • Toshlar",
            descriptionUz = "Oʻyilgan yogʻoch chuqurchalarga daryo toshlarini taqsimlab xazinangizni toʻldiring.",
            category = GameCategory.STRATEGY,
            backdrop = BackdropStyle.WOOD_BOARD,
            accentColor = BrushedBrass
        ),
        GameInfo(
            id = GameId.GOMOKU,
            titleUz = "Beshlik (Gomoku)",
            shortTagUz = "Sharqona • 11x11",
            descriptionUz = "Ketma-ket 5 ta qora yoki oq toshni bir chiziqqa terish uchun taktik kurash.",
            category = GameCategory.STRATEGY,
            backdrop = BackdropStyle.WOOD_BOARD,
            accentColor = EspressoAccent
        ),
        GameInfo(
            id = GameId.NIM,
            titleUz = "Toshlar Oʻyini (Nim)",
            shortTagUz = "Matematik • Qatorlar",
            descriptionUz = "Har yurishda bitta qatordan istagancha tosh oling. Oxirgi toshni olgan gʻolib!",
            category = GameCategory.STRATEGY,
            backdrop = BackdropStyle.SLATE_ARENA,
            accentColor = BrushedBrass
        ),
        GameInfo(
            id = GameId.HEX,
            titleUz = "Olti Burchak (Hex)",
            shortTagUz = "Tarmoq • 7x7",
            descriptionUz = "Olti burchakli kataklarda oʻz tomonlaringizni uzluksiz koʻprik bilan bogʻlang.",
            category = GameCategory.STRATEGY,
            backdrop = BackdropStyle.SLATE_ARENA,
            accentColor = TerracottaRed
        ),
        GameInfo(
            id = GameId.DOMINO,
            titleUz = "Domino",
            shortTagUz = "Klassik • Toshlar",
            descriptionUz = "Yashil stolda mos raqamli toshlarni zanjirga ulab, qoʻlingizni birinchi boʻshating.",
            category = GameCategory.BOARD,
            backdrop = BackdropStyle.EMERALD_FELT,
            accentColor = ForestEmerald
        ),
        GameInfo(
            id = GameId.MEMORY_DUEL,
            titleUz = "Xotira Kartalari",
            shortTagUz = "Zehn • 20 karta",
            descriptionUz = "Juft rasmlarni eslab qoling va raqibdan koʻproq karta juftliklarini toping.",
            category = GameCategory.BOARD,
            backdrop = BackdropStyle.EMERALD_FELT,
            accentColor = BrushedBrass
        ),
        GameInfo(
            id = GameId.MINESWEEPER_DUEL,
            titleUz = "Minalar Maydoni",
            shortTagUz = "Xavf • 8x8",
            descriptionUz = "Raqamlarga qarab minalarni bayroqcha bilan belgilang va xavfsiz kataklarni oching.",
            category = GameCategory.STRATEGY,
            backdrop = BackdropStyle.SLATE_ARENA,
            accentColor = TerracottaRed
        ),
        GameInfo(
            id = GameId.DICE_DUEL,
            titleUz = "Zarlar Jangi",
            shortTagUz = "Tavakkal • 100 ball",
            descriptionUz = "Zar tashlang, ball yigʻing yoki saqlab qoling — lekin 1 tushsa navbat kuyadi!",
            category = GameCategory.BOARD,
            backdrop = BackdropStyle.EMERALD_FELT,
            accentColor = BrushedBrass
        ),
        GameInfo(
            id = GameId.AIR_HOCKEY,
            titleUz = "Havo Xokkeyi",
            shortTagUz = "Jonli • Fizika",
            descriptionUz = "Shaybani barmogʻingiz bilan zarb berib raqib darvozasiga kiriting. 7 golgacha!",
            category = GameCategory.ARCADE,
            backdrop = BackdropStyle.SLATE_ARENA,
            accentColor = CobaltSlate
        ),
        GameInfo(
            id = GameId.TABLE_TENNIS,
            titleUz = "Stol Tennisi",
            shortTagUz = "Jonli • Ping-Pong",
            descriptionUz = "Raketkani tez harakatlantirib toʻpni qaytaring va 7 ochkogacha gʻalaba qozoning.",
            category = GameCategory.ARCADE,
            backdrop = BackdropStyle.TURF_PITCH,
            accentColor = ForestEmerald
        ),
        GameInfo(
            id = GameId.FINGER_SOCCER,
            titleUz = "Stol Futbol",
            shortTagUz = "Sport • 3v3",
            descriptionUz = "Oʻyinchilarni tortib qoʻyib yuborish orqali kuchli zarba bering va gol uring.",
            category = GameCategory.ARCADE,
            backdrop = BackdropStyle.TURF_PITCH,
            accentColor = ForestEmerald
        ),
        GameInfo(
            id = GameId.ARTILLERY_DUEL,
            titleUz = "Toʻpchi Dueli",
            shortTagUz = "Ballistika • Shamol",
            descriptionUz = "Burchak va kuchni toʻgʻri sozlab, shamolni hisobga olgan holda raqib qalʼasini urib tushiring.",
            category = GameCategory.ARCADE,
            backdrop = BackdropStyle.TURF_PITCH,
            accentColor = TerracottaRed
        ),
        GameInfo(
            id = GameId.REFLEX_DUEL,
            titleUz = "Tezkor Reaksiya",
            shortTagUz = "Millisekund • Duel",
            descriptionUz = "Nishon yonganda birinchi boʻlib bosing! Eng tez reaksiya egasi gʻolib boʻladi.",
            category = GameCategory.ARCADE,
            backdrop = BackdropStyle.WOOD_BOARD,
            accentColor = TerracottaRed
        )
    )

    fun byId(id: GameId): GameInfo = allGames.first { it.id == id }
}

private val EspressoAccent = Color(0xFF4A3327)
