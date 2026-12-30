package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.EntitySystem;

/**
 * Headless-safe day/night ambient light clock.
 * Client renderers subscribe via AmbientLightListener to update RayHandler.
 */
public class DayNightSystem extends EntitySystem {
    public interface AmbientLightListener {
        void onAmbientLightChanged(float ambientLight);
    }

    public static final float MIN_LIGHT = 0.22f;
    public static final float MAX_LIGHT = 0.52f;
    public static final float LIGHT_DELTA = 0.08f;
    public static final float DAY_NIGHT_LENGTH = 50f;

    private float currentAmbientLight = 0.24f;
    private float currentElapsedTOD = 0f;
    private boolean gettingDark = false;
    private AmbientLightListener listener;

    public DayNightSystem(int priority) {
        super(priority);
    }

    public void setListener(AmbientLightListener listener) {
        this.listener = listener;
        if (this.listener != null) {
            this.listener.onAmbientLightChanged(currentAmbientLight);
        }
    }

    public float getAmbientLight() {
        return currentAmbientLight;
    }

    public void setAmbientLight(float amount) {
        currentAmbientLight = amount;
        if (currentAmbientLight < MIN_LIGHT) currentAmbientLight = MIN_LIGHT;
        else if (currentAmbientLight > MAX_LIGHT) currentAmbientLight = MAX_LIGHT;
        if (listener != null) {
            listener.onAmbientLightChanged(currentAmbientLight);
        }
    }

    public boolean isGettingDark() {
        return gettingDark;
    }

    @Override
    public void update(float deltaTime) {
        currentElapsedTOD += deltaTime;

        if (currentAmbientLight < MAX_LIGHT && !gettingDark) {
            setAmbientLight(currentAmbientLight + LIGHT_DELTA * deltaTime);
        } else if (currentAmbientLight >= MAX_LIGHT && !gettingDark && currentElapsedTOD >= DAY_NIGHT_LENGTH) {
            gettingDark = true;
            currentElapsedTOD = 0f;
        } else if (gettingDark && currentAmbientLight > MIN_LIGHT) {
            setAmbientLight(currentAmbientLight - LIGHT_DELTA * deltaTime);
        } else if (gettingDark && currentAmbientLight <= MIN_LIGHT && currentElapsedTOD >= DAY_NIGHT_LENGTH) {
            gettingDark = false;
            currentElapsedTOD = 0f;
        }
    }
}
