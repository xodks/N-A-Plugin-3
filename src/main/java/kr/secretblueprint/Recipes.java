package kr.secretblueprint;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.BrewingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;

/** 모든 레시피 등록. 레시피북에는 알려주지 않으니 재료를 직접 올려야 만들어진다(시크릿). */
public final class Recipes {
    public static NamespacedKey arrowKey;
    public static NamespacedKey armorKey;
    public static NamespacedKey windKey;
    public static NamespacedKey enhancedTotemKey;

    private Recipes() {
    }

    public static void registerAll(SecretBlueprintPlugin plugin) {
        List<Recipe> all = new ArrayList<>();

        // 노치 사과: 금 블럭 8 + 사과
        ShapedRecipe notch = new ShapedRecipe(key(plugin, "notch_apple"), new ItemStack(Material.ENCHANTED_GOLDEN_APPLE));
        notch.shape("GGG", "GAG", "GGG");
        notch.setIngredient('G', Material.GOLD_BLOCK);
        notch.setIngredient('A', Material.APPLE);
        all.add(notch);

        // 방사능 화살: 화살 8 + 가운데 방사능 물약 (가운데가 진짜 방사능 물약인지는 리스너에서 확인)
        arrowKey = key(plugin, "radiation_arrow");
        ShapedRecipe arrow = new ShapedRecipe(arrowKey, Items.radiationArrow(8));
        arrow.shape("AAA", "APA", "AAA");
        arrow.setIngredient('A', Material.ARROW);
        arrow.setIngredient('P', Material.POTION);
        all.add(arrow);

        // 강화된 돌풍구: 돌풍구 8 + 가운데 돌풍 막대(브리즈 막대) → 4개
        //   (강화된 돌풍구를 다시 재료로 쓰는 것은 리스너에서 막는다)
        windKey = key(plugin, "enhanced_wind_charge");
        ShapedRecipe wind = new ShapedRecipe(windKey, Items.enhancedWindCharge(4));
        wind.shape("WWW", "WBW", "WWW");
        wind.setIngredient('W', Material.WIND_CHARGE);
        wind.setIngredient('B', Material.BREEZE_ROD);
        all.add(wind);

        // 불사의 토템: 금 주괴 4 + 에메랄드 4 + 가운데 다이아몬드
        ShapedRecipe totem = new ShapedRecipe(key(plugin, "totem_of_undying"), new ItemStack(Material.TOTEM_OF_UNDYING));
        totem.shape("GEG", "ENE", "GEG");
        totem.setIngredient('G', Material.GOLD_INGOT);
        totem.setIngredient('E', Material.EMERALD);
        totem.setIngredient('N', Material.DIAMOND);
        all.add(totem);

        // 강화된 불사의 토템 (가운데 불사의 토템)
        //   금 주괴    메아리 조각   금 주괴
        //   다이아     불사의 토템   다이아
        //   금 주괴    자수정 조각   금 주괴
        //   (강화된 토템을 다시 재료로 쓰는 것은 리스너에서 막는다)
        enhancedTotemKey = key(plugin, "enhanced_totem");
        ShapedRecipe enhancedTotem = new ShapedRecipe(enhancedTotemKey, Items.enhancedTotem());
        enhancedTotem.shape("GEG", "DTD", "GSG");
        enhancedTotem.setIngredient('G', Material.GOLD_INGOT);
        enhancedTotem.setIngredient('E', Material.ECHO_SHARD);
        enhancedTotem.setIngredient('D', Material.DIAMOND);
        enhancedTotem.setIngredient('S', Material.AMETHYST_SHARD);
        enhancedTotem.setIngredient('T', Material.TOTEM_OF_UNDYING);
        all.add(enhancedTotem);

        // 인챈트된 황금 당근: 금 주괴 8 + 가운데 당근
        ShapedRecipe carrot = new ShapedRecipe(key(plugin, "enchanted_golden_carrot"), Items.enchantedGoldenCarrot(1));
        carrot.shape("III", "ICI", "III");
        carrot.setIngredient('I', Material.GOLD_INGOT);
        carrot.setIngredient('C', Material.CARROT);
        all.add(carrot);

        // 겉날개 갑옷 형판
        //   엔드 돌   네더라이트   엔드 돌
        //   엔드 돌   팬텀 막     엔드 돌
        //   엔드 돌   엔드 돌     엔드 돌
        ShapedRecipe template = new ShapedRecipe(key(plugin, "elytra_template"), Items.elytraTemplate());
        template.shape("ENE", "EPE", "EEE");
        template.setIngredient('E', Material.END_STONE);
        template.setIngredient('N', Material.NETHERITE_INGOT);
        template.setIngredient('P', Material.PHANTOM_MEMBRANE);
        all.add(template);

        // 겉날개 갑옷: 대장간 (형판 + 네더라이트 흉갑 + 겉날개). 결과는 리스너에서 만든다.
        armorKey = key(plugin, "elytra_armor");
        all.add(new SmithingTransformRecipe(
                armorKey,
                Items.elytraArmorFrom(new ItemStack(Material.NETHERITE_CHESTPLATE)),
                new RecipeChoice.MaterialChoice(Material.PAPER),
                new RecipeChoice.MaterialChoice(Material.NETHERITE_CHESTPLATE),
                new RecipeChoice.MaterialChoice(Material.ELYTRA),
                true));

        // 방사능 물약 (양조대): 네더 사마귀 → 거미 눈 (마크 기본: 독 물약) → 위더 장미 → 스컬크
        all.add(brew(plugin, "radiation_1",
                Items.vanillaPotion(PotionType.POISON), Material.WITHER_ROSE, Items.radiationStage1()));
        all.add(brew(plugin, "radiation_2",
                Items.radiationStage1(), Material.SCULK, Items.radiationPotion()));

        // 스테로이드 (양조대): 네더 사마귀 (마크 기본: 어색한 물약) → 양귀비 → 뼈 → 황금 사과
        all.add(brew(plugin, "steroid_1",
                Items.vanillaPotion(PotionType.AWKWARD), Material.POPPY, Items.steroidStage1()));
        all.add(brew(plugin, "steroid_2",
                Items.steroidStage1(), Material.BONE, Items.steroidStage2()));
        all.add(brew(plugin, "steroid_3",
                Items.steroidStage2(), Material.GOLDEN_APPLE, Items.steroid()));

        for (Recipe r : all) {
            NamespacedKey k = ((org.bukkit.Keyed) r).getKey();
            Bukkit.removeRecipe(k); // /reload 로 중복 등록될 때를 대비
            if (!Bukkit.addRecipe(r)) {
                plugin.getLogger().warning("레시피를 등록하지 못했어요: " + k);
            }
        }
        plugin.getLogger().info("레시피 " + all.size() + "개 등록 완료");
    }

    private static NamespacedKey key(SecretBlueprintPlugin plugin, String name) {
        return new NamespacedKey(plugin, name);
    }

    private static BrewingRecipe brew(SecretBlueprintPlugin plugin, String name, ItemStack input,
                                      Material ingredient, ItemStack result) {
        return new BrewingRecipe(
                key(plugin, name),
                result,
                new RecipeChoice.ExactChoice(input),
                new RecipeChoice.MaterialChoice(ingredient));
    }
}
