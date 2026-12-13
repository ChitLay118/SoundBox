package com.example.model

/**
 * The 6 switchable DJ Mixer Skins/Layouts selectable from the top "Screen" menu without
 * interrupting active audio playback.
 */
enum class MixerSkin(
    val number: Int,
    val title: String,
    val subtitle: String,
    val testTagSuffix: String
) {
    CLASSIC_VINYL(
        number = 1,
        title = "1. Classic Vinyl Mixer (Main UI)",
        subtitle = "Dual turntables, XY pad & rotary EQ",
        testTagSuffix = "classic_vinyl"
    ),
    NEON_JOG_SPECTRUM(
        number = 2,
        title = "2. Neon Jog & Spectrum Pro",
        subtitle = "Glowing jog rings, FFT spectrum & 8 pads",
        testTagSuffix = "neon_jog_spectrum"
    ),
    FULL_FADER_STRIP(
        number = 3,
        title = "3. Full Fader Strip Console",
        subtitle = "All-vertical LED strip faders & master rack",
        testTagSuffix = "full_fader_strip"
    ),
    STUDIO_CLUB_RACK(
        number = 4,
        title = "4. Studio Club Rack 6-Band",
        subtitle = "6-band EQ faders, 4 FX strips & dB meters",
        testTagSuffix = "studio_club_rack"
    ),
    CYBER_WAVE_DUAL(
        number = 5,
        title = "5. Cyber Wave Dual-Deck",
        subtitle = "Top neon sine waves, digital rings & arc fader",
        testTagSuffix = "cyber_wave_dual"
    ),
    HYBRID_PAD_ARC(
        number = 6,
        title = "6. Hybrid Pad & Arc Console",
        subtitle = "Asymmetric spectrum, LED strips & arc crossfader",
        testTagSuffix = "hybrid_pad_arc"
    )
}

/**
 * Interactive DJ performance pad actions shared across Skins 2–6.
 */
enum class PadAction(val label: String) {
    HOT_CUE("HOT CUE"),
    LOOP("LOOP"),
    AUTO_LOOP("AUTO LOOP"),
    ROLL("ROLL"),
    SAMPLER("SAMPLER"),
    SLICER("SLICER"),
    BEAT_JUMP("BEAT JUMP"),
    FX_1("FX 1"),
    FX_2("FX 2"),
    FX_3("FX 3"),
    FX_4("FX 4"),
    FX_SELECT("FX SELECT"),
    KEY_SHIFT("KEY SHIFT")
}
