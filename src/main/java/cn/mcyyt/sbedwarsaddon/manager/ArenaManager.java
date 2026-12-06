package cn.mcyyt.sbedwarsaddon.manager;

import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.arena.Arena;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class ArenaManager {

    private final Map<String, Arena> arenas = new ConcurrentHashMap<>();

    public void addArena(String game, Arena arena) {
        arenas.put(game, arena);
    }

    public void removeArena(String game) {
        arenas.remove(game);
    }

    public Arena getArena(String game) {
        return arenas.get(game);
    }

}
