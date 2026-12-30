package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.ashley.core.Entity;

/**
 * Holds a gdx-ai BehaviorTree driving an agent entity's high-level state.
 * Headless-safe.
 */
public class BehaviorTreeComponent implements Component {
    public BehaviorTree<Entity> tree;
    public String activeState = "IDLE";

    public BehaviorTreeComponent() {}

    public BehaviorTreeComponent(BehaviorTree<Entity> tree) {
        this.tree = tree;
    }
}
