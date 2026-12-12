package com.yashjit.scarlet.magic;

import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * The crown's spells, in spell wheel order (clockwise from the top).
 *
 * @param rank     mastery rank that unlocks the spell
 * @param cost     energy per cast, or per tick while channeling
 * @param cooldown ticks before the spell can be cast again
 */
public enum Spell {
    CHAOS_BOLT("chaos_bolt", 1, Input.TAP, 7.0F, 4),
    CHAOS_SHIELD("chaos_shield", 1, Input.CHANNEL, 0.3F, 16),
    LEVITATION("levitation", 2, Input.TOGGLE, 0.08F, 10),
    TELEKINESIS("telekinesis", 3, Input.CHANNEL, 0.25F, 20),
    RED_MIST("red_mist", 4, Input.TAP, 25.0F, 60),
    SHOCKWAVE("shockwave", 5, Input.TAP, 35.0F, 100),
    MIND_CONTROL("mind_control", 6, Input.CHANNEL, 0.4F, 200),
    RUNE_TRAP("rune_trap", 7, Input.TAP, 30.0F, 80),
    /** Cast once to raise it; after that, holding the cast resizes it, and the cost is per tick of resizing. */
    HEX("hex", 10, Input.CHANNEL, 0.1F, 10),
    /** The Darkhold's. Cast to choose where the spirit goes and again to wake; the cost is per tick of being away. */
    DREAMWALK("dreamwalk", 6, Input.TOGGLE, 0.08F, 200),
    STARFIRE("starfire", 1, Input.TAP, 7, 7),
    ARC_BEAM("arc_beam", 2, Input.CHANNEL, 0.65F, 16),
    WEAVE("weave", 1, Input.TAP, 15, 24),
    SECOND_SIGHT("second_sight", 2, Input.TAP, 12, 60),
    ASTRAL("astral", 5, Input.TOGGLE, 0.25F, 160),
    WAYGATE("waygate", 4, Input.TAP, 22, 45),
    DEMIURGE("demiurge", 9, Input.TOGGLE, 45, 2400),
    FATE("fate", 9, Input.TAP, 18, 80),
    RUNIC_DOMAIN("runic_domain", 9, Input.TAP, 32, 120),
    WITCHES_ROAD("witches_road", 9, Input.TAP, 25, 40),
    DREAMBIND("dreambind", 5, Input.TAP, 20, 60),
    TRANSMUTE("transmute", 3, Input.TAP, 12, 28),
    GLAMOUR("glamour", 4, Input.TAP, 22, 140),
    AEGIS("aegis", 1, Input.TAP, 14, 70),
    VIOLET_BLAST("violet_blast", 1, Input.TAP, 6, 7),
    SIPHON("siphon", 1, Input.CHANNEL, 0.25F, 36),
    BINDING("binding", 2, Input.TAP, 16, 80),
    WITCH_RUNE("witch_rune", 3, Input.TAP, 22, 110),
    MALEDICTION("malediction", 4, Input.TAP, 19, 100),
    DOUBLE("double", 3, Input.TAP, 24, 180),
    NIGHTMARE("nightmare", 5, Input.TAP, 23, 140),
    FAMILIAR("familiar", 4, Input.TAP, 28, 240),
    WITCH_SIGHT("witch_sight", 1, Input.TAP, 12, 80),
    // Append spells here. Saved selections and grimoire knowledge use their ordinal.
    MEND("mend", 1, Input.TAP, 16, 80),
    GROUND_INTO_GLUE("ground_into_glue", 2, Input.TAP, 20, 180),
    STOP_MOVING("stop_moving", 2, Input.TAP, 14, 90),
    GO_TO_SLEEP("go_to_sleep", 3, Input.TAP, 22, 240),
    EMBER_CHORD("ember_chord", 1, Input.TAP, 6, 10),
    WARDING_VERSE("warding_verse", 1, Input.TAP, 15, 100),
    CINDER_STEP("cinder_step", 2, Input.TAP, 14, 90),
    COUNTERMELODY("countermelody", 3, Input.TAP, 19, 125),
    RING_OF_FIRE("ring_of_fire", 4, Input.TAP, 26, 110),
    BALLAD_WARD("ballad_ward", 5, Input.TAP, 34, 220),
    CAUSTIC_SPLASH("caustic_splash", 1, Input.TAP, 8, 14),
    HEALING_DRAUGHT("healing_draught", 1, Input.TAP, 13, 65),
    MOONWATER("moonwater", 2, Input.TAP, 15, 80),
    SLEEPING_MIST("sleeping_mist", 3, Input.TAP, 21, 130),
    QUICKSILVER("quicksilver", 4, Input.TAP, 19, 130),
    UNBINDING_BATH("unbinding_bath", 5, Input.TAP, 34, 200),
    ACE_OF_SWORDS("ace_of_swords", 1, Input.TAP, 7, 10),
    HIGH_PRIESTESS("high_priestess", 1, Input.TAP, 12, 95),
    THREE_OF_PENTACLES("three_of_pentacles", 2, Input.TAP, 16, 125),
    REVERSED_TOWER("reversed_tower", 3, Input.TAP, 23, 105),
    WHEEL_OF_FORTUNE("wheel_of_fortune", 4, Input.TAP, 21, 140),
    DEATH_REVERSED("death_reversed", 5, Input.TAP, 37, 300),
    THORN_KNIFE("thorn_knife", 1, Input.TAP, 6, 9),
    GREEN_BIND("green_bind", 1, Input.TAP, 13, 70),
    GRAVE_BLOOM("grave_bloom", 2, Input.TAP, 17, 100),
    REAPING_TOUCH("reaping_touch", 3, Input.TAP, 20, 68),
    WILD_GROWTH("wild_growth", 4, Input.TAP, 22, 120),
    DEATHS_HARVEST("deaths_harvest", 5, Input.TAP, 36, 180),
    GRAVE_LIGHT("grave_light", 1, Input.TAP, 7, 8);

    private static final Spell[] VALUES = values();

    /**
     * The spells on the wheel, clockwise from the top. Levitation is not among them: it is a gift of the crown itself,
     * there to be used at any time alongside whatever spell is chosen.
     */
    public static final List<Spell> WHEEL = Arrays.stream(VALUES).filter(spell -> spell != LEVITATION && !spell.billyOnly() && !spell.agathaOnly() && !spell.roadOnly()).toList();

    public boolean roadOnly() { return ordinal() >= EMBER_CHORD.ordinal(); }

    public boolean agathaOnly() { return ordinal() >= VIOLET_BLAST.ordinal() && ordinal() <= WITCH_SIGHT.ordinal(); }

    public boolean billyOnly() {
        return ordinal() >= STARFIRE.ordinal() && !agathaOnly() && !roadOnly();
    }

    private final String id;
    private final int rank;
    private final Input input;
    private final float cost;
    private final int cooldown;

    Spell(String id, int rank, Input input, float cost, int cooldown) {
        this.id = id;
        this.rank = rank;
        this.input = input;
        this.cost = cost;
        this.cooldown = cooldown;
    }

    public String id() {
        return id;
    }

    public int rank() {
        return rank;
    }

    public Input input() {
        return input;
    }

    public float cost() {
        return cost;
    }

    public int cooldown() {
        return cooldown;
    }

    /**
     * Whether casting it does anything yet. Spells still being built show in the wheel but cannot be chosen.
     */
    public boolean available() {
        return true;
    }

    /**
     * Whether it is one of the Darkhold's spells, which only show on the wheel, and can only be cast, while the book is
     * carried.
     */
    public boolean darkhold() {
        return this == DREAMWALK;
    }

    /**
     * Whether casting it throws a hand forward. The others move the whole body, each in its own way.
     */
    public boolean strikes() {
        return this == RUNE_TRAP || orb();
    }

    public boolean orb() {
        return this == CHAOS_BOLT || this == STARFIRE || this == VIOLET_BLAST || this == GRAVE_LIGHT;
    }

    /**
     * Ticks from the cast to its effect: a strike lands at once, the bigger spells gather themselves first.
     */
    public int windUp() {
        return switch (this) {
            case SHOCKWAVE -> 7;
            case RED_MIST -> 5;
            default -> Magic.RELEASE_DELAY;
        };
    }

    public Component displayName() {
        return Component.translatable("spell.scarlet." + id);
    }

    public static Spell byIndex(int index) {
        return VALUES[Math.floorMod(index, VALUES.length)];
    }

    /**
     * The spell chosen with this index, if it can be chosen at all; otherwise the first spell on the wheel.
     */
    public static Spell choosable(int index) {
        Spell spell = byIndex(index);
        return spell != LEVITATION ? spell : WHEEL.getFirst();
    }

    public static int count() {
        return VALUES.length;
    }

    public enum Input {
        /** Fires once per click; holding the button keeps firing. */
        TAP,
        /** Lasts while the button is held. */
        CHANNEL,
        /** Click to turn on, click again to turn off. */
        TOGGLE
    }
}
