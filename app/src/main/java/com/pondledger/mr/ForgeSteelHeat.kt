package com.pondledger.mr

/** Incandescence is shared by all ores until the rolled finish gradually shows through. */
internal enum class ForgeSteelHeat(val face:Int,val edge:Int,val coverage:Float,val emission:Float) {
    YELLOW_ORANGE(0xFA5917,0xFF7823,.99f,.64f),
    ORANGE(0xEB511C,0xFA6A22,.92f,.55f),
    RED_ORANGE(0xD95A2D,0xEE7336,.75f,.44f),
    CHERRY(0xCD3320,0xF87A42,.46f,.31f),
    DULL_RED(0x9C3329,0xD56136,.19f,.13f),
    COOLING(0x763F39,0xA65C46,.06f,.035f),
    COLD(0,0,0f,0f);

    companion object {
        fun at(stage:BladeStage)=entries[stage.ordinal]
    }
}
