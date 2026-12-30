package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.ashley.core.Entity;

/**
 * Employment & productivity data attached to working agents.
 * Productivity scales with education, skill, experience, physical state, and mental state.
 * Headless-safe.
 */
public class WorkerComponent implements Component {
    public Entity employer;
    public String jobTitle = "worker";
    public float education = 0.5f;   // 0..1
    public float skill = 0.5f;       // 0..1
    public float experience = 0.2f;  // 0..1
    public boolean atStation = false;

    public float computeProductivity(NeedsComponent needs) {
        float knowledge = 0.35f * education + 0.40f * skill + 0.25f * experience;
        float physical = 1f;
        float mental = 1f;
        if (needs != null) {
            physical = (needs.hunger + needs.thirst + needs.fatigue + needs.health) * 0.25f;
            mental = Math.max(0.1f, 1f - needs.stress * 0.6f);
        }
        return knowledge * physical * mental;
    }
}
