# DailyRewards — 签到 & 在线奖励插件

一个轻量的 Bukkit/Spigot/Paper 插件，支持每日签到、累计签到里程碑奖励和按玩家个人游戏时间发放在线奖励。

## 功能

- **每日签到** — 玩家每天可用 `/qd` 签到一次，0 点重置
- **里程碑奖励** — 累计签到达到指定天数（如 20 天、50 天）时额外发放奖励
- **在线奖励** — 按玩家**个人游戏时间**（非服务器运行时间）每 N 分钟发放一次奖励
- **签到查询** — 使用 `/qd list` 查看某天已签到的玩家列表
- **全自定义** — 签到奖励、里程碑奖励、在线奖励、消息文本全部可在 config.yml 中配置
- **数据持久化** — 使用 SQLite 存储，重启不丢数据

## 指令

| 指令 | 别名 | 说明 |
|------|------|------|
| `/qd` | `/sign`, `/qiandao` | 每日签到 |
| `/qd list [年 月 日]` | — | 查看某天已签到的玩家列表，不填日期默认今天 |

示例：
- `/qd` — 签到
- `/qd list` — 查看今天谁签到了
- `/qd list 2025 01 15` — 查看 2025 年 1 月 15 日谁签到了

## 权限

无特殊权限节点，所有玩家均可使用 `/qd`。

## 配置

见 `config.yml`，支持三种奖励类型：

- `command` — 执行控制台指令（可用 `%player%` 占位符）
- `item` — 给予物品（格式：`MATERIAL:数量`）
- `message` — 发送消息给玩家（支持 `&` 颜色代码）

### 占位符

| 占位符 | 适用场景 | 说明 |
|--------|----------|------|
| `%player%` | 签到 / 里程碑 / 在线奖励 | 玩家名 |
| `%days%` | 里程碑奖励 | 累计签到天数 |
| `%minutes%` | 在线奖励 | 当前累计在线分钟数 |

### 里程碑配置示例

```yaml
milestone-rewards:
  20:
    rewards:
      - type: command
        value: "eco give %player% 1000"
      - type: message
        value: "&e✦ 累计签到 20 天！获得 1000 金币额外奖励！"
  50:
    rewards:
      - type: command
        value: "give %player% netherite_ingot 1"
```

## 数据

玩家数据存储在 `plugins/DailyRewards/playerdata.db`（SQLite）。
