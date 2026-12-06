# SBedwarsAddon

Addon for ScreamingBedwars - Visit mc.mcyyt.cn for more info

作者:**NanChi765**
版本:**1.0**
服务端核心:**ScreamingBedwars 0.2.42.x**(Bukkit 系,1.8 ~ 1.16+)
编译目标:**Java 8**

本插件是 [BedwarsScoreBoardAddon](https://github.com/LinMoyuu/BedwarsScoreBoardAddon) 的 ScreamingBedwars 适配版:
配置文件(`locale/zh_CN/config.yml`、`locale/zh_CN/language.yml`)与原插件**完全一致**(SHA256 相同),
所有功能(计分板、生命加成、商店、凋零弓、死亡模式、资源升级、全息、称号、连杀……)全部保留。

## 构建

```bash
./gradlew build          # 需要联网下载 Gradle 发行包与依赖
# 或者,依赖已放在 lib/ 时,离线构建:
gradle build --offline
```

产物:`build/libs/SBedwarsAddon-1.0.jar`

所有编译依赖都放在 `lib/` 下,方便离线构建:

| 文件 | 用途 |
| --- | --- |
| `BedWars-API-0.2.42.2.jar` | ScreamingBedwars API(compileOnly) |
| `spigot-api-1.12.2.jar` | Bukkit API(compileOnly) |
| `ProtocolLib-5.3.0.jar` | 数据包 API(compileOnly) |
| `PlaceholderAPI-2.11.6.jar` | 可选软依赖(compileOnly) |
| `worldedit-bukkit-6.1.9.jar` | 竞技场编辑界面的选区(compileOnly) |
| `SBedwarsXP-1.0.jar` | 经验模式联动(compileOnly,可选软依赖) |
| `lombok-1.18.38.jar` | 注解处理器 |

升级 ScreamingBedwars 时只需替换 `lib/BedWars-API-<版本>.jar` 并同步 `build.gradle` 里的文件名即可。

## 安装

1. 服务端安装 **ScreamingBedwars**(插件名 `BedWars`)、**ProtocolLib**;可选 PlaceholderAPI。
2. 把 `SBedwarsAddon-1.0.jar` 丢进 `plugins/`。
3. 启动服务器,插件会生成 `plugins/SBedwarsAddon/locale/zh_CN/config.yml` 与 `language.yml`。
4. 指令:`/bwsba`(别名 `/bedwarsscoreboardaddon`)、`/shout`、`/rejoin`。

## 实现方式

原插件与 BedwarsRel 的耦合非常深(79 个类、约 1.2 万行)。为了做到"配置一模一样、功能完全一样",
本项目没有重写业务逻辑,而是在 `io.github.bedwarsrel` 包里实现了一套 **BedwarsRel API 兼容层**,
把原插件调用的 BedwarsRel 接口转发到 ScreamingBedwars API:

* `io.github.bedwarsrel.BedwarsRel` / `game.Game` / `game.Team` / `game.GameManager` /
  `game.Region` / `game.ResourceSpawner` / `game.GameCycle` / `game.GameLobbyCountdown` /
  `game.TeamColor` / `game.PlayerSettings` / `utils.SoundMachine`
* `io.github.bedwarsrel.events.*`(12 个事件类)

再由 `cn.mcyyt.sbedwarsaddon.bridge.BedwarsBridge` 监听 ScreamingBedwars 的原生事件
(`BedwarsGameStartEvent`、`BedwarsGameStartedEvent`、`BedwarsPlayerKilledEvent`、
`BedwarsTargetBlockDestroyedEvent`、`BedwarsResourceSpawnEvent`、`BedwarsOpenShopEvent` …),
翻译成原插件认识的事件并**回传取消状态**,因此原插件的所有监听器无需改动即可工作。

关键语义对齐:

* 游戏剩余时间:兼容层的 `Game#getTimeLeft()` 以 `gameTime - countdown` 计算,
  原插件的倒计时任务每 tick 递减并据此驱动资源升级、生命加成、凋零弓、死亡模式等时间点。
* 破坏床:`Game#destroyTargetBlock(Team, boolean)` 先把床方块置空,再反射调用
  ScreamingBedwars 内部 `bedDestroyed(...)`,保证床状态、计分板与提示消息同步。
* 全息:重写为真实的 Bukkit ArmorStand(不再使用 NMS 包),Actionbar/Title 改用 ProtocolLib 与 Bukkit API。

## 与原版的差异

* 依赖声明:`BedwarsRel` → `BedWars`(ScreamingBedwars),`softdepend` 保留 PlaceholderAPI,
  移除了 CrackShot(原版仅在存在时启用对应功能);**BedwarsXP 联动已保留并移植为 SBedwarsXP**,
  仅在服务端装了 SBedwarsXP 时自动启用。
* 竞技场编辑界面(原名 `/bw addgame` 后弹出的 GUI)改为跟随 ScreamingBedwars 的
  `/bw add <地图>` 指令触发;界面内的操作转发到 `/bw setlobby|setregion|save|start|stop|addteam|
  removeteam|setbed|setspawn|setspawner`。
* 命令别名 `bwsba` 保留,`language.yml` 中的 `/bwsba` 文案原样保留。

## 目录结构

```
src/main/java/cn/mcyyt/sbedwarsaddon/   原插件业务代码(仅改包名与少量平台适配)
src/main/java/io/github/bedwarsrel/     BedwarsRel API 兼容层
src/main/resources/locale/zh_CN/        与原版逐字节一致的 config.yml / language.yml
```

## 近期改动

* **计分板占位符扩展**(utils/ScoreboardExtras):支持 %servertime_格式%(如
  `%servertime_yyyy-MM-dd HH:mm%`)、%bedwars_current_game%、
  %bedwars_current_game_players%、%bedwars_current_game_maxplayers%,
  以及 {status}(倒计时/状态)与 {plan}(当前计划描述),大厅板与游戏板都生效。
  另修正 {deaths} 占位符在游戏板中不生效的问题。
* **独立短指令 /bwsba**:不再需要输入 /sbedwarsaddon:bwsba;别名 sba、sbwaddon。
  edwarsscoreboardaddon 指令继续保留。
* **商店 NPC 联动**:若装了 SBedwarsShop,右键本插件的装饰商店 NPC 会打开 SBedwarsShop 的界面
  (反射调用 ShopAPI.open),没装则退回 ScreamingBedwars 默认商店;shop.enabled_addonopen
  这个配置项终于真正生效。
* **床状态修正**:Team#isDead 改为按"床是否还存在"判断,计分板不会再出现"床还在却显示 ✘"。
* **队伍颜色**:按 BedwarsRel 原版重新映射(红=§c、蓝=§1、淡蓝=§9、青=§b、粉=§d、品红=§5 等)。
* **启动兜底**:每 2 秒巡检 RUNNING 状态的游戏,若计分板/时间轴没启动会自动补启动
  (解决"管理员用道具强开游戏后计分板还停在大厅"的问题)。

## 第 9 轮反馈(2026-11-27)

### 计分板 `{plan}` 段
`{plan}` 现在展开成三行（参考 SBWAddon 的排版）：

```
&f事件倒计时： §e4分58秒
&f ∟ 血量上限提升 I

```

- 事件名取 `planinfo.<N>.name`（没写时回退 `plans.plan_1`）
- 没有激活事件时整段自动跳过（不占行）
- 队伍行格式：`&r{color}&l{team} {bed_status} &7(&f{players}&7){you}`，`you` 默认 ` &7&l(你)`
- 床状态：`bed_alive: "&a✓"`、`bed_destroyed: "&c✗"`
## 第 10 轮更新(计分板格式)

- 新增 `scoreboard.plan_format.time` / `scoreboard.plan_format.name`：事件倒计时两行的模板，可用 `{next_event_time}` 与 `{next_event}`（例：`"&f事件倒计时： &e{next_event_time}"`、`"&c&l∟ {next_event}"`）。
- 新增 `scoreboard.team_lines.<队伍名>`：单独覆盖某支队伍的整行显示（不写就统一用 `team_status_format`）。
- 等待板的倒计时：人数不够时显示 `lobby_scoreboard.state.waiting`（可用 `{needplayers}` / `{needteams}`），人满后的倒计时改成 `mm:ss` 补零格式（`00:05`）。
## 第 11 轮更新

- 计分板事件行改成可配置: `scoreboard.plan_format.time` / `scoreboard.plan_format.name`(默认 `&f事件倒计时： &c&l{next_event_time}` 与 `&f∟ {next_event}`), 事件名颜色来自 planinfo 的 `name`(所以两个事件可以一个绿一个红)。
- `scoreboard.team_lines.<队名>` 可以单独覆盖某一队的整行模板, 不写就走 `team_status_format`.
- 等待大厅: 人数不够时显示 `lobby_scoreboard.state.waiting`(支持 `{needplayers}`/`{needteams}`), 人满后才显示倒计时, 倒计时补齐成 `00:05` 的格式.
- 掉虚空直接判死(不再一刀一刀扣血).
- 修复绝杀模式由插件拆床时 `BedwarsTargetBlockDestroyedEvent` 因 player 为 null 抛 NPE 的问题.