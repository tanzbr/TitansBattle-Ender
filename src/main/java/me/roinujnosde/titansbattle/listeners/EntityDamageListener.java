package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.BaseGameConfiguration;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.managers.DatabaseManager;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.Warrior;
import me.roinujnosde.titansbattle.utils.Helper;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class EntityDamageListener extends TBListener {

    public EntityDamageListener(@NotNull TitansBattle plugin) {
        super(plugin);
    }

    // mcMMO's listener is on HIGHEST and ignoreCancelled = true, this will run
    // before
    // Aurellium / Auraskills is on HIGH
    @EventHandler(priority = EventPriority.NORMAL)
    public void onDamage(EntityDamageEvent event) {
        if (event.isCancelled())
            return;
        DatabaseManager dm = plugin.getDatabaseManager();

        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player defender = (Player) event.getEntity();
        BaseGame game = plugin.getBaseGameFrom(defender);
        if (game == null) {
            return;
        }

        if (!game.isInBattle(dm.getWarrior(defender))) {
            event.setCancelled(true);
            return;
        }
        Player attacker = resolveAttacker(event);
        if (attacker != null || event instanceof EntityDamageByEntityEvent) {
            processEntityDamageEvent(event, defender, attacker, game);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamageMonitor(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player attacker = resolveAttacker(event);
        if (attacker != null) {
            Player defender = (Player) event.getEntity();
            BaseGame game = plugin.getBaseGameFrom(defender);
            if (game != null) {
                Warrior attackerWarrior = plugin.getDatabaseManager().getWarrior(attacker);
                if (game.isInBattle(attackerWarrior) && isDamageTypeAllowed(event, game)) {
                    game.addDamageDealt(attackerWarrior, event.getFinalDamage());
                }
            }
        }
    }

    private void processEntityDamageEvent(EntityDamageEvent event, Player defender, Player attacker, BaseGame game) {
        DatabaseManager dm = plugin.getDatabaseManager();

        if (attacker != null && !isDamageTypeAllowed(event, game)) {
            event.setCancelled(true);
            return;
        }
        if (attacker != null) {
            Warrior attackerWarrior = dm.getWarrior(attacker);
            Warrior defenderWarrior = dm.getWarrior(defender);
            if (!game.getConfig().isPvP() || !game.isInBattle(attackerWarrior)) {
                event.setCancelled(true);
                return;
            }
            game.updateCombatTime(attackerWarrior);
            game.updateCombatTime(defenderWarrior);
        }
        if (attacker == null || !game.getConfig().isGroupMode()) {
            return;
        }

        if (defender.getUniqueId().equals(attacker.getUniqueId())) {
            return;
        }
        Warrior attackerWarrior = dm.getWarrior(attacker);
        Warrior defenderWarrior = dm.getWarrior(defender);
        Group attackerGroup = game.getGroup(attackerWarrior);
        Group defenderGroup = game.getGroup(defenderWarrior);
        if (attackerGroup != null && attackerGroup.equals(defenderGroup)) {
            event.setCancelled(true);
        }
    }

    private @Nullable Player resolveAttacker(@NotNull EntityDamageEvent event) {
        Player attacker = Helper.getPlayerAttackerOrKiller(event.getDamageSource().getCausingEntity());
        if (attacker != null) {
            return attacker;
        }
        attacker = Helper.getPlayerAttackerOrKiller(event.getDamageSource().getDirectEntity());
        if (attacker != null) {
            return attacker;
        }
        if (event instanceof EntityDamageByEntityEvent) {
            return Helper.getPlayerAttackerOrKiller(((EntityDamageByEntityEvent) event).getDamager());
        }
        return null;
    }

    private boolean isDamageTypeAllowed(EntityDamageEvent event, BaseGame game) {
        BaseGameConfiguration config = game.getConfig();
        if (event.getDamageSource().getDirectEntity() instanceof Projectile) {
            return config.isRangedDamage();
        } else {
            return config.isMeleeDamage();
        }
    }

}
