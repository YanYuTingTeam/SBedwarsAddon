package cn.mcyyt.sbedwarsaddon.listener;

import cn.mcyyt.sbedwarsaddon.utils.BedwarsUtil;
import ldcr.BedwarsXP.EventListeners;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPickupItemEvent;

/**
 * Replaces the pickup listener of SBedwarsXP so spectators never collect XP.
 * Registered only when the SBedwarsXP plugin is present.
 */
public class XPEventListener extends EventListeners implements Listener {

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onItemPickup(PlayerPickupItemEvent e) {
        if (e.getPlayer() == null) {
            return;
        }
        Player player = e.getPlayer();
        if (BedwarsUtil.isSpectator(player)) {
            return;
        }
        super.onItemPickup(e);
    }
}
