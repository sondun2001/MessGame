package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.rebelo.messgame.entities.GameLight;

/**
 * Client-only component wrapping a dynamic GameLight toggled by LightingSystem.
 */
public class LightComponent implements Component {
    public GameLight light;

    public LightComponent() {}

    public LightComponent(GameLight light) {
        this.light = light;
    }
}
