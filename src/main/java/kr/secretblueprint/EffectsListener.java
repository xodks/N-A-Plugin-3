package kr.secretblueprint;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 방사능 화살의 추가 효과, 강화된 불사의 토템, 인챈트된 황금 당근 동작 */
public final class EffectsListener implements Listener {
    private final SecretBlueprintPlugin plugin;
    private final NamespacedKey arrowKey;
    private final Map<UUID, Long> totemReadyAt = new HashMap<>();
    private boolean applying = false; // 우리가 주는 추가 피해가 다시 우리 이벤트를 부르는 것을 막는다

    public EffectsListener(SecretBlueprintPlugin plugin) {
        this.plugin = plugin;
        this.arrowKey = new NamespacedKey(plugin, "radiation_arrow_shot");
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    // ---------- 방사능 화살: 즉시 피해 + 프로즌 ----------

    /** 방사능 화살을 쏘면 날아가는 화살에 표시를 달아둔다 */
    @EventHandler(ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent e) {
        if (!Items.is(e.getConsumable(), Items.RADIATION_ARROW)) {
            return;
        }
        e.getProjectile().getPersistentDataContainer().set(arrowKey, PersistentDataType.BYTE, (byte) 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onArrowHit(EntityDamageByEntityEvent e) {
        if (applying) {
            return;
        }
        if (!(e.getDamager() instanceof AbstractArrow arrow)
                || !arrow.getPersistentDataContainer().has(arrowKey, PersistentDataType.BYTE)
                || !(e.getEntity() instanceof LivingEntity target)) {
            return;
        }
        LivingEntity shooter = arrow.getShooter() instanceof LivingEntity s ? s : null;
        // 화살 피해가 끝난 다음 틱에 추가 효과를 준다
        Bukkit.getScheduler().runTask(plugin, () -> applyRadiation(target, shooter));
    }

    private void applyRadiation(LivingEntity target, LivingEntity shooter) {
        if (!target.isValid() || target.isDead()) {
            return;
        }
        double damage = cfg().getDouble("radiation.arrow-instant-damage", 8);
        if (damage > 0) {
            DamageSource.Builder builder = DamageSource.builder(DamageType.MAGIC); // 방어력 무시
            if (shooter != null) {
                builder.withCausingEntity(shooter);
            }
            target.setNoDamageTicks(0); // 직전 화살 피해의 무적 시간에 막히지 않게
            applying = true;
            try {
                target.damage(damage, builder.build());
            } finally {
                applying = false;
            }
        }

        int seconds = cfg().getInt("radiation.arrow-frozen-seconds", 10);
        if (seconds > 0 && target.isValid() && !target.isDead()) {
            final int totalTicks = seconds * 20;
            new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    if (!target.isValid() || target.isDead() || ticks >= totalTicks) {
                        cancel();
                        return;
                    }
                    target.setFreezeTicks(target.getMaxFreezeTicks()); // 꽁꽁 언 상태 유지
                    ticks += 2;
                }
            }.runTaskTimer(plugin, 0L, 2L);
        }
    }

    // ---------- 강화된 불사의 토템 ----------

    @EventHandler(ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent e) {
        if (!(e.getEntity() instanceof Player p)) {
            return;
        }
        PlayerInventory inv = p.getInventory();
        // 마크는 주로 쓰는 손의 토템을 먼저 쓴다
        EquipmentSlot slot;
        ItemStack used;
        if (inv.getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING) {
            slot = EquipmentSlot.HAND;
            used = inv.getItemInMainHand();
        } else if (inv.getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING) {
            slot = EquipmentSlot.OFF_HAND;
            used = inv.getItemInOffHand();
        } else {
            return;
        }
        if (!Items.is(used, Items.ENHANCED_TOTEM)) {
            return;
        }

        // 다시 쓸 수 있을 때까지 시간 (0이면 제한 없음)
        long cooldownMs = cfg().getInt("totem.enhanced.reuse-cooldown-seconds", 10) * 1000L;
        long now = System.currentTimeMillis();
        if (cooldownMs > 0) {
            if (totemReadyAt.getOrDefault(p.getUniqueId(), 0L) > now) {
                e.setCancelled(true); // 아직 못 쓰는 상태
                return;
            }
            totemReadyAt.put(p.getUniqueId(), now + cooldownMs);
        }

        ItemStack keep = used.clone();
        Bukkit.getScheduler().runTask(plugin, () -> {
            // 마크가 토템을 소모한 뒤, 같은 자리에 되돌려준다
            ItemStack current = slot == EquipmentSlot.OFF_HAND ? inv.getItemInOffHand() : inv.getItemInMainHand();
            if (current.getType().isAir()) {
                if (slot == EquipmentSlot.OFF_HAND) {
                    inv.setItemInOffHand(keep);
                } else {
                    inv.setItemInMainHand(keep);
                }
            } else {
                for (ItemStack leftover : inv.addItem(keep).values()) {
                    p.getWorld().dropItemNaturally(p.getLocation(), leftover);
                }
            }
            if (cooldownMs > 0 && p.isOnline()) {
                p.sendActionBar(Component.text("강화된 불사의 토템 재사용 대기 " + (cooldownMs / 1000) + "초",
                        NamedTextColor.GOLD));
            }
            // 기본 토템의 효과를 지우고 약간 줄인 효과로 바꾼다
            if (p.isOnline() && !p.isDead()) {
                p.removePotionEffect(PotionEffectType.REGENERATION);
                p.removePotionEffect(PotionEffectType.ABSORPTION);
                p.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION,
                        cfg().getInt("totem.enhanced.regeneration-seconds", 30) * 20,
                        Math.max(0, cfg().getInt("totem.enhanced.regeneration-level", 2) - 1)));
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION,
                        cfg().getInt("totem.enhanced.absorption-seconds", 5) * 20,
                        Math.max(0, cfg().getInt("totem.enhanced.absorption-level", 1) - 1)));
                p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE,
                        cfg().getInt("totem.enhanced.fire-resistance-seconds", 25) * 20, 0));
            }
        });
    }

    // ---------- 인챈트된 황금 당근 ----------

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent e) {
        if (!Items.is(e.getItem(), Items.ENCHANTED_GOLDEN_CARROT)) {
            return;
        }
        int seconds = cfg().getInt("golden-carrot.saturation-seconds", 15);
        int level = cfg().getInt("golden-carrot.saturation-level", 1);
        e.getPlayer().addPotionEffect(new PotionEffect(PotionEffectType.SATURATION,
                seconds * 20, Math.max(0, level - 1)));
    }
}
