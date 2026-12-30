package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.rebelo.messgame.objects.projectiles.Projectile;

/**
 * Marks an entity as an active projectile in the simulation.
 */
public class ProjectileComponent implements Component {
    public Projectile projectile;

    public ProjectileComponent() {}

    public ProjectileComponent(Projectile projectile) {
        this.projectile = projectile;
    }
}
