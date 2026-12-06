package cn.mcyyt.sbedwarsaddon.arena;

import cn.mcyyt.sbedwarsaddon.Main;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** Owns scheduled work from arena construction through teardown. */
public final class ArenaTasks {

    private final Set<ArenaTask> active = new LinkedHashSet<>();
    private boolean closed;

    public ArenaTask later(Runnable action, long delay) {
        return schedule(task -> action.run(), true,
                callback -> Bukkit.getScheduler().runTaskLater(Main.getInstance(), callback, delay));
    }

    public ArenaTask async(Runnable action) {
        return schedule(task -> action.run(), true,
                callback -> Bukkit.getScheduler().runTaskAsynchronously(Main.getInstance(), callback));
    }

    public ArenaTask repeat(Consumer<ArenaTask> action, long delay, long period) {
        return schedule(action, false,
                callback -> Bukkit.getScheduler().runTaskTimer(Main.getInstance(), callback, delay, period));
    }

    private synchronized ArenaTask schedule(Consumer<ArenaTask> action, boolean once,
                                            Function<Runnable, BukkitTask> scheduler) {
        if (closed) return null;

        // An async callback waits on this monitor until its handle is registered.
        ArenaTask task = new ArenaTask(this, action, once);
        task.attach(scheduler.apply(task::run));
        active.add(task);
        return task;
    }

    synchronized boolean isClosed() {
        return closed;
    }

    synchronized boolean close() {
        if (closed) return false;
        closed = true;
        for (ArenaTask task : active) {
            task.getBukkitTask().cancel();
        }
        active.clear();
        return true;
    }

    synchronized void cancel(ArenaTask task) {
        if (active.remove(task)) task.getBukkitTask().cancel();
    }

    synchronized boolean isActive(ArenaTask task) {
        return active.contains(task);
    }

    synchronized void complete(ArenaTask task) {
        active.remove(task);
    }
}
