package com.ucucraft.skills.warrior;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.Set;

/**
 * One combat stance, loaded from a file under {@code stances/}. A stance is always a trade: the
 * {@code attributes} map holds the gain and the cost together, and every extra mechanic (cleave
 * splash, charge bonus, shred, ...) is a plain number under {@code effects}, so adding a stance is
 * a {@code .yml} rather than a code change.
 */
public record Stance(String id, String name, Material icon, Set<WeaponFamily> weapons, int minLevel,
                     Map<Attribute, Double> attributes, Map<Attribute, Double> charged,
                     Affinity affinity, Rolls rolls, Aura aura, Cry cry, Map<String, Double> effects) {

    /** Chances for the three combat rolls, all clamped by {@code warrior.combat.max-roll-chance}. */
    public record Rolls(double glance, double parry, double stun) {}

    /** Ambient aura. Shape differs per stance too, because colour alone fails colour-blind players. */
    public record Aura(Particle particle, Color color, Shape shape, int count, double size) {}

    /**
     * The stance's preferred weapon. A stance functions with any weapon its {@code applies-to}
     * accepts, but landing its {@code weapon} in hand adds {@code attributes} on top — the reason a
     * given weapon "benefits more" from a stance without any stance being locked to one weapon.
     */
    public record Affinity(WeaponFamily weapon, Map<Attribute, Double> attributes) {
        public boolean matches(Material material) {
            return weapon != null && weapon.matches(material) && !attributes.isEmpty();
        }
    }

    /**
     * The stance's war cry. An <b>active</b> cry is shouted with sneak + swap-hand and pays a Fervor
     * cost on its own cooldown; a <b>passive</b> cry is never shouted — it is an always-on aura whose
     * amplifiers scale with the warrior's current Fervor ({@code scaleWithFervor}). {@code minLevel}
     * is the warrior level that unlocks it (defaults to the stance's own). {@code cooldownSeconds},
     * {@code minFervor} and {@code spendDownTo} are per-cry, falling back to {@code warrior.warcry}
     * when negative. Stances without a {@code warcry} block have none.
     */
    public record Cry(String id, int minLevel, boolean passive, double cooldownSeconds,
                      double minFervor, double spendDownTo, double scaleWithFervor,
                      int durationTicks, double radius,
                      Map<PotionEffectType, Integer> self,
                      Map<PotionEffectType, Integer> allies,
                      Map<PotionEffectType, Integer> hostile,
                      Map<Attribute, Double> buff,
                      Set<Trait> traits) {}

    public enum Shape { NONE, RING_LOW, ORBIT, TRAIL, ARC, WIDE_RING, PULSE, HELIX }

    /** Extra behaviour a war cry carries beyond its potion effects. */
    public enum Trait { FLEE, TAUNT, SWEEP, SHOCKWAVE, CONE, DUEL, STUN_NEXT_HIT, KNOCKBACK }

    /** True when the stance is active for an item of this material (else it is suspended). */
    public boolean appliesTo(Material material) {
        for (WeaponFamily family : weapons) {
            if (family.matches(material)) {
                return true;
            }
        }
        return false;
    }

    /** True when the held material is this stance's affinity weapon, so its bonus block applies. */
    public boolean favours(Material material) {
        return affinity != null && affinity.matches(material);
    }

    public boolean hasCry() {
        return cry != null;
    }

    public boolean hasActiveCry() {
        return cry != null && !cry.passive();
    }

    public boolean hasPassiveCry() {
        return cry != null && cry.passive();
    }

    public double effect(String key, double fallback) {
        return effects.getOrDefault(key, fallback);
    }

    public boolean flag(String key) {
        return effect(key, 0) > 0;
    }
}
