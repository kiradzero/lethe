package com.dzero.lethe.config;

import eu.midnightdust.lib.config.MidnightConfig;
import java.util.function.Supplier;

/**
 * MidnightLib config — the UI/persistence adapter over the pure {@link LetheTunables}. Fields must be
 * {@code public static} (MidnightLib reflects over them; gson persists static, non-final fields).
 *
 * <p><b>Tabs</b> come from {@code @Entry(category=…)}: {@code client} is editable in the screen;
 * {@code limits}/{@code storage}/{@code costs} hold the server values. The server values themselves are
 * {@code @Server} — MidnightLib hides those from the client screen (anti-cheat), so we surface them
 * <b>read-only</b> via {@code @Comment} supplier lines in the same tabs. Editing is server-authoritative:
 * the {@code config/lethe.json} file, the op-gated {@code /midnightconfig} (dedicated servers), or our
 * gamemaster {@code /lethe config reload} (re-reads the file in-world; works in singleplayer too).
 *
 * <p>On every load/save we mirror values into {@link LetheTunables}, which the game logic and the
 * headless tests actually read. (A per-file {@code config/lethe/<name>.jsonc} layout + JSONC was
 * considered and cancelled — MidnightLib is one-file-per-modid; config lives in {@code config/lethe.json}.)
 */
public class LetheConfig extends MidnightConfig {
    public static final String CLIENT = "client";
    public static final String LIMITS = "limits";
    public static final String STORAGE = "storage";
    public static final String COSTS = "costs";

    // ── Server: submitted-tree structural caps (SigilLimits) ──
    @Server @Entry(category = LIMITS, min = 1, max = 4096) public static int maxDepth = 48;
    @Server @Entry(category = LIMITS, min = 1, max = 1000000) public static int maxNodes = 512;
    @Server @Entry(category = LIMITS, min = 1, max = 1024) public static int maxArgs = 32;
    @Server @Entry(category = LIMITS, min = 1, max = 1024) public static int maxGlyphLen = 64;

    // ── Server: spellbook storage caps (SpellbookContent) ──
    @Server @Entry(category = STORAGE, min = 1, max = 1024) public static int maxNameLen = 64;
    @Server @Entry(category = STORAGE, min = 1, max = 1048576) public static int maxPayloadLen = 16384;
    @Server @Entry(category = STORAGE, min = 1, max = 4096) public static int maxSpells = 64;

    // ── Server: write_runic_tablet recording cost (μ) (SpellSubmission) ──
    @Server @Entry(category = COSTS, min = 0, max = 100000) public static double recordBase = 40.0;
    @Server @Entry(category = COSTS, min = 0, max = 100000) public static double recordPerMana = 8.0;

    // ── Client: editor easter egg + audio (EasterEggMelodies, StrokePad) ──
    @Client @Entry(category = CLIENT) public static boolean easterEggEnabled = true;
    @Client @Entry(category = CLIENT, isSlider = true, min = 0, max = 1, precision = 1000)
    public static double easterEggProbability = 0.025;
    @Client @Entry(category = CLIENT, isSlider = true, min = 0, max = 2, precision = 100)
    public static float editorSoundVolume = 1.0f;
    // Help line (add url=… once Lethe has a docs page). Client tab so everyone sees it.
    @Comment(category = CLIENT, centered = true, name = "§7Server caps/costs are read-only here — edit on the server")
    public static transient Comment clientHelp;

    // ── Read-only display of the server values (transient → not serialized). These render the live
    //    values in the screen since the @Server entries above are hidden from the client GUI. ──
    @Comment(category = LIMITS, name = "Max nesting depth: §e%s") public static transient Supplier<Object[]> dMaxDepth = () -> new Object[]{maxDepth};
    @Comment(category = LIMITS, name = "Max glyph count: §e%s") public static transient Supplier<Object[]> dMaxNodes = () -> new Object[]{maxNodes};
    @Comment(category = LIMITS, name = "Max args per glyph: §e%s") public static transient Supplier<Object[]> dMaxArgs = () -> new Object[]{maxArgs};
    @Comment(category = LIMITS, name = "Max glyph-id length: §e%s") public static transient Supplier<Object[]> dMaxGlyphLen = () -> new Object[]{maxGlyphLen};
    @Comment(category = STORAGE, name = "Max spell-name length: §e%s") public static transient Supplier<Object[]> dMaxNameLen = () -> new Object[]{maxNameLen};
    @Comment(category = STORAGE, name = "Max payload length: §e%s") public static transient Supplier<Object[]> dMaxPayloadLen = () -> new Object[]{maxPayloadLen};
    @Comment(category = STORAGE, name = "Max spells per book: §e%s") public static transient Supplier<Object[]> dMaxSpells = () -> new Object[]{maxSpells};
    @Comment(category = COSTS, name = "Record base cost (μ): §e%s") public static transient Supplier<Object[]> dRecordBase = () -> new Object[]{recordBase};
    @Comment(category = COSTS, name = "Record per-mana cost (μ): §e%s") public static transient Supplier<Object[]> dRecordPerMana = () -> new Object[]{recordPerMana};
    @Comment(category = LIMITS, centered = true, name = "§7Edit on the server: file or /lethe config reload") public static transient Comment serverNote;

    /** Mirror config fields into the pure tunables the rest of the mod reads. */
    public static void applyToTunables() {
        LetheTunables t = LetheTunables.INSTANCE;
        t.setMaxDepth(maxDepth);
        t.setMaxNodes(maxNodes);
        t.setMaxArgs(maxArgs);
        t.setMaxGlyphLen(maxGlyphLen);
        t.setMaxNameLen(maxNameLen);
        t.setMaxPayloadLen(maxPayloadLen);
        t.setMaxSpells(maxSpells);
        t.setRecordBase(recordBase);
        t.setRecordPerMana(recordPerMana);
        t.setEasterEggEnabled(easterEggEnabled);
        t.setEasterEggProbability(easterEggProbability);
        t.setEditorSoundVolume(editorSoundVolume);
    }

    /** Register the config and push its loaded values into {@link LetheTunables}. Call once at init. */
    public static void register() {
        MidnightConfig.init("lethe", LetheConfig.class);
        applyToTunables();
    }

    /** Re-read {@code config/lethe.json} from disk and re-mirror (for {@code /lethe config reload}). */
    public static void reload() {
        MidnightConfig instance = MidnightConfig.configInstances.get("lethe");
        if (instance != null) instance.loadValuesFromJson();
        applyToTunables();
    }

    /** MidnightLib's documented save hook — re-mirror after every in-game edit. */
    @Override
    public void writeChanges() {
        super.writeChanges();
        applyToTunables();
    }
}
