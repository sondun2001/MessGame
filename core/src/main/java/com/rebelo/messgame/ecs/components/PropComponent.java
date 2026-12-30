package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;

/**
 * Marks an ambient map prop (parked vehicle or stationary role placeholder).
 */
public class PropComponent implements Component {
    public String regionName;

    public PropComponent() {}

    public PropComponent(String regionName) {
        this.regionName = regionName;
    }
}
