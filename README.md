# 主权覆写 (Sovereign Override)

> **Minecraft 1.20.1（Fabric & Forge 双端）数字神明级反恐怖模组。**  
> 专为卡关恐怖整合包或被流氓恐怖 Mod 气破防后“绝境反杀、降维虐怪”打造——既不靠开创造毁档，也不搞廉价霓虹光污染，融合**子弹时间 3D 空间全息骇入**、**斯安威斯坦高速近战处决**、**智能绕障分束天基武器（天道的怒火）**、**跳脸/死亡界面斜切碎屏**、**实时程序化科幻音效 + 自放战歌**与**五层极致反反制内核**。

[![License](https://img.shields.io/badge/协议-Apache_2.0-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green.svg)]()
[![Loaders](https://img.shields.io/badge/加载器-Fabric%20%7C%20Forge-orange.svg)]()

---

## 核心特色

### 一、零 2D 杂乱窗口：子弹时间 · 空间全息骇入
- 按住 **`左 Alt`** 瞬间使周边敌怪与投射物进入 **`0.05x` 选择性子弹时间**（联机安全，绝不卡队友客户端）。
- **准星瞄准任意实体**（64 格磁吸锁敌）：世界 3D 坐标实时引线弹出曜石黑全息属性卡（来源 Mod、血量、无敌状态），**滚轮切换协议、左键最多排队 4 段连招**（`底层剥权` → `AI定身/恐惧逃窜/挑拨互殴` → `引力碾压` → `天基光矛` / `天道的怒火` / `贴脸处决`），右键撤回，**松开 `左 Alt` 依次引爆连招**！
- **准星瞄准天空/空地**：一键切换 **现实重构波清雾**、**相位穿墙（直穿岩壁/后室/高楼）**、**斯安威斯坦战斗子弹时间（0.2x）**、**伪装零惯性浮空**、**现实快照回滚** 与 **顺网线溯源天基反杀**。

### 二、斯安威斯坦高速近战处决 & 双轨绝境击碎死亡
- **双轨触发节奏**：平时正常玩恐怖生存，后台仅静默防御崩端/假封禁；随时按 **`R`** 主动降临，或在吃到**致死伤害**（以及 *Zombie Invade 100 Days* 中被 **Hardcore Revival** 打进倒地濒死态）时，时间自动骤停 3 秒并弹出提示——按下 **`R`** 直接**击碎死亡界面、震飞周围怪、满血爆种降临**！
- **左键 3 段矢量光弧连斩**：带微顿帧（Hitstop）、前方尸潮横扫与**撞墙碎石震荡额外伤害**（不毁家，不影响平时正常挖方块）。
- **`X` 瞬闪背刺**：瞄准 32 格内目标瞬闪至其背后并自动锁定后颈；否则朝前方 14 格瞬移并留下一串几何相位环。
- **`C` 代码弹反 / 贴脸处决**：瞄准 24 格内目标瞬闪贴脸、微拉镜头 + 重顿帧，收缩猩红白金八面体线框笼并解体成上升像素碎片 + 硬摘除与反复活封印；空地释放金属鸣响**代码弹反冲击波**（反弹投射物 + 震飞破无敌）。

### 三、聪明的天基武器（天基光矛 & 天道的怒火）
- **智能 3D 绕障折线**：以肉眼清晰可追的极爽速度（约 28–31 格/秒）俯冲，自动绕开屋顶、矿道、后室拐角与失落城市摩天楼，每次折转点留下一道发光旋转折射环。
- **终点多束分击**：抵达目标空域绽放旋转棱镜光环 0.25 秒，自动分裂为 **3–12 道手术刀光矛**齐射周边所有威胁。
- **天道的怒火（条件破障）**：一旦目标躲进完全封闭死角（或玩家主动授权 `天道的怒火`），光束转入炽烈红金，以清晰可感的推进速度轰出几何断面精准清障 + 超大范围神罚，**默认保护箱子等容器方块**，并自动记入**现实快照**支持一键时光倒流复原！

### 四、五层极致反反制防御（每次拦截都是爽点）
- **Layer 0 · 内核护盾**：拦截外部元恐怖 Mod 恶意调用 `Minecraft.stop()`、`delayCrash()`、`MinecraftServer.halt()` 或篡改游戏窗口标题，同时 100% 放行正常退出游戏。
- **Layer 1 · 伪装神权态**：`player.isCreative()` 保持 `false` 骗过防创造检测；最高优先级 Mixin 拦截 `hurt`、`setHealth(0)`、直写 `SynchedEntityData` 血量、`die`、`kill`、`remove`、清背包、强切生存与单机假封禁 `disconnect`，经 Java 17 `StackWalker` 溯源并化作右上角极简中文拦截通知与充能。
- **Layer 2 · 概念级硬抹除与隔离**：绕过子类重写 `hurt`/`setHealth`/`remove`/`discard`/`onRemovedFromWorld`，从 `ServerLevel.tickNonPassenger` 劫持 AI，从底层存储硬摘除实体，并在 `ServerLevel.addFreshEntity` 建立反复活封印。
- **Layer 3 · 感官与音频夺权**：降临自动静音恐怖 Mod 尖叫、驱散黑雾与恐怖原生 `PostChain` 着色器（绝不碰 Iris/Oculus 光影）、软清理 `EnhancedVisuals` 血屏、拦截敌对强扭视角（且不误伤 `BetterThirdPerson`）并将全屏跳脸贴图斜切粉碎。
- **内置 12 套实时程序化科幻音效 + 自放战歌**：零额外音频包依赖；将 `.ogg` 燃曲放入 `config/sovereign_override/bgm/`，降临瞬间自动开播！

---

## 默认按键一览

| 按键 | 功能 |
| :--- | :--- |
| **`R`** | 降临协议开关 / **绝境 3 秒内击碎死亡界面** |
| **按住 `左 Alt`** | **子弹时间 · 空间全息骇入**（`滚轮`选协议 · `左键`排队/执行 · `右键`撤回 · `松开`引爆） |
| **`左键`（降临态）** | 3 段矢量光弧连斩（不抢正常挖方块操作） |
| **`X`** | 瞬闪背刺 / 14 格相位冲刺 |
| **`C`** | 贴脸处决（瞄准目标）/ 代码弹反冲击波（空地） |
| **`G`** / **`V`** | 快捷底层剥权 / 快捷概念抹除 |

## 常用指令（`/sovereign ...`）

- `/sovereign ascend` — 开启 / 关闭降临协议
- `/sovereign dummy` — 召唤内置**恶霸恐怖测试靶怪**（模拟免疫 `/kill` 与伤害、直写 `setHealth(0)`、强切生存、清背包、假封禁踢出与死后克隆复活）
- `/sovereign orbital [wrath]` — 对准星目标发射智能绕障天基光矛（加 `wrath` 强制触发「天道的怒火」）
- `/sovereign execute` / `/sovereign strip` / `/sovereign strike` / `/sovereign purge [封印秒数]`
- `/sovereign hijack <freeze|flee|infight|suspend|release>` — AI 支配（定身 / 恐惧逃窜 / 互殴 / 悬空 / 释放）
- `/sovereign rollback` — 现实快照回滚，一键复原地形
- `/sovereign quarantine <list|unseal <物种>|clear>` — 查看、按物种精准解封或清空概念封印列表
- `/sovereign theme <cyan|gold|blackwall>` — 实时切换主题色（星穹青 / 神权流金 / 黑墙猩红）
- `/sovereign testshatter` — 预览跳脸斜切碎屏演出
- `/sovereign status` / `/sovereign reload` — 查看运行状态或热重载配置

## 配置文件（`config/sovereign_override/`）

- **`server_policy.json`**：服务端玩家白名单、OP 权限要求、分功能开关白名单、容器防误炸开关、默认封印时长、敌对/友好 Mod 命名空间表。
- **`client_theme.json`**：主题配色预设、恐怖尖叫静音开关、自定义战歌开关、遥测通知开关。
- **`bgm/`**：丢入任意 `.ogg`（Vorbis）音乐文件，开启降临模式时自动循环播放！

## 首批专项适配整合包（MC 1.20.1）

| 整合包 | 加载器 | 专项适配亮点 |
| :--- | :--- | :--- |
| **Backrooms: Found Footage** | Fabric 1.20.1 | 原生识别 `spb-revamped`（SkinWalker/Smiler/Walker）与 `horrormessages`，Veil 与 `RenderScale` 零 FBO 冲突兼容，`EnhancedVisuals` 血屏清理，不误伤 `BetterThirdPerson` |
| **Cave Horror Project 1** | Forge 1.20.1 | 专破 Cave Dweller / ArPhEx / 哭泣天使无敌与锁视角，兼容 Embeddium + Oculus 光影与 EntityCulling，洞穴矿道智能绕障天基打击 |
| **Zombie Invade 100 Days** | Forge 1.20.1 | 绝境夺权直接从 **Hardcore Revival** 倒地态强行拉起翻盘，清理 `EnhancedVisuals` 糊屏血污，失落城市摩天楼智能绕障多束清扫尸潮 |

## 源码构建

需要 **JDK 17**（编译目标）与 **JDK 21**（NeoFormRuntime 工具链）：

```bash
./gradlew build
```

构建产物位于：
- `fabric/build/libs/sovereign_override-fabric-1.20.1-1.0.0.jar`
- `forge/build/libs/sovereign_override-forge-1.20.1-1.0.0.jar`

## 开源协议

本项目基于 [Apache License 2.0](LICENSE) 协议开源。
