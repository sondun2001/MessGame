package com.rebelo.messgame.services;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.utils.Array;
import com.rebelo.messgame.ecs.components.PhysicsBodyComponent;
import com.rebelo.messgame.ecs.components.ProjectileComponent;
import com.rebelo.messgame.ecs.components.SpriteRenderComponent;
import com.rebelo.messgame.ecs.components.TransformComponent;
import com.rebelo.messgame.objects.projectiles.Projectile;
import com.rebelo.messgame.map.MessMap;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

/**
 * Created by sondu on 8/13/2016.
 */
public class ProjectileFactory {
    private static ProjectileFactory ourInstance = new ProjectileFactory();
    public static ProjectileFactory getInstance() {
        return ourInstance;
    }

    // TODO: Don't update dead projectiles
    private Array<Projectile> _projectiles = new Array<Projectile>();
    private Engine _engine;
    private boolean _clientRender = true;

    public ProjectileFactory() {
        _projectiles.ordered = false;
    }

    public void attachEngine(Engine engine, boolean clientRender) {
        _engine = engine;
        _clientRender = clientRender;
    }

    // TODO: Get sprite from map for this agent
    public Projectile createProjectile(Class projectileClass, Sprite sprite, MessMap map, float posX, float posY, float impulseX, float impulseY, float forcePercent) throws NoSuchMethodException, IllegalAccessException, InvocationTargetException, InstantiationException {
        Constructor<?> cons = projectileClass.getConstructor(Sprite.class, MessMap.class);
        Projectile projectile = (Projectile) cons.newInstance(sprite, map);
        _projectiles.add(projectile);

        projectile.fly(impulseX, impulseY, posX, posY, forcePercent);

        if (_engine != null) {
            Entity entity = _engine.createEntity();
            entity.add(new TransformComponent(posX, posY, projectile.getBody().getAngle(), 0.1f));
            entity.add(new PhysicsBodyComponent(projectile.getBody()));
            entity.add(new ProjectileComponent(projectile));
            if (_clientRender && sprite != null) {
                entity.add(new SpriteRenderComponent(sprite, SpriteRenderComponent.LAYER_PROJECTILE));
            }
            _engine.addEntity(entity);
        }

        return projectile;
    }

    public Array<Projectile> getProjectiles() {
        return _projectiles;
    }

    public void update(float delta) {
        // update all projectiles
        for (Projectile projectile : _projectiles) {
            projectile.update(delta);
        }
    }

    public void draw (Batch batch) {
        // Draw all projectiles (legacy fallback when ECS SpriteRenderSystem is not attached)
        for (Projectile projectile : _projectiles) {
            projectile.draw(batch);
        }
    }
}
