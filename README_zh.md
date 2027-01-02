# Carpet Dan Addition

一个面向 Minecraft 26.3 的 Carpet 拓展。所有规则都在 `dan` 分类下。

[English](README.md) | 简体中文

## 依赖

- Minecraft 26.3（`>=26.3 <26.4`）
- Fabric Loader 0.20.1 或更新（以 0.20.1 构建，最低声明 `>=0.20.1`）
- Fabric Carpet 26.3（`>=26.3 <26.4`，以 v26.3 构建）
- Java 25

规则在服务端生效，用 `/carpet` 控制。完整的轻松放置扩展需要双端安装，客户端还需 Litematica。

## 文档

完整的规则列表、元数据、限制与示例见 [Wiki](wiki/Rules_zh.md)。

| 规则 | 作用 |
| --- | --- |
| [optimizedOutOfBoundsBlockRaycast](wiki/Rules_zh.md#optimizedoutofboundsblockraycast) | 建筑高度外方块射线优化，跳过高度外的空格，保留完整的实体检测。 |
| [TNTchunkloading](wiki/Rules_zh.md#tntchunkloading) | 按水平合速度让高速移动的点燃 TNT 保持区块加载。 |
| [fishingTreasureNoOpenWater](wiki/Rules_zh.md#fishingtreasurenoopenwater) | 放宽钓鱼宝藏的开放水域条件，或让钓鱼只出宝藏。 |
| [hoebedrockbreaking](wiki/Rules_zh.md#hoebedrockbreaking) | 允许用锄头破坏基岩，并按原版工具规则消耗耐久、无掉落。 |
| [hoeObsidianToBedrock](wiki/Rules_zh.md#hoeobsidiantobedrock) | 用锄头右键普通黑曜石，将其原地转化为基岩。 |
| [crispydeepslate](wiki/Rules_zh.md#crispydeepslate) | 让深板岩按石头速度挖掘，不影响深板岩矿石。 |
| [TNTdrag](wiki/Rules_zh.md#tntdrag) | 选择点燃 TNT 使用的空气阻尼字面量。 |
| [mergeTNTdebug](wiki/Rules_zh.md#mergetntdebug) | 增加 `/mergeTNT`，生成指定爆炸次数的 TNT。 |
| [summoncount](wiki/Rules_zh.md#summoncount) | 给原版 `/summon` 增加可选的 `<count>`。 |
| [botnoclip](wiki/Rules_zh.md#botnoclip) | 取消玩家与假人之间双向的推挤。 |
| [botToolSwap](wiki/Rules_zh.md#bottoolswap) | 假人拾取工具时自动换手，并在工具快坏前替换。 |
| [botmemo](wiki/Rules_zh.md#botmemo) | 增加 `/botmemo`，按世界保存、覆盖、恢复和删除假人记录。 |
| [botSign](wiki/Rules_zh.md#botsign) | 红石通电时用告示牌召唤假人或恢复备忘，断电时踢出该牌召唤的假人。 |
| [botChineseName](wiki/Rules_zh.md#botchinesename) | 允许创建假人时使用带引号的 Unicode 名称，同时不阻断已有假人的管理。 |
| [deathchest](wiki/Rules_zh.md#deathchest) | 死亡后在死亡点用箱子存放物品，失败时使用安全掉落回退。 |
| [leashableVillagers](wiki/Rules_zh.md#leashablevillagers) | 村民和流浪商人可以被拴绳拴住并拉动。 |
| [villagerneverstoptrading](wiki/Rules_zh.md#villagerneverstoptrading) | 冻结交易已用次数与需求，让报价不会耗尽锁定。 |
| [noBatSpawning](wiki/Rules_zh.md#nobatspawning) | 禁止 `AMBIENT` 类别的自然生成，包括蝙蝠，且不改刷怪率。 |
| [noAquaticSpawning](wiki/Rules_zh.md#noaquaticspawning) | 禁止四个水生类别的自然生成，且不改刷怪率。 |
| [easyMaxLevelBeacon](wiki/Rules_zh.md#easymaxlevelbeacon) | 信标正下方有一块底座方块即可按 4 级底座计算。 |
| [beaconEffectDuration](wiki/Rules_zh.md#beaconeffectduration) | 按秒设置信标每次施加主、副效果的持续时间。 |
| [fancyFakePlayerName](wiki/Rules_zh.md#fancyfakeplayername) | 给假人名字加队伍后缀，并显示彩色队伍前缀。 |
| [usefulgoldencarrot](wiki/Rules_zh.md#usefulgoldencarrot) | 满饱食度也能吃金胡萝卜并获得金苹果效果，还可治疗僵尸村民。 |
| [enhancedWorldEater](wiki/Rules_zh.md#enhancedworldeater) | 对 TNT 爆炸降低选定高抗性方块的爆炸抗性。 |
| [leashbreakLength](wiki/Rules_zh.md#leashbreaklength) | 设置拴绳断裂距离；`12` 透传实体的原始距离，`0` 只免除距离断裂。 |
| [legacyStackableShulkerBoxes](wiki/Rules_zh.md#legacystackableshulkerboxes) | 仅允许地上的空潜影盒合并。背包中整组移动或交换，漏斗整组吸入掉落物，逐个分格输送。 |
| [enhancedStonecutter](wiki/Rules_zh.md#enhancedstonecutter) | 涂蜡铜制品切换氧化阶段，原木、木头、菌柄、菌核和竹块可去皮或还原。 |
| [optimizedSpawning](wiki/Rules_zh.md#optimizedspawning) | 本刻某类生物达到当前维度上限后，跳过该类后续区块的自然生成尝试。 |
| [easyPlaceNoBlockUpdate](wiki/Rules_zh.md#easyplacenoblockupdate) | simple 抑制邻居和形状更新，true 还抑制放置回调、计划刻和方块事件。仅对有协议标记的放置生效。 |
| [easyPlaceNoBlockUpdateCondition](wiki/Rules_zh.md#easyplacenoblockupdatecondition) | always 始终，sneaking 仅潜行，standing 仅非潜行。需启用 easyPlaceNoBlockUpdate。 |
| [betterEasyPlaceProtocol](wiki/Rules_zh.md#bettereasyplaceprotocol) | 扩展投影轻松放置的状态编码，支持铁轨、活塞、漏斗等。建议客户端和服务端同时安装。 |
| [enchantedEnchantment](wiki/Rules_zh.md#enchantedenchantment) | 三种伤害附魔可共存，四种保护附魔可共存，弓可兼有无限与经验修补，铁砧允许花费 40 级及以上。 |
| [leashableFirework](wiki/Rules_zh.md#leashablefirework) | 滑翔中使用烟花火箭时不断开拴绳；正常超距等断裂仍会生效。 |
| [portalSpawningNoPlayerCheck](wiki/Rules_zh.md#portalspawningnoplayercheck) | 移除传送门生成附近玩家的检查，保留原版随机刻和区块加载要求。 |
| [mergePearl](wiki/Rules_zh.md#mergepearl) | 在位置、运动及碰撞状态一致的珍珠中，按速度阈值合并末影珍珠。 |
| [OldXpFarm](wiki/Rules_zh.md#oldxpfarm) | 恢复旧版愤怒僵尸猪人的经验行为，取消僵尸系随机首领加成，新生成的僵尸猪人默认持金剑，不再自带金长矛。 |
| [carefulBreak](wiki/Rules_zh.md#carefulbreak) | 潜行挖掘时，掉落物直接进入背包，装不下的部分掉在原处。 |
| [commandCameraMode](wiki/Rules_zh.md#commandcameramode) | 用 `/cam` 切换旁观相机，退出时回到原位并恢复游戏模式。 |
| [commandStats](wiki/Rules_zh.md#commandstats) | 通过 `/stats` 显示实时个人综合榜和挖掘、放置、生物击杀排行，支持命名和轮播。 |

## 许可

MIT，以下部分除外。

本版的 `optimizedSpawning`、`easyPlaceNoBlockUpdate`、`easyPlaceNoBlockUpdateCondition` 和 `betterEasyPlaceProtocol` 移植自 [Carpet IGNY Addition](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee658ac6c0e97bcfaead4f4484e0b174454c0)。轻松放置适配代码（`igny` 和 `mixin.igny`）保留 LGPL-3.0 许可，许可全文见 JAR 内 `META-INF/licenses/carpet-igny-addition/`。

部分规则移植自 [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition)（上游 LGPL-3.0）：`easyMaxLevelBeacon`、`fancyFakePlayerName` 以及已移除的 `enhancedWorldEater` 思路。上述 AMS 规则为面向 26.3 的新实现；每条规则的小节内会注明来源。
