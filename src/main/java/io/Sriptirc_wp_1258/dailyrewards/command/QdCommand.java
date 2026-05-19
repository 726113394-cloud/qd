package io.Sriptirc_wp_1258.dailyrewards.command;

import io.Sriptirc_wp_1258.dailyrewards.Dailyrewards;
import io.Sriptirc_wp_1258.dailyrewards.config.ConfigManager;
import io.Sriptirc_wp_1258.dailyrewards.data.PlayerDataManager;
import io.Sriptirc_wp_1258.dailyrewards.data.PlayerDataManager.PlayerRecord;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class QdCommand implements CommandExecutor {

    private final Dailyrewards plugin;
    private final ConfigManager configManager;
    private final PlayerDataManager dataManager;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public QdCommand(Dailyrewards plugin, ConfigManager configManager, PlayerDataManager dataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.dataManager = dataManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("只有玩家才能签到！");
            return true;
        }

        Player player = (Player) sender;
        String today = LocalDate.now().format(DATE_FMT);

        // 获取玩家数据
        PlayerRecord record = dataManager.getOrCreateRecord(player.getUniqueId());

        // 检查今天是否已经签到
        if (today.equals(record.getLastSignDate())) {
            // 已经签到过了
            for (String msg : configManager.getAlreadySignedMessage()) {
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', msg));
            }
            return true;
        }

        // ---- 执行签到 ----
        // 1. 更新签到日期
        dataManager.updateSignDate(player.getUniqueId(), today);

        // 2. 累加签到次数
        dataManager.addSignDay(player.getUniqueId());
        int newTotalDays = record.getTotalSignDays() + 1;

        // 3. 发放签到奖励
        giveSignRewards(player);

        // 4. 检查里程碑奖励
        if (configManager.hasMilestone(newTotalDays)) {
            giveMilestoneReward(player, newTotalDays);
        }

        // 5. 发送签到成功消息
        for (String msg : configManager.getSignMessage()) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', msg));
        }

        return true;
    }

    /**
     * 发放签到奖励
     */
    private void giveSignRewards(Player player) {
        for (ConfigManager.RewardEntry entry : configManager.getSignRewards()) {
            executeReward(player, entry.getValue().replace("%player%", player.getName()), entry.getType());
        }
    }

    /**
     * 发放里程碑奖励
     */
    private void giveMilestoneReward(Player player, int totalDays) {
        List<ConfigManager.RewardEntry> rewards = configManager.getMilestoneReward(totalDays);
        for (ConfigManager.RewardEntry entry : rewards) {
            String value = entry.getValue()
                .replace("%player%", player.getName())
                .replace("%days%", String.valueOf(totalDays));
            executeReward(player, value, entry.getType());
        }
        // 里程碑提示
        player.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&e✦ 恭喜累计签到 " + totalDays + " 天！获得额外奖励！"));
    }

    /**
     * 执行单条奖励
     */
    private void executeReward(Player player, String value, String type) {
        switch (type.toLowerCase()) {
            case "command":
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), value);
                break;
            case "message":
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', value));
                break;
            case "item":
                String[] parts = value.split(":");
                if (parts.length >= 2) {
                    try {
                        org.bukkit.Material material = org.bukkit.Material.valueOf(parts[0].toUpperCase());
                        int amount = Integer.parseInt(parts[1]);
                        player.getInventory().addItem(new org.bukkit.inventory.ItemStack(material, amount));
                    } catch (Exception e) {
                        plugin.getLogger().warning("无效的物品配置: " + value);
                    }
                }
                break;
        }
    }
}
