package kr.secretblueprint;

import org.bukkit.GameMode;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.SmithingInventory;
import org.bukkit.util.Vector;

import java.util.Locale;

public final class BlueprintListener implements Listener {
    private final SecretBlueprintPlugin plugin;

    public BlueprintListener(SecretBlueprintPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent e) {
        Recipe recipe = e.getRecipe();
        if (!(recipe instanceof Keyed keyed)) {
            return;
        }
        ItemStack[] matrix = e.getInventory().getMatrix();

        // 방사능 화살: 가운데 물약이 진짜 방사능 물약일 때만 만들어진다
        if (keyed.getKey().equals(Recipes.arrowKey)) {
            if (matrix.length < 9 || !Items.is(matrix[4], Items.RADIATION_POTION)) {
                e.getInventory().setResult(null);
            }
            return;
        }

        // 강화된 불사의 토템: 가운데 토템이 이미 강화된 토템이면 만들 수 없다
        if (keyed.getKey().equals(Recipes.enhancedTotemKey)) {
            if (matrix.length >= 9 && Items.is(matrix[4], Items.ENHANCED_TOTEM)) {
                e.getInventory().setResult(null);
            }
            return;
        }

        // 강화된 돌풍구: 강화된 돌풍구를 다시 재료로 쓰는 것은 막는다
        if (keyed.getKey().equals(Recipes.windKey)) {
            for (ItemStack stack : matrix) {
                if (Items.is(stack, Items.ENHANCED_WIND_CHARGE)) {
                    e.getInventory().setResult(null);
                    return;
                }
            }
        }
    }

    /** 겉날개 갑옷: 우리 형판일 때만, 입력한 흉갑을 그대로 이어받아 활강 능력을 붙여준다 */
    @EventHandler
    public void onPrepareSmithing(PrepareSmithingEvent e) {
        SmithingInventory inv = e.getInventory();
        if (!(inv.getRecipe() instanceof Keyed keyed) || !keyed.getKey().equals(Recipes.armorKey)) {
            return;
        }
        ItemStack base = inv.getInputEquipment();
        if (base == null || !Items.is(inv.getInputTemplate(), Items.ELYTRA_TEMPLATE)) {
            e.setResult(null);
            return;
        }
        e.setResult(Items.elytraArmorFrom(base));
    }

    /** 강화된 돌풍구: 우클릭하면 기본 발사 대신 여러 개를 겹쳐서 한꺼번에 발사한다 */
    @EventHandler(ignoreCancelled = true)
    public void onUseEnhancedWindCharge(PlayerInteractEvent e) {
        Action action = e.getAction();
        if (e.getHand() == null || (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK)) {
            return;
        }
        if (!Items.is(e.getItem(), Items.ENHANCED_WIND_CHARGE)) {
            return;
        }
        Player p = e.getPlayer();
        Block clicked = e.getClickedBlock();
        // 상자 같은 상호작용 블럭을 우클릭한 경우(웅크리지 않았다면)에는 원래 동작을 우선한다
        if (action == Action.RIGHT_CLICK_BLOCK && clicked != null
                && clicked.getType().isInteractable() && !p.isSneaking()) {
            return;
        }

        e.setCancelled(true); // 마크 기본 발사(1개)는 막는다
        if (p.hasCooldown(Material.WIND_CHARGE)) {
            return;
        }
        fire(p);
        consumeOne(p, e.getHand());
        int cooldown = plugin.getConfig().getInt("enhanced-wind-charge.cooldown-ticks", 20);
        if (cooldown > 0) {
            p.setCooldown(Material.WIND_CHARGE, cooldown);
        }
    }

    /** 여러 개를 같은 자리에서 같은 방향으로 겹쳐 발사한다. 터질 때 힘이 합쳐진다. (formation: stack=겹침, row=가로, column=세로, queue=앞뒤) */
    private void fire(Player p) {
        int count = Math.max(1, plugin.getConfig().getInt("enhanced-wind-charge.count", 10));
        double spacing = plugin.getConfig().getDouble("enhanced-wind-charge.spacing", 0.7);
        double speed = plugin.getConfig().getDouble("enhanced-wind-charge.speed", 1.5);
        String formation = plugin.getConfig().getString("enhanced-wind-charge.formation", "stack").toLowerCase(Locale.ROOT);

        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        double yaw = Math.toRadians(eye.getYaw());
        Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw)); // 플레이어의 오른쪽
        Vector up = new Vector(0, 1, 0);
        Vector velocity = dir.clone().multiply(speed);
        Location base = eye.clone().add(dir.clone().multiply(0.6));

        for (int i = 0; i < count; i++) {
            double offset = (i - (count - 1) / 2.0) * spacing;
            Location spawn = base.clone();
            switch (formation) {
                case "row" -> spawn.add(right.clone().multiply(offset));
                case "column" -> spawn.add(up.clone().multiply(offset));
                case "queue" -> spawn.add(dir.clone().multiply(i * spacing));
                default -> { } // stack: 전부 같은 자리에 겹쳐서
            }
            p.getWorld().spawn(spawn, WindCharge.class, charge -> {
                charge.setShooter(p);
                charge.setVelocity(velocity.clone());
            });
        }
    }

    private void consumeOne(Player p, EquipmentSlot hand) {
        if (p.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        PlayerInventory inv = p.getInventory();
        ItemStack current = hand == EquipmentSlot.OFF_HAND ? inv.getItemInOffHand() : inv.getItemInMainHand();
        ItemStack next;
        if (current.getAmount() <= 1) {
            next = new ItemStack(Material.AIR);
        } else {
            next = current.clone();
            next.setAmount(current.getAmount() - 1);
        }
        if (hand == EquipmentSlot.OFF_HAND) {
            inv.setItemInOffHand(next);
        } else {
            inv.setItemInMainHand(next);
        }
    }
}
