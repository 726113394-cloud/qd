package io.Sriptirc_wp_1258.dailyrewards.listener;

import io.Sriptirc_wp_1258.dailyrewards.Dailyrewards;
import io.Sriptirc_wp_1258.dailyrewards.config.ConfigManager;
import io.Sriptirc_wp_1258.dailyrewards.data.PlayerDataManager;
import io.Sriptirc_wp_1258.dailyrewards.data.PlayerDataManager.PlayerRecord;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 在线奖励监听器
 *
 * 核心思路：
 * - 使用 Bukkit 的 Statistic.PLAY_ONE_MINUTE 获取玩家个人游戏时间（单位 tick）
 * - 玩家加入时记录初始值，每 tick 检查一次差值
 * - 当累计差值达到奖励间隔时，发放奖励并更新记录
 *
 * 注意：Statistic.PLAY_ONE_MINUTE 统计的是玩家个人在线时间，不是服务器时间
 */
public class OnlineRewardListener implements Listener {

    private final Dailyrewards plugin;
    private final ConfigManager configManager;
    private final PlayerDataManager dataManager;

    // 玩家加入时的初始游戏时间（tick）
    private final Map<UUID, Long> joinTickMap = new HashMap<>();

    // 该 tick 内已处理过的玩家（避免同一 tick 重复发放）
    private boolean taskRunning = false;

    public OnlineRewardListener(Dailyrewards plugin, ConfigManager configManager, PlayerDataManager dataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.dataManager = dataManager;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!configManager.isOnlineRewardEnabled()) return;

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        // 记录玩家加入时的游戏时间
        long currentTicks = (long) player.getStatistic(Statistic.PLAY_ONE_MINUTE);
        joinTickMap.put(uuid, currentTicks);

        // 确保数据库有该玩家记录
        dataManager.getOrCreateRecord(uuid);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (!configManager.isOnlineRewardEnabled()) return;

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        // 玩家退出时，把本次在线时间写入数据库
        saveCurrentSession(player, uuid);
        joinTickMap.remove(uuid);
    }

    /**
     * 每 tick 检查所有在线玩家的游戏时间
     * 这个方法由主类定时任务调用
     */
    public void tickCheck() {
        if (!configManager.isOnlineRewardEnabled()) return;
        if (taskRunning) return;

        taskRunning = true;
        long intervalTicks = configManager.getOnlineIntervalTicks();

        try {
            for (Player player : Bukkit.getOnlinePlayers()) {
                UUID uuid = player.getUniqueId();
                Long joinTicks = joinTickMap.get(uuid);

                if (joinTicks == null) {
                    // 异常情况，重新记录
                    joinTickMap.put(uuid, (long) player.getStatistic(Statistic.PLAY_ONE_MINUTE));
                    continue;
                }

                long currentTicks = (long) player.getStatistic(Statistic.PLAY_ONE_MINUTE);
                long sessionElapsed = currentTicks - joinTicks;

                // 从数据库读取上次奖励发放时的累计刻数
                PlayerRecord record = dataManager.getOrCreateRecord(uuid);
                long totalTicks = record.getTotalOnlineTicks() + sessionElapsed;
                long lastRewardTicks = record.getLastRewardTicks();

                // 检查是否达到奖励间隔
                if (totalTicks - lastRewardTicks >= intervalTicks) {
                    // 发放奖励
                    long rewardCount = (totalTicks - lastRewardTicks) / intervalTicks;
                    for (long i = 0; i < rewardCount; i++) {
                        giveOnlineReward(player, totalTicks / 20 / 60); // 分钟数
                    }

                    // 更新上次奖励发放刻数
                    long newLastReward = lastRewardTicks + (rewardCount * intervalTicks);
                    dataManager.updateLastRewardTicks(uuid, newLastReward);
                }
            }
        } finally {
            taskRunning = false;
        }
    }

    /**
     * 保存玩家本次在线时长到数据库
     */
    public void saveCurrentSession(Player player, UUID uuid) {
        Long joinTicks = joinTickMap.get(uuid);
        if (joinTicks == null) return;

        long currentTicks = (long) player.getStatistic(Statistic.PLAY_ONE_MINUTE);
        long sessionElapsed = currentTicks - joinTicks;

        if (sessionElapsed > 0) {
            dataManager.addOnlineTicks(uuid, sessionElapsed);
        }
    }

    /**
     * 发放在线奖励
     */
    private void giveOnlineReward(Player player, long totalMinutes) {
        for (ConfigManager.RewardEntry entry : configManager.getOnlineRewards()) {
            String value = entry.getValue()
                .replace("%player%", player.getName())
                .replace("%minutes%", String.valueOf(totalMinutes));

            switch (entry.getType().toLowerCase()) {
                case "command":
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), value);
                    break;
                case "message":
                    player.sendMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', value));
                    break;
                case "item":
                    // 格式: MATERIAL:数量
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

    /**
     * 保存所有在线玩家的数据（插件关闭时调用）
     */
    public void saveAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            saveCurrentSession(player, uuid);
        }
    }
}
