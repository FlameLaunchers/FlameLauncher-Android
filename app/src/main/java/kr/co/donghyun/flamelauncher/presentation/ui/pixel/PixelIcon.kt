package kr.co.donghyun.flamelauncher.presentation.ui.pixel

import android.graphics.Bitmap

/**
 * 12×12 픽셀 아이콘. **전부 직접 그린 그림이다** — 마인크래프트 텍스처는 저작권이 있어 넣지 않는다.
 *
 * 한 글자가 한 픽셀이고 색은 [palette] 가 정한다(`.` 은 투명). 그림은 iOS 의 `PixelIcons.swift` 와 같다.
 * 머티리얼 아이콘·이모지 대신 쓴다: 둘 다 매끈한 곡선이라 픽셀 화면에서 혼자 튄다.
 */
enum class PixelIcon(vararg val rows: String) {
    Block(
        "............", ".eEEEeEEEEe.", ".EEeEEEEeEE.", ".EeENEeENeE.",
        ".NENNNENNNN.", ".NNNnNNNNTN.", ".NTNNNNnNNN.", ".NNNNTNNNNN.",
        ".NnNNNNNNnN.", ".NNNNNnNNNN.", ".nnnnnnnnnn.", "............",
    ),
    Chest(
        "............", ".nnnnnnnnnn.", "nTTTTTTTTTTn", "nNNNNNNNNNNn",
        "nNNNNNNNNNNn", "nnnnnLLnnnnn", "nNNNNLLNNNNn", "nNNNNGGNNNNn",
        "nNNNNNNNNNNn", "nNNNNNNNNNNn", "nnnnnnnnnnnn", "............",
    ),
    Sliders(
        "...LL.......", "GGGLLGGGGGGG", "...DD.......", "............",
        ".......LL...", "GGGGGGGLLGGG", ".......DD...", "............",
        "..LL........", "GGLLGGGGGGGG", "..DD........", "............",
    ),
    Keyboard(
        "............", "............", "LLLLLLLLLLLL", "LkLkLkLkLkLL",
        "LLLLLLLLLLLL", "LLkLkLkLkLkL", "LLLLLLLLLLLL", "LkLkkkkkkLkL",
        "LLLLLLLLLLLL", "DDDDDDDDDDDD", "............", "............",
    ),
    Book(
        "............", "..rrrrrrrrr.", ".rRRRRRRRRr.", ".rRYYYYYRRr.",
        ".rRRRRRRRRr.", ".rRRYYYRRRr.", ".rRRRRRRRRr.", ".rRRRRRRRRr.",
        ".rrrrrrrrrr.", ".rWLLLLLLLr.", "..rrrrrrrrr.", "............",
    ),
    Disk(
        "............", ".bbbbbbbbbb.", ".bBLLLLLBBb.", ".bBLLkkLBBb.",
        ".bBLLkkLBBb.", ".bBBBBBBBBb.", ".bBWWWWWWBb.", ".bBWDDDDWBb.",
        ".bBWWWWWWBb.", ".bBWDDDDWBb.", ".bbbbbbbbbb.", "............",
    ),
    Star(
        ".....yy.....", "....yYYy....", "....yYYy....", "yyyyYWYYyyyy",
        "yYYYWYYYYYYy", ".yYYYYYYYYy.", "..yYYYYYYy..", "..yYYYYYYy..",
        ".yYYYyyYYYy.", ".yYYy..yYYy.", ".yyy....yyy.", "............",
    ),
    Grid(
        "............", ".EEEE..BBBB.", ".EEEE..BBBB.", ".EEEE..BBBB.",
        ".eeee..bbbb.", "............", "............", ".YYYY..RRRR.",
        ".YYYY..RRRR.", ".YYYY..RRRR.", ".yyyy..rrrr.", "............",
    ),
    Jump(
        "............", ".....WW.....", "....WWWW....", "...WWWWWW...",
        "..WWWWWWWW..", ".WWWWWWWWWW.", "....WWWW....", "....WWWW....",
        "....WWWW....", "....LLLL....", "............", "............",
    ),
    Diagonal(
        "............", ".WWWWWWWW...", ".WWWWWWW....", ".WWWWWW.....",
        ".WWWWWWW....", ".WWWWWWWW...", ".WWW.WWWWW..", ".LL...WWWWL.",
        ".L.....WWL..", "........L...", "............", "............",
    ),
    Sneak(
        "............", "....LLLL....", "....WWWW....", "....WWWW....",
        ".WWWWWWWWWW.", "..WWWWWWWW..", "...WWWWWW...", "....WWWW....",
        ".....WW.....", "............", ".LLLLLLLLLL.", "............",
    ),
    Sprint(
        "............", ".WW...WW....", ".WWW..WWW...", "..WWW..WWW..",
        "...WWW..WWW.", "....WWW..WWW", "....WWW..WWW", "...WWW..WWW.",
        "..WWW..WWW..", ".LLL..LLL...", ".LL...LL....", "............",
    ),
    Sword(
        ".........kkk", "........kCCk", ".......kCWCk", "......kCWCk.",
        ".....kCWCk..", ".kk.kCWCk...", ".kckkWCk....", "..kckCk.....",
        "...kckk.....", "..kNkcck....", ".kNk.kkk....", ".kk.........",
    ),
    Menu(
        "............", "............", ".WWWWWWWWWW.", ".LLLLLLLLLL.",
        "............", ".WWWWWWWWWW.", ".LLLLLLLLLL.", "............",
        ".WWWWWWWWWW.", ".LLLLLLLLLL.", "............", "............",
    ),
    Chat(
        "............", ".WWWWWWWWWW.", "WWWWWWWWWWWW", "WWkkkkkkkWWW",
        "WWWWWWWWWWWW", "WWkkkkkWWWWW", "WWWWWWWWWWWW", ".LLLLLLLLLL.",
        "..LLL.......", "..LL........", "..L.........", "............",
    ),
    Camera(
        "............", "...LLLL.....", ".LLLLLLLLLL.", "LGGGGGGGGRGL",
        "LGGkkkkGGGGL", "LGkbBBbkGGGL", "LGkBWBBkGGGL", "LGkbBBbkGGGL",
        "LGGkkkkGGGGL", "DDDDDDDDDDDD", "............", "............",
    ),
    Drop(
        "....EEEE....", "....NTNN....", "....NNNn....", "............",
        ".....WW.....", ".....WW.....", "..WWWWWWWW..", "...WWWWWW...",
        "....WWWW....", ".....WW.....", "............", ".GGGGGGGGGG.",
    ),
    Gamepad(
        "............", "............", "..LLLLLLLL..", ".LLLLLLLLLL.",
        "LLLkLLLLRLLL", "LLkkkLLYLELL", "LLLkLLLLBLLL", "LLLLLLLLLLLL",
        "LLLGGGGGGLLL", "GGG......GGG", ".G........G.", "............",
    ),
    Search(
        "..GGGG......", ".GCCCCG.....", "GCWCCCCG....", "GCWCCCCG....",
        "GCCCCCCG....", "GCCCCCCG....", ".GCCCCG.....", "..GGGGNN....",
        "......NNN...", ".......NNN..", "........NNn.", ".........nn.",
    ),
    Check(
        "............", "..........EE", ".........EEE", "........EEEe",
        ".......EEEe.", "EE....EEEe..", "EEE..EEEe...", "eEEEEEEe....",
        ".eEEEEe.....", "..eEEe......", "...ee.......", "............",
    ),
    Cross(
        "............", ".RR......RR.", ".RRR....RRR.", "..RRR..RRR..",
        "...RRRRRR...", "....RRRR....", "....RRRR....", "...RRRRRR...",
        "..RRR..RRR..", ".rrr....rrr.", ".rr......rr.", "............",
    ),
    Warning(
        "............", ".....YY.....", "....YYYY....", "....YkkY....",
        "...YYkkYY...", "...YYkkYY...", "..YYYkkYYY..", "..YYYYYYYY..",
        ".YYYYkkYYYY.", ".YYYYkkYYYY.", "yyyyyyyyyyyy", "............",
    ),
    Trash(
        "....GGGG....", ".LLLLLLLLLL.", "............", "..GGGGGGGG..",
        "..GDGDDGDG..", "..GDGDDGDG..", "..GDGDDGDG..", "..GDGDDGDG..",
        "..GDGDDGDG..", "..GDGDDGDG..", "..DDDDDDDD..", "............",
    ),
    Download(
        "....WWWW....", "....WWWW....", "....WWWW....", "....WWWW....",
        ".WWWWWWWWWW.", "..WWWWWWWW..", "...WWWWWW...", "....WWWW....",
        ".....WW.....", "L..........L", "L..........L", "LLLLLLLLLLLL",
    ),
    Play(
        "............", "..WW........", "..WWWW......", "..WWWWWW....",
        "..WWWWWWWW..", "..WWWWWWWWWW", "..LLLLLLLLLL", "..LLLLLLLL..",
        "..LLLLLL....", "..LLLL......", "..LL........", "............",
    ),
    Key(
        "............", "............", ".yyyy.......", "yYYYYy......",
        "yY..Yyyyyyyy", "yY..YYYYYYYY", "yYYYYyyyYyYy", ".yyyy...Y.Y.",
        "............", "............", "............", "............",
    ),
    Clock(
        "...yyyyyy...", "..yYYYYYYy..", ".yYWWWWWWYy.", "yYWWWkWWWWYy",
        "yYWWWkWWWWYy", "yYWWWkWWWWYy", "yYWWWkkkkWYy", "yYWWWWWWWWYy",
        "yYWWWWWWWWYy", ".yYWWWWWWYy.", "..yYYYYYYy..", "...yyyyyy...",
    ),
    Globe(
        "...bbbbbb...", "..bBBEEBBb..", ".bBEEEEBBBb.", "bBEEEEEBBBBb",
        "bBBEEEBBEEBb", "bBBBEBBEEEEb", "bBBBBBBEEEEb", "bBEBBBBBEEBb",
        "bBEEBBBBEBBb", ".bEEEBBBBBb.", "..bEBBBBBb..", "...bbbbbb...",
    ),
    Memory(
        "............", "..G.G..G.G..", ".eeeeeeeeee.", "GeEEEEEEEEeG",
        ".eEkkkkkkEe.", "GeEkkkkkkEeG", "GeEkkkkkkEeG", ".eEkkkkkkEe.",
        "GeEEEEEEEEeG", ".eeeeeeeeee.", "..G.G..G.G..", "............",
    ),
    Recycle(
        "............", "...EEEEEE.E.", "..EEEEEEEEE.", ".EE.....EEE.",
        ".EE....EEEE.", "............", "............", ".eeee....ee.",
        ".eee.....ee.", ".eeeeeeeee..", ".e.eeeeee...", "............",
    ),
    Mouse(
        "............", "...LLLLLL...", "..LLLkkLLL..", "..LLLkkLLL..",
        "..LLLkkLLL..", "..DDDDDDDD..", "..LLLLLLLL..", "..LLLLLLLL..",
        "..LLLLLLLL..", "..GLLLLLLG..", "...GGGGGG...", "............",
    ),
    Rocket(
        ".....RR.....", "....RRRR....", "....LWWL....", "...LWWWWL...",
        "...LWBBWL...", "...LWBBWL...", "...LWWWWL...", "..RLWWWWLR..",
        ".RRLWWWWLRR.", ".Rr.OOOO.rR.", ".....YY.....", ".....OO.....",
    ),
    Cloud(
        "............", "............", "....WWWW....", "...WWWWWW...",
        "...WWWWWWWW.", ".WWWWWWWWWWW", "WWWWWWWWWWWW", "WWWWWWWWWWWW",
        "LLLLLLLLLLLL", "............", "............", "............",
    ),
    Monitor(
        "............", "GGGGGGGGGGGG", "GbbbbbbbbbbG", "GbBBBBBBBBbG",
        "GbBWBBBBBBbG", "GbBBBBBBBBbG", "GbbbbbbbbbbG", "GGGGGGGGGGGG",
        "....DDDD....", "....DDDD....", "..GGGGGGGG..", "............",
    ),
    Resize(
        "WWWWW...WWWW", "WWW......WWW", "WWWW....WWWW", "W.WWW..WWW.W",
        "W..WW..WW...", "............", "............", "W..WW..WW...",
        "W.WWW..WWW.W", "WWWW....WWWW", "WWW......WWW", "WWWW...WWWWW",
    ),
    Ice(
        "............", ".CCCCCCCCCC.", ".CWWCCCCCcC.", ".CWCCCCCcCC.",
        ".CCCCWCCCCC.", ".CCCWCCCCCC.", ".CCWCCCCWCC.", ".CCCCCCWCCC.",
        ".CcCCCWCCCC.", ".CCcCCCCCcC.", ".cccccccccc.", "............",
    ),
    Joystick(
        "....RRRR....", "...RWRRRR...", "...RRRRRr...", "....rrrr....",
        ".....GG.....", ".....GG.....", ".....GG.....", "..DDDDDDDD..",
        ".DDDDDDDRRD.", ".DDDDDDDRRD.", ".kkkkkkkkkk.", "............",
    ),
    Lava(
        "............", ".rrOOrrrrrr.", ".rOYOrrrOOr.", ".rrOOrrOYYO.",
        ".rrrrrrOYOr.", ".rOOrrrrOrr.", ".OYYOrrrrrr.", ".rOYOrrOOrr.",
        ".rrOrrOYYOr.", ".rrrrrrOOrr.", ".rrrrrrrrrr.", "............",
    ),
    Puzzle(
        "....EEE.....", "....EEE.....", ".EEEEEEEEE..", ".EEEEEEEEE..",
        ".EEEEEEEEEEE", ".EEEEEEEEEEE", ".EEEEEEEEEEE", ".EEEEEEEEE..",
        ".EEEEEEEEE..", ".eeeeeeeee..", "............", "............",
    ),
    Painting(
        "nnnnnnnnnnnn", "nCCCCCCCCCCn", "nCCCCCCCYYCn", "nCCWWCCCYYCn",
        "nCCCCCCCCCCn", "nCCCGCCCCCCn", "nCCGGGCCGCCn", "nCGGGGGGGGCn",
        "nEEEEEEEEEEn", "nEEeEEEEeEEn", "nnnnnnnnnnnn", "............",
    ),
    Potion(
        "....NNNN....", "....LLLL....", ".....LL.....", ".....LL.....",
        "....LppL....", "...LPPPPL...", "..LPPWPPPL..", "..LPWPPPPL..",
        "..LPPPPPPL..", "..LPPPPPPL..", "...LLLLLL...", "............",
    ),
    Map(
        "............", "TTTTTTTTTTTT", "TTTEETTTBBTT", "TEEEETTBBBTT",
        "TTEETTTTBBTT", "TTTTRTTTTTTT", "TTTRTRTTTTTT", "TBTTTTRTTETT",
        "TBBTTTTRTEET", "TBBTTTTTTTTT", "NNNNNNNNNNNN", "............",
    ),
    Back(
        "............", "......WW....", ".....WWW....", "....WWW.....",
        "...WWW......", "..WWW.......", "..WWW.......", "...WWW......",
        "....WWW.....", ".....WWW....", "......WW....", "............",
    ),
    Forward(
        "............", "....GG......", "....GGG.....", ".....GGG....",
        "......GGG...", ".......GGG..", ".......GGG..", "......GGG...",
        ".....GGG....", "....GGG.....", "....GG......", "............",
    ),
    Person(
        "............", "....LLLL....", "...LLLLLL...", "...LLLLLL...",
        "...LLLLLL...", "....LLLL....", "............", "..LLLLLLLL..",
        ".LLLLLLLLLL.", ".LLLLLLLLLL.", ".GGGGGGGGGG.", "............",
    ),
    Gear(
        ".....LL.....", ".LL.LLLL.LL.", ".LLLLLLLLLL.", "..LLLLLLLL..",
        ".LLLGkkGLLL.", "LLLLk..kLLLL", "LLLLk..kLLLL", ".LLLGkkGLLL.",
        "..LLLLLLLL..", ".GGLLLLLLGG.", ".GG.GGGG.GG.", ".....GG.....",
    ),
    Signal(
        "..........EE", "..........EE", ".......EE.EE", ".......EE.EE",
        ".......EE.EE", "....EE.EE.EE", "....EE.EE.EE", "....EE.EE.EE",
        ".EE.EE.EE.EE", ".EE.EE.EE.EE", ".ee.ee.ee.ee", "............",
    ),
    Copy(
        "............", "...WWWWWWWW.", "...WLLLLLLW.", "...WLLLLLLW.",
        ".GGGGGGGGLW.", ".GWWWWWWGLW.", ".GWkkkkWGLW.", ".GWWWWWWGLW.",
        ".GWkkkkWGWW.", ".GWWWWWWG...", ".GGGGGGGG...", "............",
    ),
    Info(
        "............", "...BBBBBB...", "..BBBWWBBB..", ".BBBBWWBBBB.",
        ".BBBBBBBBBB.", ".BBBWWWBBBB.", ".BBBBWWBBBB.", ".BBBBWWBBBB.",
        ".BBBWWWWBBB.", "..bbbbbbbb..", "...bbbbbb...", "............",
    ),
    Sleep(
        "............", ".CCCCCC.....", "....CC......", "...CC.......",
        "..CC........", ".CCCCCC.....", "............", "......WWWW..",
        "........W...", ".......W....", "......WWWW..", "............",
    ),
    Bolt(
        "......YYYY..", ".....YYYY...", "....YYYY....", "...YYYY.....",
        "..YYYYYYYY..", ".....YYYY...", "....YYYY....", "...YYYY.....",
        "...YYY......", "..YYY.......", "..yy........", "............",
    ),
    Sound(
        "............", ".....WW.....", "....WWW..C..", ".WWWWWW...C.",
        ".WWWWWW.C.C.", ".WWWWWW.C.C.", ".WWWWWW.C.C.", ".WWWWWW.C.C.",
        ".LLLLLL...C.", "....LLL..C..", ".....LL.....", "............",
    ),
    More(
        "............", "............", "............", "............",
        ".WW..WW..WW.", ".WW..WW..WW.", ".LL..LL..LL.", "............",
        "............", "............", "............", "............",
    ),
    Plus(
        "............", ".....WW.....", ".....WW.....", ".....WW.....",
        ".....WW.....", ".WWWWWWWWWW.", ".LLLLLLLLLL.", ".....LL.....",
        ".....LL.....", ".....LL.....", ".....LL.....", "............",
    ),
    Minus(
        "............", "............", "............", "............",
        "............", ".WWWWWWWWWW.", ".LLLLLLLLLL.", "............",
        "............", "............", "............", "............",
    ),
    ;

    /** 12×12 원본. 확대는 그리는 쪽이 **보간 없이** 한다. */
    val bitmap: Bitmap by lazy {
        val pixels = IntArray(SIDE * SIDE) { i -> palette[rows[i / SIDE][i % SIDE]] ?: 0 }
        Bitmap.createBitmap(pixels, SIDE, SIDE, Bitmap.Config.ARGB_8888)
    }

    companion object {
        const val SIDE = 12

        val palette: Map<Char, Int> = mapOf(
            'K' to 0xFF141414.toInt(), 'k' to 0xFF333333.toInt(), 'D' to 0xFF6B6B6B.toInt(), 'G' to 0xFFA6A6A6.toInt(),
            'L' to 0xFFD6D6D6.toInt(), 'W' to 0xFFFFFFFF.toInt(), 'R' to 0xFFE0483E.toInt(), 'r' to 0xFF8C231C.toInt(),
            'O' to 0xFFF08A2C.toInt(), 'Y' to 0xFFFBDD4C.toInt(), 'y' to 0xFFBF8F1D.toInt(), 'N' to 0xFF8C5E34.toInt(),
            'n' to 0xFF55371C.toInt(), 'T' to 0xFFC99C62.toInt(), 'E' to 0xFF63B83F.toInt(), 'e' to 0xFF3B7D27.toInt(),
            'B' to 0xFF4A7BE0.toInt(), 'b' to 0xFF284A96.toInt(), 'C' to 0xFF7DE8E4.toInt(), 'c' to 0xFF2F9E9B.toInt(),
            'P' to 0xFFB06BE0.toInt(), 'p' to 0xFF6E3A9C.toInt(),
        )

        /** [size] px 근처에서 픽셀이 뭉개지지 않는 크기(12의 배수). */
        fun crispPx(size: Float): Int = maxOf(1, Math.round(size / SIDE)) * SIDE
    }
}
