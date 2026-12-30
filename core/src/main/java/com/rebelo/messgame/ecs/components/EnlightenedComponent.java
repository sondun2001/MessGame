package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;

/**
 * Emergent Enlightenment state for an agent whose karmic log reflects
 * consistent non-harm, calm, compassion, and loving-kindness toward all.
 * Visually rendered as a subtle luminous aura on clients. Headless-safe.
 */
public class EnlightenedComponent implements Component {
    public float auraStrength = 1.0f;
    public float pulsePhase = 0f;
    public float calmFactor = 1.0f;

    public EnlightenedComponent() {}

    public EnlightenedComponent(float auraStrength) {
        this.auraStrength = auraStrength;
    }
}
