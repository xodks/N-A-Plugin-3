package kr.secretblueprint;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /secretblueprint give <아이템> [플레이어] [개수]  (테스트/지급용, 관리자 전용) */
public final class BlueprintCommand extends Command {
    private static final List<String> IDS = List.of(
            "notch_apple", "radiation_potion", "radiation_arrow", "steroid", "elytra_template", "elytra_armor",
            "enhanced_wind_charge", "totem", "enhanced_totem", "enchanted_golden_carrot");

    public BlueprintCommand() {
        super("secretblueprint");
        setAliases(List.of("시크릿블루프린트", "블루프린트"));
        setDescription("시크릿 블루프린트 아이템 지급 (관리자)");
        setUsage("/secretblueprint give <아이템> [플레이어] [개수]");
        setPermission("secretblueprint.admin");
    }

    private static ItemStack create(String id) {
        return switch (id) {
            case "notch_apple" -> new ItemStack(Material.ENCHANTED_GOLDEN_APPLE);
            case "radiation_potion" -> Items.radiationPotion();
            case "radiation_arrow" -> Items.radiationArrow(1);
            case "steroid" -> Items.steroid();
            case "elytra_template" -> Items.elytraTemplate();
            case "elytra_armor" -> Items.elytraArmorFrom(new ItemStack(Material.NETHERITE_CHESTPLATE));
            case "enhanced_wind_charge" -> Items.enhancedWindCharge(1);
            case "totem" -> new ItemStack(Material.TOTEM_OF_UNDYING);
            case "enhanced_totem" -> Items.enhancedTotem();
            case "enchanted_golden_carrot" -> Items.enchantedGoldenCarrot(1);
            default -> null;
        };
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (!testPermission(sender)) {
            return true;
        }
        if (args.length < 2 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage("사용법: /secretblueprint give <" + String.join("|", IDS) + "> [플레이어] [개수]");
            return true;
        }
        ItemStack item = create(args[1].toLowerCase(Locale.ROOT));
        if (item == null) {
            sender.sendMessage("알 수 없는 아이템이에요: " + args[1]);
            return true;
        }
        Player target = null;
        if (args.length >= 3) {
            target = Bukkit.getPlayerExact(args[2]);
        } else if (sender instanceof Player p) {
            target = p;
        }
        if (target == null) {
            sender.sendMessage("대상 플레이어를 찾을 수 없어요.");
            return true;
        }
        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[3])));
            } catch (NumberFormatException ignored) {
                sender.sendMessage("개수는 숫자로 적어주세요.");
                return true;
            }
        }
        item.setAmount(amount);
        for (ItemStack leftover : target.getInventory().addItem(item).values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), leftover);
        }
        sender.sendMessage(target.getName() + " 에게 " + args[1] + " x" + amount + " 을(를) 지급했어요.");
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("secretblueprint.admin")) {
            return out;
        }
        if (args.length == 1) {
            out.add("give");
        } else if (args.length == 2) {
            for (String id : IDS) {
                if (id.startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(id);
                }
            }
        } else if (args.length == 3) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT))) {
                    out.add(p.getName());
                }
            }
        }
        return out;
    }
}
