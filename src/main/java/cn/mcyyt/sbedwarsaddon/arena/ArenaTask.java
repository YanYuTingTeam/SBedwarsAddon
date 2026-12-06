package cn.mcyyt.sbedwarsaddon.arena;

import org.bukkit.scheduler.BukkitTask;

import java.util.function.Consumer;

/** Cancellation handle for a task owned by an arena. */
public final class ArenaTask {

    private final ArenaTasks tasks;
    private final Consumer<ArenaTask> action;
    private final boolean once;
    private BukkitTask task;

    ArenaTask(ArenaTasks tasks, Consumer<ArenaTask> action, boolean once) {
        this.tasks = tasks;
        this.action = action;
        this.once = once;
    }

    void attach(BukkitTask task) {
        this.task = task;
    }

    void run() {
        if (!tasks.isActive(this)) return;
        try {
            action.accept(this);
        } finally {
            if (once) tasks.complete(this);
        }
    }

    public void cancel() {
        tasks.cancel(this);
    }

    BukkitTask getBukkitTask() {
        return task;
    }
}
