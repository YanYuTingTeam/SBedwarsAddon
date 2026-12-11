package cn.mcyyt.sbedwarsaddon.addon;

import cn.mcyyt.sbedwarsaddon.config.Config;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * 禁用原版成就(进度)公告与获得：
 * - 新世界加载时自动设置 gamerule announceAdvancements = false
 * - 玩家触发进度时自动撤销，避免聊天栏刷屏与进度保存
 */
public class DisableAdvancements implements Listener {

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldLoad(WorldLoadEvent event) {
        if (!Config.disable_advancements || event.getWorld() == null) {
            return;
        }
        try {
            event.getWorld().setGameRuleValue("announceAdvancements", "false");
        } catch (Throwable ignored) {
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAdvancementDone(PlayerAdvancementDoneEvent event) {
        if (!Config.disable_advancements) {
            return;
        }
        try {
            Player player = event.getPlayer();
            Advancement advancement = event.getAdvancement();
            if (player == null || advancement == null) {
                return;
            }
            AdvancementProgress progress = player.getAdvancementProgress(advancement);
            for (String criteria : progress.getAwardedCriteria()) {
                progress.revokeCriteria(criteria);
            }
        } catch (Throwable ignored) {
        }
    }
}
