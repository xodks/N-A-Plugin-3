package kr.secretblueprint;

import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;

/** 이 플러그인이 만드는 아이템들. 아이템마다 숨은 id 표시를 달아서 구분한다. */
public final class Items {
    public static final String RADIATION_STAGE_1 = "radiation_stage_1";
    public static final String RADIATION_POTION = "radiation_potion";
    public static final String RADIATION_ARROW = "radiation_arrow";
    public static final String STEROID_STAGE_1 = "steroid_stage_1";
    public static final String STEROID_STAGE_2 = "steroid_stage_2";
    public static final String STEROID = "steroid";
    public static final String ELYTRA_TEMPLATE = "elytra_template";
    public static final String ELYTRA_ARMOR = "elytra_armor";
    public static final String ENHANCED_WIND_CHARGE = "enhanced_wind_charge";
    public static final String ENHANCED_TOTEM = "enhanced_totem";
    public static final String ENCHANTED_GOLDEN_CARROT = "enchanted_golden_carrot";

    private static final TextColor RADIATION_COLOR = TextColor.color(0x39FF14);
    private static final TextColor STEROID_COLOR = TextColor.color(0xFF4500);

    private static NamespacedKey idKey;
    private static FileConfiguration cfg;

    private Items() {
    }

    public static void init(SecretBlueprintPlugin plugin) {
        idKey = new NamespacedKey(plugin, "id");
        cfg = plugin.getConfig();
    }

    // ---------- 공통 도우미 ----------

    private static Component name(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Component lore(String text) {
        return Component.text(text, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false);
    }

    private static void tag(ItemMeta meta, String id) {
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);
    }

    /** 이 아이템이 해당 id 의 우리 아이템인지 */
    public static boolean is(ItemStack item, String id) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        String found = item.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        return id.equals(found);
    }

    private static PotionEffect effect(PotionEffectType type, int seconds, int level, int scale) {
        return new PotionEffect(type, seconds * 20 * scale, Math.max(0, level - 1));
    }

    private static ItemStack potionLike(Material material, String id, String displayName, TextColor nameColor,
                                        Color color, List<Component> lore, List<PotionEffect> effects) {
        ItemStack item = new ItemStack(material);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        meta.displayName(name(displayName, nameColor));
        meta.setColor(color);
        if (lore != null) {
            meta.lore(lore);
        }
        for (PotionEffect e : effects) {
            meta.addCustomEffect(e, true);
        }
        tag(meta, id);
        item.setItemMeta(meta);
        return item;
    }

    /** 마크 기본 물약 (양조 단계의 재료로 쓰임) */
    public static ItemStack vanillaPotion(PotionType type) {
        ItemStack item = new ItemStack(Material.POTION);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        meta.setBasePotionType(type);
        item.setItemMeta(meta);
        return item;
    }

    // ---------- 방사능 ----------

    /** 방사능 효과 목록. 화살은 맞을 때 시간이 1/8로 줄어서 8배로 저장한다. */
    private static List<PotionEffect> radiationEffects(boolean arrow) {
        String base = arrow ? "radiation.arrow-seconds." : "radiation.potion-seconds.";
        int scale = arrow ? 8 : 1;
        List<PotionEffect> list = new ArrayList<>();
        list.add(effect(PotionEffectType.WITHER, cfg.getInt(base + "wither", arrow ? 30 : 15), cfg.getInt("radiation.wither-level", 2), scale));
        list.add(effect(PotionEffectType.POISON, cfg.getInt(base + "poison", arrow ? 30 : 20), cfg.getInt("radiation.poison-level", 2), scale));
        list.add(effect(PotionEffectType.HUNGER, cfg.getInt(base + "hunger", arrow ? 30 : 30), cfg.getInt("radiation.hunger-level", 2), scale));
        list.add(effect(PotionEffectType.NAUSEA, cfg.getInt(base + "nausea", arrow ? 30 : 15), 1, scale));
        return list;
    }

    public static ItemStack radiationStage1() {
        return potionLike(Material.POTION, RADIATION_STAGE_1, "불안정한 물약", NamedTextColor.DARK_GREEN,
                Color.fromRGB(0x6B8E23), List.of(lore("아직 완성되지 않았다.")), List.of());
    }

    public static ItemStack radiationPotion() {
        return potionLike(Material.POTION, RADIATION_POTION, "방사능 물약", RADIATION_COLOR,
                Color.fromRGB(0x39FF14), List.of(lore("마시면 위험하다.")), radiationEffects(false));
    }

    public static ItemStack radiationArrow(int amount) {
        ItemStack item = potionLike(Material.TIPPED_ARROW, RADIATION_ARROW, "방사능 화살", RADIATION_COLOR,
                Color.fromRGB(0x39FF14), List.of(lore("맞은 상대를 서서히 무너뜨린다.")), radiationEffects(true));
        item.setAmount(amount);
        return item;
    }

    // ---------- 스테로이드 ----------

    public static ItemStack steroidStage1() {
        return potionLike(Material.POTION, STEROID_STAGE_1, "수상한 물약", NamedTextColor.DARK_RED,
                Color.fromRGB(0x8B1A1A), List.of(lore("아직 완성되지 않았다.")), List.of());
    }

    public static ItemStack steroidStage2() {
        return potionLike(Material.POTION, STEROID_STAGE_2, "끈적한 물약", NamedTextColor.DARK_RED,
                Color.fromRGB(0xB22222), List.of(lore("아직 완성되지 않았다.")), List.of());
    }

    public static ItemStack steroid() {
        int buff = cfg.getInt("steroid.buff-seconds", 300);
        int debuff = cfg.getInt("steroid.debuff-seconds", 30);
        List<PotionEffect> effects = new ArrayList<>();
        effects.add(effect(PotionEffectType.STRENGTH, buff, cfg.getInt("steroid.strength-level", 2), 1));
        effects.add(effect(PotionEffectType.SPEED, buff, cfg.getInt("steroid.speed-level", 2), 1));
        effects.add(effect(PotionEffectType.RESISTANCE, buff, cfg.getInt("steroid.resistance-level", 2), 1));
        effects.add(effect(PotionEffectType.SLOWNESS, debuff, 1, 1));
        effects.add(effect(PotionEffectType.NAUSEA, debuff, 1, 1));
        effects.add(effect(PotionEffectType.DARKNESS, debuff, 1, 1));
        return potionLike(Material.POTION, STEROID, "스테로이드", STEROID_COLOR,
                Color.fromRGB(0xFF4500), List.of(lore("강해지는 대신 대가를 치른다.")), effects);
    }

    // ---------- 강화된 돌풍구 ----------

    /** 겉모습은 돌풍구, 쓰면 한 번에 여러 개가 날아간다 (동작은 BlueprintListener) */
    public static ItemStack enhancedWindCharge(int amount) {
        int count = cfg.getInt("enhanced-wind-charge.count", 10);
        ItemStack item = new ItemStack(Material.WIND_CHARGE, amount);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("강화된 돌풍구", NamedTextColor.AQUA));
        meta.lore(List.of(lore("한 번에 " + count + "개가 겹쳐서 날아간다.")));
        tag(meta, ENHANCED_WIND_CHARGE);
        item.setItemMeta(meta);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return item;
    }

    // ---------- 강화된 불사의 토템 / 인챈트된 황금 당근 ----------

    /** 겉모습은 불사의 토템, 죽음을 막아도 사라지지 않는다 (동작은 EffectsListener) */
    public static ItemStack enhancedTotem() {
        ItemStack item = new ItemStack(Material.TOTEM_OF_UNDYING);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("강화된 불사의 토템", NamedTextColor.GOLD));
        meta.lore(List.of(lore("죽음을 막아주고, 사라지지 않는다.")));
        tag(meta, ENHANCED_TOTEM);
        item.setItemMeta(meta);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return item;
    }

    /** 먹으면 포화 효과가 붙는 황금 당근 (동작은 EffectsListener) */
    public static ItemStack enchantedGoldenCarrot(int amount) {
        int seconds = cfg.getInt("golden-carrot.saturation-seconds", 15);
        ItemStack item = new ItemStack(Material.GOLDEN_CARROT, amount);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("인챈트된 황금 당근", NamedTextColor.YELLOW));
        meta.lore(List.of(lore("먹으면 " + seconds + "초 동안 포화 효과가 생긴다.")));
        tag(meta, ENCHANTED_GOLDEN_CARROT);
        item.setItemMeta(meta);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return item;
    }

    // ---------- 겉날개 갑옷 ----------

    /** 종이에 형판 모양을 입힌 아이템 (진짜 형판이 아니라서 마크 기본 대장간 레시피에 안 걸린다) */
    public static ItemStack elytraTemplate() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("겉날개 갑옷 형판", NamedTextColor.LIGHT_PURPLE));
        meta.lore(List.of(lore("대장간에서 네더라이트 흉갑과 겉날개를 합친다.")));
        tag(meta, ELYTRA_TEMPLATE);
        item.setItemMeta(meta);
        item.setData(DataComponentTypes.ITEM_MODEL, Key.key("minecraft:netherite_upgrade_smithing_template"));
        return item;
    }

    /** 흉갑을 복사해서 활강 능력을 붙인다. 인챈트, 장식 등은 그대로 유지된다. */
    public static ItemStack elytraArmorFrom(ItemStack base) {
        ItemStack item = base.clone();
        item.setAmount(1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("겉날개 갑옷", NamedTextColor.LIGHT_PURPLE));
        meta.lore(List.of(lore("입고 있으면 겉날개처럼 활강할 수 있다.")));
        tag(meta, ELYTRA_ARMOR);
        item.setItemMeta(meta);
        item.setData(DataComponentTypes.GLIDER);
        return item;
    }
}
