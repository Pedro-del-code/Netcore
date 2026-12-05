package dev.networkcore.mission;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;

/**
 * Converte eventos do jogo em progresso de missão.
 *
 * Limitações conhecidas (documentadas no README): blocos colocados pelo
 * próprio jogador e depois quebrados contam, assim como mobs de spawners.
 */
public final class MissionListener implements Listener {

    private final MissionManager manager;

    public MissionListener(MissionManager manager) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        manager.addProgress(event.getPlayer(), MissionType.BREAK_BLOCK,
                event.getBlock().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) {
            return;
        }
        if (victim instanceof Player) {
            manager.addProgress(killer, MissionType.KILL_PLAYER, "", 1);
        } else if (victim instanceof Mob) {
            manager.addProgress(killer, MissionType.KILL_MOB, victim.getType().name(), 1);
        }
    }
}
