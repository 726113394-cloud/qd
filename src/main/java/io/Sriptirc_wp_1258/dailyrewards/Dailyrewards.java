package io.Sriptirc_wp_1258.dailyrewards;

import io.Sriptirc_wp_1258.dailyrewards.command.QdCommand;
import io.Sriptirc_wp_1258.dailyrewards.config.ConfigManager;
import io.Sriptirc_wp_1258.dailyrewards.data.PlayerDataManager;
import io.Sriptirc_wp_1258.dailyrewards.listener.OnlineRewardListener;
import org.bukkit.plugin.java.JavaPlugin;

public final class Dailyrewards extends JavaPlugin {

    private ConfigManager configManager;
    private PlayerDataManager dataManager;
    private OnlineRewardListener onlineRewardListener;

    @Override
    public void onEnable() {
        // 初始化配置
        this.configManager = new ConfigManager(this);

        // 初始化数据库
        this.dataManager = new PlayerDataManager(this);

        // 初始化在线奖励监听器
        this.onlineRewardListener = new OnlineRewardListener(this, configManager, dataManager);
        getServer().getPluginManager().registerEvents(onlineRewardListener, this);

        // 注册指令
        QdCommand qdCommand = new QdCommand(this, configManager, dataManager);
        getCommand("qd").setExecutor(qdCommand);

        // 启动在线奖励定时任务（每 20 tick = 1 秒检查一次）
        // 使用玩家 Statistic.PLAY_ONE_MINUTE 统计个人游戏时间
        getServer().getScheduler().runTaskTimer(this, () -> {
            onlineRewardListener.tickCheck();
        }, 20L, 20L);

        getLogger().info("DailyRewards 已启用！");
    }

    @Override
    public void onDisable() {
        // 保存所有在线玩家的数据
        if (onlineRewardListener != null) {
            onlineRewardListener.saveAll();
        }

        // 关闭数据库连接
        if (dataManager != null) {
            dataManager.close();
        }

        getLogger().info("DailyRewards 已禁用！");
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PlayerDataManager getDataManager() {
        return dataManager;
    }
}
