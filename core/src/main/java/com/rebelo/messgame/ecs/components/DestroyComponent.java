package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;

/**
 * Tag component marking an entity for deferred, safe destruction
 * (including its Box2D body) outside of world.step().
 */
public class DestroyComponent implements Component {
}
