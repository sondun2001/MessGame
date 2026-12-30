package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.utils.ObjectFloatMap;

/**
 * Tracks decaying short/medium-term behavioral tendencies that bias
 * autonomous offline decisions (e.g., "steal", "charity", "meditate", "work").
 * Headless-safe.
 */
public class HabitsComponent implements Component {
    public final ObjectFloatMap<String> weights = new ObjectFloatMap<String>();

    public float getWeight(String actionTag) {
        return weights.get(actionTag, 0f);
    }

    public void reinforce(String actionTag, float delta) {
        float next = Math.max(0f, Math.min(1f, getWeight(actionTag) + delta));
        weights.put(actionTag, next);
    }

    public void decayAll(float amount) {
        for (ObjectFloatMap.Entry<String> entry : weights.entries()) {
            float next = Math.max(0f, entry.value - amount);
            weights.put(entry.key, next);
        }
    }
}
