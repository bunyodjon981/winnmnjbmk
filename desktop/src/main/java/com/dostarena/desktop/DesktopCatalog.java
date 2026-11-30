package com.dostarena.desktop;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;

public final class DesktopCatalog {

    // Luxury Warm Tabletop & Studio Craft Palette (matches Android Color.kt)
    public static final Color ESPRESSO_WALNUT = new Color(0x23, 0x18, 0x12);
    public static final Color DARK_MAHOGANY = new Color(0x33, 0x22, 0x19);
    public static final Color WARM_IVORY = new Color(0xFA, 0xF6, 0xF0);
    public static final Color TOASTED_PARCHMENT = new Color(0xF2, 0xEA, 0xE0);
    public static final Color WARM_LINEN = new Color(0xE7, 0xDC, 0xD0);
    public static final Color SOFT_STONE = new Color(0xD6, 0xC9, 0xBA);
    public static final Color TERRACOTTA_RED = new Color(0xB3, 0x3F, 0x2E);
    public static final Color DEEP_CRIMSON = new Color(0x8C, 0x2D, 0x20);
    public static final Color FOREST_EMERALD = new Color(0x1F, 0x6B, 0x4E);
    public static final Color EMERALD_LIGHT = new Color(0xD5, 0xED, 0xE1);
    public static final Color BRUSHED_BRASS = new Color(0xB5, 0x80, 0x2B);
    public static final Color COBALT_SLATE = new Color(0x2E, 0x5B, 0x82);
    public static final Color NAVY_INK = new Color(0x1E, 0x3A, 0x54);
    public static final Color TEXT_PRIMARY = new Color(0x1F, 0x17, 0x13);
    public static final Color TEXT_SECONDARY = new Color(0x63, 0x53, 0x4A);
    public static final Color CARD_SURFACE = new Color(0xFF, 0xFD, 0xFA);

    public static Font FONT_OUTFIT = new Font("SansSerif", Font.BOLD, 16);
    public static Font FONT_JAKARTA = new Font("SansSerif", Font.PLAIN, 14);
    public static Font FONT_MONO = new Font("Monospaced", Font.BOLD, 14);

    public static BufferedImage BG_WOOD;
    public static BufferedImage BG_FELT;
    public static BufferedImage BG_SLATE;
    public static BufferedImage BG_TURF;
    public static BufferedImage APP_ICON;

    private static boolean loaded = false;

    public static synchronized void loadResources() {
        if (loaded) return;
        loaded = true;
        FONT_OUTFIT = loadFont("/assets/outfit.ttf", Font.BOLD, 16f, FONT_OUTFIT);
        FONT_JAKARTA = loadFont("/assets/plus_jakarta_sans.ttf", Font.PLAIN, 14f, FONT_JAKARTA);
        FONT_MONO = loadFont("/assets/jetbrains_mono.ttf", Font.BOLD, 14f, FONT_MONO);

        BG_WOOD = loadImage("/assets/img_bg_wood_board.jpg");
        BG_FELT = loadImage("/assets/img_bg_emerald_felt.jpg");
        BG_SLATE = loadImage("/assets/img_bg_slate_arena.jpg");
        BG_TURF = loadImage("/assets/img_bg_turf_pitch.jpg");
        APP_ICON = loadImage("/assets/ic_arena_emblem.jpg");
    }

    private static Font loadFont(String path, int style, float size, Font fallback) {
        try (InputStream is = DesktopCatalog.class.getResourceAsStream(path)) {
            if (is != null) {
                Font f = Font.createFont(Font.TRUETYPE_FONT, is);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
                return f.deriveFont(style, size);
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private static BufferedImage loadImage(String path) {
        try (InputStream is = DesktopCatalog.class.getResourceAsStream(path)) {
            if (is != null) return ImageIO.read(is);
        } catch (Exception ignored) {
        }
        return null;
    }

    public static Font outfit(float size, boolean bold) {
        return FONT_OUTFIT.deriveFont(bold ? Font.BOLD : Font.PLAIN, size);
    }

    public static Font jakarta(float size, boolean bold) {
        return FONT_JAKARTA.deriveFont(bold ? Font.BOLD : Font.PLAIN, size);
    }

    public static Font mono(float size, boolean bold) {
        return FONT_MONO.deriveFont(bold ? Font.BOLD : Font.PLAIN, size);
    }

    public enum GameId {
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

    public enum GameCategory {
        ALL("Barchasi"),
        BOARD("Stol oʻyinlari"),
        STRATEGY("Strategiya"),
        ARCADE("Tezkor va Sport");

        public final String labelUz;
        GameCategory(String labelUz) { this.labelUz = labelUz; }
    }

    public enum BackdropStyle {
        WOOD_BOARD, EMERALD_FELT, SLATE_ARENA, TURF_PITCH
    }

    public static final class GameInfo {
        public final GameId id;
        public final String titleUz;
        public final String shortTagUz;
        public final String descriptionUz;
        public final GameCategory category;
        public final BackdropStyle backdrop;
        public final Color accentColor;

        public GameInfo(GameId id, String titleUz, String shortTagUz, String descriptionUz,
                        GameCategory category, BackdropStyle backdrop, Color accentColor) {
            this.id = id;
            this.titleUz = titleUz;
            this.shortTagUz = shortTagUz;
            this.descriptionUz = descriptionUz;
            this.category = category;
            this.backdrop = backdrop;
            this.accentColor = accentColor;
        }

        public BufferedImage backdropImage() {
            switch (backdrop) {
                case EMERALD_FELT: return BG_FELT;
                case SLATE_ARENA: return BG_SLATE;
                case TURF_PITCH: return BG_TURF;
                default: return BG_WOOD;
            }
        }
    }

    public static final List<GameInfo> ALL_GAMES = Arrays.asList(
        new GameInfo(GameId.TIC_TAC_TOE, "X va O", "Klassik • 3x3 / 5x5",
            "Yogʻoch taxtada X va O belgilarini ketma-ket joylashtirib, raqibdan oldin chiziq hosil qiling.",
            GameCategory.BOARD, BackdropStyle.WOOD_BOARD, TERRACOTTA_RED),
        new GameInfo(GameId.CONNECT_FOUR, "Toʻrtta Ketma-Ket", "Mantiqiy • 7x6",
            "Toshlarni ustunlarga tashlab gorizontal, vertikal yoki diagonal boʻylab 4 ta ketma-ketlik yigʻing.",
            GameCategory.BOARD, BackdropStyle.WOOD_BOARD, BRUSHED_BRASS),
        new GameInfo(GameId.CHECKERS, "Shashka", "Klassik • 8x8",
            "Raqib donalarini sakrab yengib, damka darajasiga yeting va taxtani egallang.",
            GameCategory.BOARD, BackdropStyle.WOOD_BOARD, TERRACOTTA_RED),
        new GameInfo(GameId.CHESS, "Shaxmat", "Turnir • 8x8",
            "Toʻliq shaxmat qoidalari bilan shohni himoya qiling va raqibga mot qoʻying.",
            GameCategory.STRATEGY, BackdropStyle.WOOD_BOARD, ESPRESSO_WALNUT),
        new GameInfo(GameId.REVERSI, "Reversi", "Strategiya • 8x8",
            "Yashil movut stolda raqib toshlarini oʻrab olib, oʻz rangingizga aylantiring.",
            GameCategory.STRATEGY, BackdropStyle.EMERALD_FELT, FOREST_EMERALD),
        new GameInfo(GameId.BATTLESHIP, "Dengiz Jangi", "Taktika • Flot",
            "Kemalaringizni yashirin joylashtiring va koordinatalar boʻyicha raqib flotini choʻktiring.",
            GameCategory.STRATEGY, BackdropStyle.SLATE_ARENA, COBALT_SLATE),
        new GameInfo(GameId.DOTS_AND_BOXES, "Nuqtalar va Chiziqlar", "Zehniy • Katak",
            "Nuqtalarni chiziqlar bilan tutashtirib kvadrat yoping va qoʻshimcha yurish oling.",
            GameCategory.BOARD, BackdropStyle.SLATE_ARENA, COBALT_SLATE),
        new GameInfo(GameId.MANKALA, "Mankala", "Qadimiy • Toshlar",
            "Oʻyilgan yogʻoch chuqurchalarga daryo toshlarini taqsimlab xazinangizni toʻldiring.",
            GameCategory.STRATEGY, BackdropStyle.WOOD_BOARD, BRUSHED_BRASS),
        new GameInfo(GameId.GOMOKU, "Beshlik (Gomoku)", "Sharqona • 11x11",
            "Ketma-ket 5 ta qora yoki oq toshni bir chiziqqa terish uchun taktik kurash.",
            GameCategory.STRATEGY, BackdropStyle.WOOD_BOARD, ESPRESSO_WALNUT),
        new GameInfo(GameId.NIM, "Toshlar Oʻyini (Nim)", "Matematik • Qatorlar",
            "Har yurishda bitta qatordan istagancha tosh oling. Oxirgi toshni olgan gʻolib!",
            GameCategory.STRATEGY, BackdropStyle.SLATE_ARENA, BRUSHED_BRASS),
        new GameInfo(GameId.HEX, "Olti Burchak (Hex)", "Tarmoq • 7x7",
            "Olti burchakli kataklarda oʻz tomonlaringizni uzluksiz koʻprik bilan bogʻlang.",
            GameCategory.STRATEGY, BackdropStyle.SLATE_ARENA, TERRACOTTA_RED),
        new GameInfo(GameId.DOMINO, "Domino", "Klassik • Toshlar",
            "Yashil stolda mos raqamli toshlarni zanjirga ulab, qoʻlingizni birinchi boʻshating.",
            GameCategory.BOARD, BackdropStyle.EMERALD_FELT, FOREST_EMERALD),
        new GameInfo(GameId.MEMORY_DUEL, "Xotira Kartalari", "Zehn • 20 karta",
            "Juft rasmlarni eslab qoling va raqibdan koʻproq karta juftliklarini toping.",
            GameCategory.BOARD, BackdropStyle.EMERALD_FELT, BRUSHED_BRASS),
        new GameInfo(GameId.MINESWEEPER_DUEL, "Minalar Maydoni", "Xavf • 8x8",
            "Raqamlarga qarab minalarni bayroqcha bilan belgilang va xavfsiz kataklarni oching.",
            GameCategory.STRATEGY, BackdropStyle.SLATE_ARENA, TERRACOTTA_RED),
        new GameInfo(GameId.DICE_DUEL, "Zarlar Jangi", "Tavakkal • 100 ball",
            "Zar tashlang, ball yigʻing yoki saqlab qoling — lekin 1 tushsa navbat kuyadi!",
            GameCategory.BOARD, BackdropStyle.EMERALD_FELT, BRUSHED_BRASS),
        new GameInfo(GameId.AIR_HOCKEY, "Havo Xokkeyi", "Jonli • Fizika",
            "Shaybani sichqoncha bilan zarb berib raqib darvozasiga kiriting. 7 golgacha!",
            GameCategory.ARCADE, BackdropStyle.SLATE_ARENA, COBALT_SLATE),
        new GameInfo(GameId.TABLE_TENNIS, "Stol Tennisi", "Jonli • Ping-Pong",
            "Raketkani tez harakatlantirib toʻpni qaytaring va 7 ochkogacha gʻalaba qozoning.",
            GameCategory.ARCADE, BackdropStyle.TURF_PITCH, FOREST_EMERALD),
        new GameInfo(GameId.FINGER_SOCCER, "Stol Futbol", "Sport • 3v3",
            "Oʻyinchilarni tortib qoʻyib yuborish orqali kuchli zarba bering va gol uring.",
            GameCategory.ARCADE, BackdropStyle.TURF_PITCH, FOREST_EMERALD),
        new GameInfo(GameId.ARTILLERY_DUEL, "Toʻpchi Dueli", "Ballistika • Shamol",
            "Burchak va kuchni toʻgʻri sozlab, shamolni hisobga olgan holda raqib qalʼasini urib tushiring.",
            GameCategory.ARCADE, BackdropStyle.TURF_PITCH, TERRACOTTA_RED),
        new GameInfo(GameId.REFLEX_DUEL, "Tezkor Reaksiya", "Millisekund • Duel",
            "Nishon yonganda birinchi boʻlib bosing! Eng tez reaksiya egasi gʻolib boʻladi.",
            GameCategory.ARCADE, BackdropStyle.WOOD_BOARD, TERRACOTTA_RED)
    );

    public static GameInfo byId(GameId id) {
        for (GameInfo g : ALL_GAMES) {
            if (g.id == id) return g;
        }
        return ALL_GAMES.get(0);
    }
}
