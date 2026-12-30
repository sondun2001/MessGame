package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.utils.Array;

/**
 * Append-only moral/spiritual karma ledger for an agent.
 * Tracks context-aware actions (intent, outcome, karma delta, legal risk)
 * and drives Rebirth realm placement and Enlightenment. Headless-safe.
 */
public class KarmaLedgerComponent implements Component {
    public static class KarmaEvent {
        public float timestamp;
        public String actionType;
        public String intentTag;
        public float karmaDelta;
        public float legalRisk;

        public KarmaEvent(float timestamp, String actionType, String intentTag, float karmaDelta, float legalRisk) {
            this.timestamp = timestamp;
            this.actionType = actionType;
            this.intentTag = intentTag;
            this.karmaDelta = karmaDelta;
            this.legalRisk = legalRisk;
        }
    }

    public final Array<KarmaEvent> events = new Array<KarmaEvent>();
    public float karmaScore = 0f;
    public float enlightenmentProgress = 0f;

    public void log(float timestamp, String actionType, String intentTag, float karmaDelta, float legalRisk) {
        events.add(new KarmaEvent(timestamp, actionType, intentTag, karmaDelta, legalRisk));
        karmaScore += karmaDelta;
        if (karmaDelta >= 0f && legalRisk <= 0.1f) {
            enlightenmentProgress = Math.min(1f, enlightenmentProgress + 0.02f);
        } else if (karmaDelta < 0f) {
            enlightenmentProgress = Math.max(0f, enlightenmentProgress - Math.abs(karmaDelta) * 0.1f);
        }
    }
}
