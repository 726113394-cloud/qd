package io.Sriptirc_wp_1258.dailyrewards.data;

import io.Sriptirc_wp_1258.dailyrewards.Dailyrewards;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerDataManager {

    private final Dailyrewards plugin;
    private Connection connection;

    public PlayerDataManager(Dailyrewards plugin) {
        this.plugin = plugin;
        initDatabase();
    }

    private void initDatabase() {
        try {
            File dataFolder = plugin.getDataFolder();
            if (!dataFolder.exists()) dataFolder.mkdirs();

            File dbFile = new File(dataFolder, "playerdata.db");
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());

            // 建表
            try (Statement stmt = connection.createStatement()) {
                stmt.execute(
                    "CREATE TABLE IF NOT EXISTS player_data (" +
                    "  uuid TEXT PRIMARY KEY," +
                    "  last_sign_date TEXT DEFAULT ''," +       // 上次签到日期 (yyyy-MM-dd)
                    "  total_sign_days INTEGER DEFAULT 0," +    // 累计签到次数
                    "  total_online_ticks LONG DEFAULT 0," +    // 累计在线刻数
                    "  last_reward_ticks LONG DEFAULT 0" +      // 上次在线奖励发放时的累计刻数
                    ")"
                );

                // 迁移：旧表可能没有 total_sign_days 列，尝试添加（忽略已存在错误）
                try {
                    stmt.execute("ALTER TABLE player_data ADD COLUMN total_sign_days INTEGER DEFAULT 0");
                } catch (SQLException ignored) {
                    // 列已存在，忽略
                }
            }
        } catch (Exception e) {
            plugin.getLogger().severe("无法初始化 SQLite 数据库: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 获取玩家数据（不存在则创建默认记录）
     */
    public PlayerRecord getOrCreateRecord(UUID uuid) {
        String sql = "SELECT * FROM player_data WHERE uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new PlayerRecord(
                    uuid,
                    rs.getString("last_sign_date"),
                    rs.getInt("total_sign_days"),
                    rs.getLong("total_online_ticks"),
                    rs.getLong("last_reward_ticks")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        // 不存在，创建默认
        PlayerRecord record = new PlayerRecord(uuid, "", 0, 0L, 0L);
        saveRecord(record);
        return record;
    }

    /**
     * 保存玩家数据
     */
    public void saveRecord(PlayerRecord record) {
        String sql = "INSERT OR REPLACE INTO player_data (uuid, last_sign_date, total_sign_days, total_online_ticks, last_reward_ticks) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, record.uuid.toString());
            ps.setString(2, record.lastSignDate);
            ps.setInt(3, record.totalSignDays);
            ps.setLong(4, record.totalOnlineTicks);
            ps.setLong(5, record.lastRewardTicks);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * 更新在线刻数（累加）
     */
    public void addOnlineTicks(UUID uuid, long ticksToAdd) {
        String sql = "UPDATE player_data SET total_online_ticks = total_online_ticks + ? WHERE uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, ticksToAdd);
            ps.setString(2, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * 更新上次奖励发放时的累计刻数
     */
    public void updateLastRewardTicks(UUID uuid, long ticks) {
        String sql = "UPDATE player_data SET last_reward_ticks = ? WHERE uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, ticks);
            ps.setString(2, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * 更新签到日期
     */
    public void updateSignDate(UUID uuid, String date) {
        String sql = "UPDATE player_data SET last_sign_date = ? WHERE uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, date);
            ps.setString(2, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * 累加签到次数
     */
    public void addSignDay(UUID uuid) {
        String sql = "UPDATE player_data SET total_sign_days = total_sign_days + 1 WHERE uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * 查询某天已签到的所有玩家 UUID
     * @param date 日期 yyyy-MM-dd
     * @return UUID 列表
     */
    public List<UUID> getSignedPlayersByDate(String date) {
        List<UUID> list = new ArrayList<>();
        String sql = "SELECT uuid FROM player_data WHERE last_sign_date = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, date);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                try {
                    list.add(UUID.fromString(rs.getString("uuid")));
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * 玩家数据记录
     */
    public static class PlayerRecord {
        private final UUID uuid;
        private String lastSignDate;
        private int totalSignDays;
        private long totalOnlineTicks;
        private long lastRewardTicks;

        public PlayerRecord(UUID uuid, String lastSignDate, int totalSignDays, long totalOnlineTicks, long lastRewardTicks) {
            this.uuid = uuid;
            this.lastSignDate = lastSignDate;
            this.totalSignDays = totalSignDays;
            this.totalOnlineTicks = totalOnlineTicks;
            this.lastRewardTicks = lastRewardTicks;
        }

        public UUID getUuid() { return uuid; }
        public String getLastSignDate() { return lastSignDate; }
        public int getTotalSignDays() { return totalSignDays; }
        public long getTotalOnlineTicks() { return totalOnlineTicks; }
        public long getLastRewardTicks() { return lastRewardTicks; }

        public void setLastSignDate(String lastSignDate) { this.lastSignDate = lastSignDate; }
        public void setTotalSignDays(int totalSignDays) { this.totalSignDays = totalSignDays; }
        public void setTotalOnlineTicks(long totalOnlineTicks) { this.totalOnlineTicks = totalOnlineTicks; }
        public void setLastRewardTicks(long lastRewardTicks) { this.lastRewardTicks = lastRewardTicks; }
    }
}
