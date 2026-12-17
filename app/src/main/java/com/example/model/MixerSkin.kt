package com.example.model

/**
 * The 15 switchable DJ Mixer Skins/Layouts selectable from the top "Screen" menu without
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
    ),
    VORTEX_ARC_HEXPAD(
        number = 7,
        title = "7. Vortex Arc & Hex-Pad (စောင်းတန်း EQ)",
        subtitle = "Slanted EQ banks, vortex jogs & honeycomb pads",
        testTagSuffix = "vortex_arc_hexpad"
    ),
    MATRIX_LED_DUAL(
        number = 8,
        title = "8. Matrix LED Dual-Rack (LED မီတာ)",
        subtitle = "6-strip LED faders, dual meters, booth & crossfader",
        testTagSuffix = "matrix_led_dual"
    ),
    GRAPHIC_EQ_14BAND(
        number = 9,
        title = "9. 14-Band Graphic EQ (14-Band ဂရပ်ဖစ် EQ)",
        subtitle = "14-column LED spectrum matrix, 14-band EQ & link",
        testTagSuffix = "graphic_eq_14band"
    ),
    PRO_POWER_AMP_RACK(
        number = 10,
        title = "10. Pro Power Amp Rack (Flightcase Stack)",
        subtitle = "NPE · CA20/CA50 · COMSON · Graphic EQ & External A/B Deck",
        testTagSuffix = "pro_power_amp_rack"
    ),
    TOUR_AMP_RACK_11(
        number = 11,
        title = "11. Touring Amp Rack (dbx · MS · OK Audio)",
        subtitle = "EQ-215/DBX 231 · 234XL · OK Audio · MS Music · CA20/50",
        testTagSuffix = "tour_amp_rack_11"
    ),
    PRO_DISTRIBUTOR_RACK_12(
        number = 12,
        title = "12. Pro Distributor & LCD Tour Rack",
        subtitle = "220V/224V · MS X-229 · PROTECH EQ-3 · NPE · Digital LCD · CA20",
        testTagSuffix = "pro_distributor_rack_12"
    ),
    NA_COMSON_STACK_13(
        number = 13,
        title = "13. NA & Silver Comson DNA-20K Stack",
        subtitle = "NA X-L229/M229/H229 · NA 2029 Control Amp · Silver DNA-20K",
        testTagSuffix = "na_comson_stack_13"
    ),
    DIGITAL_LCD_PRO_RACK_14(
        number = 14,
        title = "14. Dual Digital Blue LCD & MS Tour Rack",
        subtitle = "PRO AUDIO 220V · MS X-229 · Dual CA20/CxD/T-12000 LCD · MS Music",
        testTagSuffix = "digital_lcd_pro_rack_14"
    ),
    FLAGSHIP_TOURING_RACK_15(
        number = 15,
        title = "15. Flagship Mega Touring Rack",
        subtitle = "Dual 220V · EQ-215/DBX 231 · NA X-L229 · OK/MS · Silver DNA-20K",
        testTagSuffix = "flagship_touring_rack_15"
    )
}

/**
 * Interactive DJ performance pad actions shared across Skins 2–9.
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

val GRAPHIC_EQ_14_LABELS = listOf(
    "25Hz", "40Hz", "63Hz", "100Hz", "160Hz", "250Hz", "400Hz",
    "630Hz", "1kHz", "1.6kHz", "2.5kHz", "4kHz", "6.3kHz", "16kHz"
)

val GRAPHIC_EQ_14_FREQS_HZ = floatArrayOf(
    25f, 40f, 63f, 100f, 160f, 250f, 400f,
    630f, 1000f, 1600f, 2500f, 4000f, 6300f, 16000f
)

val GRAPHIC_EQ_14_PRESETS: Map<String, List<Float>> = mapOf(
    "FLAT" to List(14) { 0.5f },
    "BASS BOOST" to listOf(
        0.88f, 0.85f, 0.80f, 0.72f, 0.62f, 0.54f, 0.50f,
        0.48f, 0.50f, 0.52f, 0.54f, 0.56f, 0.58f, 0.56f
    ),
    "VOCAL" to listOf(
        0.34f, 0.36f, 0.40f, 0.44f, 0.48f, 0.56f, 0.66f,
        0.74f, 0.78f, 0.76f, 0.68f, 0.60f, 0.55f, 0.52f
    ),
    "CLUB" to listOf(
        0.82f, 0.78f, 0.72f, 0.64f, 0.54f, 0.46f, 0.44f,
        0.48f, 0.54f, 0.62f, 0.68f, 0.74f, 0.78f, 0.74f
    ),
    "LIVE" to listOf(
        0.64f, 0.66f, 0.62f, 0.56f, 0.52f, 0.50f, 0.56f,
        0.62f, 0.66f, 0.70f, 0.72f, 0.76f, 0.72f, 0.68f
    )
)
