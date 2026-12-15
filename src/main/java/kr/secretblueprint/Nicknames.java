package kr.secretblueprint;

import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;

/** 닉네임 저장/적용. 플레이어 데이터에 저장돼서 서버를 껐다 켜도 유지된다. */
public final class Nicknames implements Listener {
    private final NamespacedKey key;

    public Nicknames(SecretBlueprintPlugin plugin) {
        this.key = new NamespacedKey(plugin, "nickname");
    }

    public String get(Player p) {
        return p.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    /** 채팅 이름과 탭 목록 이름에 적용한다 (머리 위 이름표는 바뀌지 않는다) */
    public void apply(Player p) {
        String nick = get(p);
        Component name = nick == null ? null : Component.text(nick);
        p.displayName(name);
        p.playerListName(name);
    }

    public void set(Player p, String nick) {
        p.getPersistentDataContainer().set(key, PersistentDataType.STRING, nick);
        apply(p);
    }

    public void clear(Player p) {
        p.getPersistentDataContainer().remove(key);
        apply(p);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        apply(e.getPlayer());
    }
}
