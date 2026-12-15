package kr.secretblueprint;

import org.bukkit.plugin.java.JavaPlugin;

public final class SecretBlueprintPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Items.init(this);
        Recipes.registerAll(this);
        Nicknames nicknames = new Nicknames(this);
        getServer().getPluginManager().registerEvents(new BlueprintListener(this), this);
        getServer().getPluginManager().registerEvents(nicknames, this);
        getServer().getPluginManager().registerEvents(new EffectsListener(this), this);
        getServer().getCommandMap().register("secretblueprint", new BlueprintCommand());
        getServer().getCommandMap().register("secretblueprint", new NameCommand(nicknames));
        getLogger().info("SecretBlueprint 활성화 완료");
    }
}
