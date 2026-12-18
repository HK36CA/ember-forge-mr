package com.pondledger.mr.theme

import androidx.compose.ui.graphics.Color

/** Display sRGB colors for the forge's printed panels, calibration marks and frenzy indicator. */
internal enum class ForgeSwatch(argb: Long) {
    MenuCharcoal(0xFF101E2A),
    MenuDark(0xFF091720),
    MenuGold(0xFFFFC466),
    MenuCream(0xFFFFF5DF),
    MenuMuted(0xFFBED2DF),
    MenuButton(0xFF264456),
    MenuCopper(0xFFD49B50),

    WorkshopFace(0xFF102332),
    WorkshopDeep(0xFF102736),
    WorkshopControl(0xFF24485A),
    WorkshopSelected(0xFF8CE8DB),
    WorkshopBronze(0xFFFFC76B),
    WorkshopText(0xFFFFF7E6),
    WorkshopSecondary(0xFFC5DAE4),

    LedgerParchment(0xFFFFF2D8),
    LedgerCoolAsh(0xFFC4DCE8),
    LedgerHotBrass(0xFFFFC466),
    LedgerColdIron(0xFF264456),
    LedgerDarkInk(0xFF111C23),

    FrenzyRose(0xFFFF468F),
    FrenzyAmber(0xFFFFAF29),
    FrenzyLime(0xFFCDFF30),
    FrenzyMint(0xFF20F2A4),
    FrenzyIce(0xFF74E8E3),
    FrenzyBlue(0xFF8296FF),
    FrenzyLilac(0xFFEA61FF),
    FrenzyInk(0xFF12101D),
    FrenzyRail(0xFF43374D),
    FrenzyPaper(0xFFFFF3EB),
    FrenzyDeadline(0xFFFF914D),

    EyeTracked(0xFF83F4DC),
    EyeWaiting(0xFFDFD9C8),
    EyeInstruction(0xFFF5DEAC),
    EyeTrack(0xFF111D20),
    EyeInactive(0xFF6B797B),

    RoomRecallBackdrop(0xEB172426);

    val color = Color(argb)
}
