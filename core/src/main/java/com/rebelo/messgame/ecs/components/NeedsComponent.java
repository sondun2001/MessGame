package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;

/**
 * Soft Maslow-weighted needs & psychological state (0.0 = depleted/critical, 1.0 = fulfilled).
 * Also tracks acute threat/provocation timer so Behavior Trees can switch between calm
 * routine and defensive/chase responses. Headless-safe.
 */
public class NeedsComponent implements Component {
    // Physiological
    public float hunger = 0.85f;
    public float thirst = 0.85f;
    public float fatigue = 0.85f;
    public float health = 1.0f;

    // Safety
    public float safety = 0.90f;
    public float threatTimer = 0f;

    // Social / Esteem / Self-Actualization
    public float belonging = 0.75f;
    public float esteem = 0.70f;
    public float selfActualization = 0.65f;

    // Mental state
    public float stress = 0.10f;

    public boolean isHungry() {
        return hunger < 0.35f;
    }

    public boolean isThirsty() {
        return thirst < 0.35f;
    }

    public boolean isAggressorNearby() {
        return threatTimer > 0f;
    }
}
