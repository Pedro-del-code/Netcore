package dev.networkcore;

import dev.networkcore.command.CoreCommand;
import dev.networkcore.command.EconomyCommands;
import dev.networkcore.command.MissionCommand;
import dev.networkcore.command.ModesCommand;
import dev.networkcore.command.RankCommand;
import dev.networkcore.command.SpawnCommands;
import dev.networkcore.economy.YamlEconomyService;
import dev.networkcore.event.AnnouncementService;
import dev.networkcore.event.ScheduleService;
import dev.networkcore.listener.JoinListener;
import dev.networkcore.menu.JoinItemListener;
import dev.networkcore.menu.ModeMenu;
import dev.networkcore.message.MessageService;
import dev.networkcore.mission.MissionListener;
import dev.networkcore.mission.MissionManager;
import dev.networkcore.platform.PlatformDetector;
import dev.networkcore.rank.LuckPermsRankProvider;
import dev.networkcore.rank.NoOpRankProvider;
import dev.networkcore.rank.RankListener;
import dev.networkcore.rank.RankProvider;
import dev.networkcore.teleport.LocationService;
import dev.networkcore.teleport.TeleportService;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Classe principal do NetworkCore. Cria os serviços, registra comandos e
 * ouvintes, e coordena o /networkcore reload. A lógica de cada recurso fica
 * em seu próprio pacote (teleport, menu, rank, economy, mission, event).
 */
public final class NetworkCore extends JavaPlugin {

    private MessageService messages;
    private LocationService locations;
    private YamlEconomyService economy;
    private MissionManager missions;
    private RankProvider ranks;
    private RankListener rankListener;
    private AnnouncementService announcements;
    private ScheduleService schedule;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        messages = new MessageService(this);
        messages.load();

        PlatformDetector platform = new PlatformDetector(this);
        locations = new LocationService(this);
        TeleportService teleports = new TeleportService(this, messages);
        economy = new YamlEconomyService(this);
        missions = new MissionManager(this, economy, messages);
        ranks = createRankProvider();
        rankListener = new RankListener(this, ranks);
        ModeMenu modeMenu = new ModeMenu(this, messages, locations, teleports);
        JoinItemListener joinItem = new JoinItemListener(this, messages, modeMenu);
        announcements = new AnnouncementService(this, messages);
        schedule = new ScheduleService(this, messages);

        // Ouvintes
        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(teleports, this);
        pm.registerEvents(modeMenu, this);
        pm.registerEvents(joinItem, this);
        pm.registerEvents(rankListener, this);
        pm.registerEvents(new MissionListener(missions), this);
        pm.registerEvents(schedule, this);
        pm.registerEvents(new JoinListener(this, messages, platform, locations, joinItem, schedule), this);

        // Comandos
        SpawnCommands spawnCommands = new SpawnCommands(locations, teleports, messages);
        for (String name : new String[]{"spawn", "setspawn", "warp", "warps", "setwarp", "delwarp"}) {
            register(name, spawnCommands);
        }
        register("modos", new ModesCommand(modeMenu, messages));
        EconomyCommands economyCommands = new EconomyCommands(economy, messages);
        for (String name : new String[]{"saldo", "pagar", "eco"}) {
            register(name, economyCommands);
        }
        register("missoes", new MissionCommand(missions, messages));
        register("rank", new RankCommand(ranks, messages));
        register("networkcore", new CoreCommand(this, messages));

        // Atualiza a lista TAB quando o LuckPerms recalcula os dados de alguém.
        ranks.onUserChange(uuid -> getServer().getScheduler().runTask(this, () -> {
            Player player = getServer().getPlayer(uuid);
            if (player != null) {
                rankListener.refreshTab(player);
            }
        }));

        announcements.start();
        schedule.start();
        getLogger().info("NetworkCore ativado. LuckPerms: " + (ranks.isAvailable() ? "sim" : "não"));
    }

    @Override
    public void onDisable() {
        if (ranks != null) {
            ranks.close();
        }
        if (announcements != null) {
            announcements.stop();
        }
        if (schedule != null) {
            schedule.stop();
        }
        // Gravação síncrona: tarefas assíncronas não podem ser agendadas aqui.
        if (economy != null) {
            economy.shutdown();
        }
        if (missions != null) {
            missions.shutdown();
        }
        if (locations != null) {
            locations.saveNow();
        }
    }

    /** Recarrega config.yml e messages.yml sem reiniciar o servidor. */
    public void reloadAll() {
        reloadConfig();
        messages.load();
        missions.reload();
        rankListener.reload();
        announcements.start();
        schedule.start();
    }

    /** Usa o LuckPerms se estiver ativo; senão, um provedor vazio. */
    private RankProvider createRankProvider() {
        if (getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            try {
                return new LuckPermsRankProvider(this);
            } catch (Exception | LinkageError e) {
                getLogger().warning("Falha ao ligar ao LuckPerms: " + e.getMessage());
            }
        } else {
            getLogger().info("LuckPerms não encontrado: prefixos e grupos ficam desativados.");
        }
        return new NoOpRankProvider();
    }

    private void register(String name, TabExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Comando '" + name + "' não está no plugin.yml.");
            return;
        }
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }
}
