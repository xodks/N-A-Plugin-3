package kr.secretblueprint;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** /name set "닉네임"  |  /name reset  |  /name */
public final class NameCommand extends Command {
    private static final Pattern VALID = Pattern.compile("^[\\p{L}\\p{N} _-]{1,16}$");

    private final Nicknames nicknames;

    public NameCommand(Nicknames nicknames) {
        super("name");
        this.nicknames = nicknames;
        setDescription("닉네임 바꾸기");
        setUsage("/name set \"닉네임\"");
    }

    private static void say(CommandSender to, String text, NamedTextColor color) {
        to.sendMessage(Component.text("[서버] ", NamedTextColor.DARK_GRAY).append(Component.text(text, color)));
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("플레이어만 사용할 수 있어요.");
            return true;
        }
        if (args.length == 0) {
            String nick = nicknames.get(p);
            say(p, nick == null ? "닉네임이 설정되어 있지 않아요. /name set \"닉네임\"" : "내 닉네임: " + nick, NamedTextColor.YELLOW);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "set" -> set(p, args);
            case "reset" -> {
                nicknames.clear(p);
                say(p, "닉네임을 원래 이름으로 되돌렸어요.", NamedTextColor.GREEN);
            }
            default -> say(p, "사용법: /name set \"닉네임\"  |  /name reset", NamedTextColor.YELLOW);
        }
        return true;
    }

    private void set(Player p, String[] args) {
        if (args.length < 2) {
            say(p, "사용법: /name set \"닉네임\"", NamedTextColor.YELLOW);
            return;
        }
        String nick = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        nick = stripQuotes(nick);
        if (!VALID.matcher(nick).matches() || nick.isBlank()) {
            say(p, "닉네임은 1~16자의 글자, 숫자, 띄어쓰기, _, - 만 쓸 수 있어요.", NamedTextColor.RED);
            return;
        }
        if (isTaken(p, nick)) {
            say(p, "이미 다른 사람이 쓰고 있는 이름이에요.", NamedTextColor.RED);
            return;
        }
        nicknames.set(p, nick);
        say(p, "닉네임을 `" + nick + "` 으로 바꿨어요! (채팅과 탭 목록에 적용돼요)", NamedTextColor.GREEN);
    }

    /** "닉네임" 처럼 따옴표로 감싼 경우 따옴표를 벗긴다 */
    private static String stripQuotes(String s) {
        if (s.length() >= 2) {
            char first = s.charAt(0);
            char last = s.charAt(s.length() - 1);
            boolean quoted = (first == '"' && last == '"') || (first == '\'' && last == '\'')
                    || (first == '“' && last == '”') || (first == '‘' && last == '’');
            if (quoted) {
                return s.substring(1, s.length() - 1).trim();
            }
        }
        return s;
    }

    /** 지금 접속 중인 다른 플레이어의 이름/닉네임과 겹치면 막는다 */
    private boolean isTaken(Player self, String nick) {
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(self)) {
                continue;
            }
            if (other.getName().equalsIgnoreCase(nick)) {
                return true;
            }
            String otherNick = nicknames.get(other);
            if (otherNick != null && otherNick.equalsIgnoreCase(nick)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("set", "reset")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(s);
                }
            }
        }
        return out;
    }
}
