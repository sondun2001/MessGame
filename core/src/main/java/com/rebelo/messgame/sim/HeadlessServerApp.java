package com.rebelo.messgame.sim;

import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.CircleShape;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.rebelo.messgame.ecs.components.PhysicsBodyComponent;
import com.rebelo.messgame.ecs.components.TransformComponent;

/**
 * Minimal headless server entry point running SimulationWorld (Ashley + Box2D)
 * with zero graphics/audio dependencies.
 */
public class HeadlessServerApp extends ApplicationAdapter {
    private SimulationWorld simWorld;
    private float logTimer = 0f;
    private long tickCount = 0L;

    @Override
    public void create() {
        simWorld = new SimulationWorld();

        // Smoke-test: spawn a pure simulation-only Box2D + Ashley entity
        Entity testAgent = simWorld.createEntity();
        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.DynamicBody;
        bd.position.set(15f, 11f);
        Body body = simWorld.getPhysicsWorld().createBody(bd);
        CircleShape circle = new CircleShape();
        circle.setRadius(0.25f);
        FixtureDef fd = new FixtureDef();
        fd.shape = circle;
        fd.density = 1f;
        body.createFixture(fd);
        circle.dispose();

        testAgent.add(new TransformComponent(15f, 11f, 0f, 0.25f));
        testAgent.add(new PhysicsBodyComponent(body));

        Gdx.app.log("HeadlessServer", "SimulationWorld started. Entities: " + simWorld.getEngine().getEntities().size());
    }

    @Override
    public void render() {
        float dt = Gdx.graphics.getDeltaTime();
        simWorld.update(dt);
        tickCount++;
        logTimer += dt;
        if (logTimer >= 5f) {
            logTimer = 0f;
            Gdx.app.log("HeadlessServer", "tick=" + tickCount
                + " entities=" + simWorld.getEngine().getEntities().size()
                + " ambient=" + String.format("%.3f", simWorld.getDayNightSystem().getAmbientLight()));
        }
    }

    @Override
    public void dispose() {
        if (simWorld != null) {
            simWorld.dispose();
            simWorld = null;
        }
    }
}
