package com.rebelo.messgame.ai.ecs;

import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.rebelo.messgame.ecs.components.BehaviorTreeComponent;
import com.rebelo.messgame.ecs.components.Mappers;
import com.rebelo.messgame.ecs.components.NeedsComponent;

/**
 * Placeholder need-satisfaction task restoring hunger/thirst gently.
 */
public class SatisfyNeedTask extends LeafTask<Entity> {
    @Override
    public Status execute() {
        Entity entity = getObject();
        BehaviorTreeComponent btc = Mappers.behaviorTree.get(entity);
        if (btc != null) btc.activeState = "SATISFY_NEED";

        NeedsComponent needs = Mappers.needs.get(entity);
        if (needs != null) {
            needs.hunger = Math.min(1f, needs.hunger + 0.01f);
            needs.thirst = Math.min(1f, needs.thirst + 0.01f);
        }
        return Status.SUCCEEDED;
    }

    @Override
    protected Task<Entity> copyTo(Task<Entity> task) {
        return task;
    }
}
