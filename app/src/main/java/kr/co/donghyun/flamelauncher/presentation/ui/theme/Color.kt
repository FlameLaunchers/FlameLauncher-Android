package kr.co.donghyun.flamelauncher.presentation.ui.theme

import androidx.compose.ui.graphics.Color

// ── 픽셀 팔레트 ─────────────────────────────────────────────────────────────
// 글자색은 마인크래프트 채팅 색(노랑·초록·빨강·하늘)에서 고른 순색이다 — 픽셀 글꼴은
// 획이 가늘어서 채도가 낮으면 어두운 판 위에서 안 읽힌다.
//
// 상자·버튼의 색은 여기가 아니라 `ui/pixel/PixelBox.kt` 가 갖는다.
//
// ⚠️ 값은 iOS 의 FlameColor 와 1:1 로 맞춘다 — 두 플랫폼이 같은 색으로 보여야 한다.

val TextMain    = Color(0xFFFFFFFF)
val TextSub     = Color(0xFFB4B4B4)
val Flame       = Color(0xFFFFFF55)   // 강조 글자·값
val FlameLight  = Color(0xFFFFFFA0)   // 눌린 버튼 글자
val FlameAccent = Color(0xFF55FFFF)
val Green       = Color(0xFF55FF55)
val Red         = Color(0xFFFF6B6B)
val Orange      = Color(0xFFFFAA00)

val BgDark      = Color(0xFF15100C)   // 화면이 그려지기 전 바탕
val BgSurface   = Color(0xFF1E1E1E)   // 시스템 화면(브라우저 탭)의 막대
val BgBorder    = Color(0xFF5C5C5C)   // 구분선

val TagRelease  = Color(0xFF55FF55)
val TagSnapshot = Color(0xFFFF9CFF)
val TagOld      = Color(0xFFA0A0A0)
