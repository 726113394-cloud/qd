package io.Sriptirc_wp_1258.dailyrewards.config;

import io.Sriptirc_wp_1258.dailyrewards.Dailyrewards;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.*;

public class ConfigManager {

    private final Dailyrewards plugin;
    private FileConfiguration config;

    // 签到奖励
    private List<RewardEntry> signRewards;
    private List<String> signMessage;
    private List<String> alreadySignedMessage;

    // 在线奖励
    private boolean onlineRewardEnabled;
    private int onlineIntervalMinutes;
    private List<RewardEntry> onlineRewards;

    // 里程碑奖励（累计签到天数 -> 奖励列表）
    private Map<Integer, List<RewardEntry>> milestoneRewards;

    public ConfigManager(Dailyrewards plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();

        // 读取签到奖励
        signRewards = loadRewards(config, "sign-rewards");
        signMessage = config.getStringList("sign-message");
        alreadySignedMessage = config.getStringList("already-signed-message");

        // 读取在线奖励
        onlineRewardEnabled = config.getBoolean("online-reward.enabled", true);
        onlineIntervalMinutes = config.getInt("online-reward.interval-minutes", 10);
        onlineRewards = loadRewards(config, "online-reward.rewards");

        // 读取里程碑奖励
        milestoneRewards = new LinkedHashMap<>();
        ConfigurationSection ms = config.getConfigurationSection("milestone-rewards");
        if (ms != null) {
            for (String key : ms.getKeys(false)) {
                try {
                    int day = Integer.parseInt(key);
                    List<RewardEntry> rewards = loadRewards(config, "milestone-rewards." + key + ".rewards");
                    if (!rewards.isEmpty()) {
                        milestoneRewards.put(day, rewards);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }

    private List<RewardEntry> loadRewards(FileConfiguration config, String path) {
        List<RewardEntry> list = new ArrayList<>();
        List<?> rawList = config.getList(path);
        if (rawList == null) return list;

        for (Object obj : rawList) {
            if (obj instanceof java.util.Map) {
                @SuppressWarnings("unchecked")
                java.util.Map<String, Object> map = (java.util.Map<String, Object>) obj;
                String type = (String) map.get("type");
                String value = (String) map.get("value");
                if (type != null && value != null) {
                    list.add(new RewardEntry(type, value));
                }
            }
        }
        return list;
    }

    // ---- Getters ----

    public List<RewardEntry> getSignRewards() {
        return signRewards;
    }

    public List<String> getSignMessage() {
        return signMessage;
    }

    public List<String> getAlreadySignedMessage() {
        return alreadySignedMessage;
    }

    public boolean isOnlineRewardEnabled() {
        return onlineRewardEnabled;
    }

    public int getOnlineIntervalMinutes() {
        return onlineIntervalMinutes;
    }

    public List<RewardEntry> getOnlineRewards() {
        return onlineRewards;
    }

    /**
     * 获取里程碑奖励配置
     */
    public Map<Integer, List<RewardEntry>> getMilestoneRewards() {
        return milestoneRewards;
    }

    /**
     * 检查某累计签到天数是否有里程碑奖励
     */
    public boolean hasMilestone(int totalDays) {
        return milestoneRewards.containsKey(totalDays);
    }

    /**
     * 获取某累计签到天数的里程碑奖励
     */
    public List<RewardEntry> getMilestoneReward(int totalDays) {
        return milestoneRewards.getOrDefault(totalDays, Collections.emptyList());
    }

    /**
     * 获取在线奖励间隔对应的游戏刻数（20 ticks = 1秒）
     */
    public long getOnlineIntervalTicks() {
        return onlineIntervalMinutes * 60L * 20L;
    }

    /**
     * 奖励条目
     */
    public static class RewardEntry {
        private final String type;   // command / item / message
        private final String value;

        public RewardEntry(String type, String value) {
            this.type = type;
            this.value = value;
        }

        public String getType() {
            return type;
        }

        public String getValue() {
            return value;
        }
    }
}
