# 规则

[English](Rules.md) | 简体中文

所有规则都属于 `dan` 分类，用 `/carpet <规则> <值>` 修改。`/carpet list dan` 可以列出该分类。除非某条规则单独说明，修改立即生效。

## TNTchunkloading

已点燃的 TNT 水平速度超过阈值时，每 tick 会给它所在区块加一张 80 gt 的加载票。加载票的 flags 与末影珍珠票相同，覆盖半径 2 个区块。设为 `false` 关闭；任意非负数字都可以用，列出的可选值只用于 Tab 补全。

- Type: `String`
- Default: `false`
- Options: `false`，或任意非负数字（建议值 `0`、`0.5`、`1.0`、`2.0`）
- Categories: `dan`

```text
/carpet TNTchunkloading 0.5
```

## fishingTreasureNoOpenWater

`false` 保持原版：钓宝藏需要开放水域。`true` 忽略开放水域限制，浮标落在哪里都可能出宝藏，宝藏概率仍然是原版的 5% 权重。`imba` 只使用宝藏战利品表，不出鱼也不出垃圾。

- Type: `String`
- Default: `false`
- Options: `false`、`true`、`imba`
- Categories: `dan`

```text
/carpet fishingTreasureNoOpenWater true
```

## hoebedrockbreaking

用锄头可以破坏基岩。不掉落物品，精准采集也不掉；每块消耗 1 点耐久，受耐久附魔影响。挖掘时间与镐子挖石头一致：使用锄头的材质速度、效率、急迫和方块破坏速度属性，对石头硬度 1.5 和正确工具除数计算。钻石锄带效率 V 和急迫 II 时，每 tick 可以挖掉一块。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## crispydeepslate

把 `minecraft:deepslate` 方块的硬度按 1.5 计算，而不是 3.0。深板岩矿石保留自己的硬度，方块掉落物不变。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## TNTdrag

控制 `PrimedTnt.tick()` 每 tick 应用的空气阻尼系数。`float` 保留 26.2+ 原版行为，系数是单精度 `0.98F` 再扩宽成 double；`doublefloat` 使用双精度字面量 `0.98D`，与 26.2 及更早版本一致。

- Type: `String`
- Default: `float`
- Options: `float`、`doublefloat`
- Categories: `dan`

## mergeTNTdebug

开启 `/mergeTNT <pos> [n] [m]`。生成一枚携带 `n` 个 TNT 当量的点燃 TNT，在自身位置爆炸 `n` 次；多出来的每一次都是独立的 4.0F 爆炸，与 Carpet `mergeTNT` 的重复方式一致。它不读也不写 `mergeTNT`、`mergeTNTPro`、`mergeTNTMax` 的计数，所以这些规则开着、关着或没装都能用。

`pos` 使用原版坐标写法：绝对坐标（`0 70 0`）、相对坐标（`~ ~1 ~`）或局部坐标（`^ ^ ^`），带原版 Tab 补全。`n` 默认 1，不设上限。`m` 是引信 tick 数，默认 80。生成的 TNT 初始速度为 0，会在指定坐标停留到重力生效。当量只存在内存里；如果这枚 TNT 被合并规则并进别的 TNT，当量会丢失。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

```text
/carpet mergeTNTdebug true
/mergeTNT 0 70 0 5 80
/mergeTNT ~ ~1 ~ 5 80
```

## botnoclip

任何实体都推不动 Carpet 假人，包括玩家、生物和其他假人，放好的假人会保持原位。假人对玩家仍有推力，所以假人和玩家不能完全重叠。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## botToolSwap

假人捡起工具时，会和主手工具比较。只比较同类工具：镐、斧、锹、锄、剑按物品标签判断，剪刀按物品判断。如果两件中只有一件有经验修补，优先换那一件；否则比较附魔总等级，诅咒每级记 -10，等级高的胜出。

另外，主手工具剩余耐久只剩 10% 或更少（至少 1 点）时，会换成背包里同种工具中耐久最高的一件。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## botmemo

开启 `/botmemo <名字> save` 与 `/botmemo <名字> run`。`save` 记录假人的位置、朝向和当前动作；`run` 恢复这些状态，假人不在线时会先在记录的位置生成。动作在假人完整加入后才应用，所以恢复的 `use continuous` 仍然保留原版 4 gt 冷却。

记录写到 `config/carpet-dan-addition/botmemo.json`，服务端重启后仍然存在。背包、血量、药水效果和坐骑不会被保存。

- Type: `Boolean`
- Default: `true`
- Options: `true`、`false`
- Categories: `dan`

```text
/botmemo hai_dan save
/botmemo hai_dan run
```

## botChineseName

允许 Carpet 的 `/player` 命令使用带引号的中文名：

```text
/player "测试" spawn
```

名字参数始终是原版的字符串类型。规则关闭时，包含非 ASCII 字符的 `/player` 命令会在执行时被拒绝，所以切换规则立即生效。引号必须加，因为不加引号时参数仍然只接受 ASCII。客户端也安装本 mod 时，Tab 补全会自动补上引号。

- Type: `Boolean`
- Default: `true`
- Options: `true`、`false`
- Categories: `dan`

## deathchest

玩家死亡后，物品会装进死亡点的箱子，而不是掉在地上：最多 27 组装 1 个箱子，更多时上下叠 2 个。箱子不受保护、不标主人、不存经验。创造和旁观模式玩家、以及开启 `keepInventory` 时跳过。

如果死亡点在世界高度限制之外，会使用最近的有效高度；找不到空气位置时，最后会覆盖方块。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## leashableVillagers

村民和流浪商人可以像其他可拴生物一样被拴绳拴住并拉着走。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## villagerneverstoptrading

冻结每笔交易的已用次数，交易不会锁定，需求也不会增长，价格停在当前值。对村民和流浪商人生效。每次交易只做常数次判断，不使用命令，也不改 NBT。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## noBatSpawning

把 Carpet 的 ambient 刷怪速率设为 0，蝙蝠不再自然生成。已有的蝙蝠、刷怪蛋、刷怪笼和命令不受影响。幻翼不在此规则范围内，用原版 `/gamerule spawn_phantoms false`。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## noAquaticSpawning

把 `water_creature`（鱼、海豚）、`water_ambient`（鱿鱼）、`underground_water_creature` 和 `axolotls` 的 Carpet 刷怪速率设为 0。已有的生物、刷怪蛋、刷怪笼和命令不受影响。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## summoncount

给原版 `/summon` 增加可选的 `<count>` 参数。`/summon <实体> <坐标> <数量>` 和 `/summon <实体> <坐标> <nbt> <数量>` 会在指定位置一次生成 `<数量>` 个实体；NBT 模板里的 `UUID` 字段会被移除，避免副本之间撞 UUID。原版分支保持不变。规则为 `false` 时命令仍注册，但执行会提示未开启，不会生成实体。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

```text
/summon minecraft:pig 0 -59 0 3
/summon minecraft:pig 0 -59 0 {NoAI:1b} 2
```

## easyMaxLevelBeacon

信标下面只要有一块信标底座方块，就按完整金字塔的 4 级计算：效果范围最大，副效果槽也解锁。

切换规则后，需要让信标重新计算底座才会生效：重新放置信标，或改动一块底座方块。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

移植自 [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition)（`easyMaxLevelBeacon`）。

## fancyFakePlayerName

用 `/player <名字> spawn` 生成的假人，名字后会加 `_<队伍>`，并加入名为 `<队伍>` 的计分板队伍，队伍前缀是加粗深绿色的 `[<队伍>] `，在 Tab 列表和聊天里容易区分。修改规则后约 1 秒内重新应用；设为 `false` 会关闭并移除插件创建的队伍。

这条规则填的是队伍名，不是布尔开关：`true` 和 `1` 会被拒绝并报错；要关闭请填 `false`，要启用请填 `bot` 这样的队伍名。

- Type: `String`
- Default: `false`
- Options: `false`、`bot`、`fake_player`（可填任意队伍名）
- Categories: `dan`

```text
/carpet fancyFakePlayerName bot
/player Steve spawn      # 生成 Steve_bot，并加入 bot 队伍
```

移植自 [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition)（`fancyFakePlayerName`）。


## usefulgoldencarrot

- Type: `String`（字符串）
- Default: `false`
- Options: `false`、`true`、`ultra`
- Categories: `dan`

```text
/carpet usefulgoldencarrot true    # 普通金苹果效果 + 治疗僵尸村民
/carpet usefulgoldencarrot ultra   # 附魔金苹果效果 + 仍可治疗
```

- `false`：原版金胡萝卜。
- `true`：满饱食度也能吃，附加生命恢复 II 5 秒、伤害吸收 I 120 秒；手持金胡萝卜右键带虚弱的僵尸村民可治疗（消耗 1 个）。
- `ultra`：满饱食度也能吃，附加生命恢复 II 20 秒、伤害吸收 IV 120 秒、抗性提升 I 300 秒、防火 I 300 秒；仍可治疗僵尸村民。

规则在运行时读取，切换后立即生效；只装服务端也能吃到并生效，客户端也装同一 jar 才有完整的进食动画。

## enhancedWorldEater

把原版防爆方块的爆炸抗性改成一个更小的值，让普通 TNT 也能炸掉它们。

原版把爆炸抗性 ≥ 17 的方块视为防爆：黑曜石、哭泣的黑曜石、远古残骸、下界合金块、强化深板岩、附魔台、重生锚、末影箱（都是 1200），以及少数在 17~100 之间的方块。开启规则后，这些方块统一改用设定值；设成 `0` 时爆炸会直接摧毁它们本身，所以 `0` 基本等于"TNT 炸掉一切"，除非方块在白名单里。

基岩、三种铁砧、末地传送门框架、末地传送门、末地折跃门永远豁免：炸掉它们会毁掉地图或回程通道。低于阈值的方块完全不碰，所以规则也不会把本来就好炸的方块变得更硬。

只挂了 `Block#getExplosionResistance`。自己重写了该方法的方块（原版楼梯、流体）不受影响；原版里这些方块的抗性都低于阈值，所以实际看不出差别。

- Type: `Double`
- Default: `-1`
- Options: `-1`，或 `0` 到 `16` 之间的任意值
- Categories: `dan`

```text
/carpet enhancedWorldEater 0.5   # 黑曜石、远古残骸等按接近石头的抗性计算
/carpet enhancedWorldEater 0     # 爆炸直接摧毁它们（基岩和传送门仍然安全）
/carpet enhancedWorldEater -1    # 恢复原版
```

超过 16 的值会被拒绝：那会把受影响范围里抗性较低的那批方块反而改得更硬，正好和规则的目的相反。

每次爆炸都会重新读取该值，切换后立即生效。

移植自 [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition)（`enhancedWorldEater`，该规则已从 AMS master 移除）。

## leashbreakLength

拴绳被拉断的距离（格）。填 `0` 表示绳子在任何距离都不会断。

原版 `Leashable#tickLeash` 用被拴生物与持有者的距离和 `Leashable#leashSnapDistance()`（默认 12）比较，一旦超过就播放 `LEAD_BREAK` 并执行 `leashTooFarBehaviour()`，也就是把绳子放掉。从 6 格开始的弹性拉扯（`leashElasticDistance()`）是另一个阈值，本规则不会改动它。`Leashable#canHaveALeashAttachedTo` 读取的也是同一个断裂距离，所以填 `0` 时超过 12 格也能把绳子拴上去，而不是只能拴 12 格以内。

正数直接替换原版的 12 格断裂距离；`0` 会被映射成 `Double.MAX_VALUE`，绳子在任何距离都不断，而不只是把断裂推迟。负数会被拒绝。该值每 tick 都会重新读取，`/carpet leashbreakLength ...` 切换后立即生效，不需要重启；只需装在服务端。

- Type: `Integer`
- Default: `12`（原版）
- Options: `0`、`6`、`12`、`16`、`32`，或其他任意非负整数
- Categories: `dan`

```text
/carpet leashbreakLength 0     # 永远不会断
/carpet leashbreakLength 40    # 超过 40 格才断
/carpet leashbreakLength 12    # 恢复原版
```

## leashableFirework

滑翔中使用烟花火箭时，不再断开拴绳。

原版 `FireworkRocketItem#use` 在玩家处于滑翔状态时会调用 `Entity#dropAllLeashConnections`——也就是烟花即将给滑翔加速的那一刻。这个方法会把手里的拴绳和自己身上拴着的绳子全部放掉，同时播放 `LEAD_BREAK` 音效，所以飞行途中放烟花会把场上的拴绳全扯断。

开启本规则后，这次调用被替换成直接返回 `false`，调用方据此认为"什么都没被放掉"：烟花照常生成并加速，拴绳保持连接，也不再播放断绳音效。

只改动这一处调用。距离过远、用剪刀、生物自己扯断等情况仍然按原版断绳（参见 [`leashbreakLength`](#leashbreaklength)）。

- Type: `Boolean`
- Default: `false`
- Categories: `dan`

```text
/carpet leashableFirework true    # 鞘翅飞行时也牵着绳
/carpet leashableFirework false   # 原版行为
```

规则在使用烟花时读取，切换后立刻生效；只装服务端即可。

## portalSpawningNoPlayerCheck

原版下界传送门的僵尸猪人生成在 `NetherPortalBlock#randomTick` 里判定，五个条件中最后一个是 `level.anyPlayerCloseEnoughForSpawning(pos)`。这个判断分两级：`DistanceManager#hasPlayersNearby` 先用每区块的自然刷怪计数器快速筛选（5 区块内为真、8 区块外为假、6~8 区块进入精确判断），再由 `ChunkMap#playerIsCloseEnoughForSpawning` 要求目标区块中心 128 格水平范围内有非旁观者玩家；不看 Y、不看视线、不看方块遮挡。

开启本规则后，只把这一条当作成立。前面四条条件、向下找传送门底、`isValidSpawn` 和上方空间检查全部保持原样，所以规则不会在原版不允许的位置生成猪人。

**本规则不加载区块，也不会让传送门 tick。**"附近没有玩家"同时也意味着没有 `PLAYER_SIMULATION` ticket、自然刷怪计数器不更新：区块未加载，或区块已加载但不进行实体 tick 时，传送门仍然不会生成任何东西。想让规则真正起作用，请用 `/forceload` 或传送门 ticket 保持区块加载。

- Type: `Boolean`
- Default: `false`
- Categories: `dan`

```text
/carpet portalSpawningNoPlayerCheck false   # 原版：需要 128 格内有玩家
/carpet portalSpawningNoPlayerCheck true    # 区块已加载且获得随机刻即可尝试
```

规则在每个随机刻读取，切换后立刻生效；只装服务端即可。

## mergePearl

原版每颗末影珍珠都独立 tick：各自算重力、阻尼、方块 raycast、实体 raycast、刷新区块加载票、执行方块效果。本规则的值是速度门槛（格/tick）：同一维度且 **位置与速度逐位完全相同**、运动长度不小于该值的珍珠会被合并成一颗真实的 `ThrownEnderpearl`，由这一颗承担飞行运算，合并进来的 Owner 另存一份列表。

- `-1`（默认）表示永不合并；`0` 表示任何速度都合并，包括完全静止的珍珠；正数表示只合并速度不小于该值（包含等于）的珍珠。提高门槛只是过滤哪些珍珠有资格合并，不会放宽精确比较，已经合并的珍珠也不会被拆开。
- 合并是精确比较：位置与速度用 `Double.doubleToLongBits` 逐位比对，没有 epsilon，也没有距离容差。正常游玩的珍珠几乎不可能满足，只有珍珠炮、珍珠缓存和弱加载蓄力装置才会造出完全重合的副本。
- 列表保留重复：A、B、A 三颗合并后是三个逻辑成员；两个已合并的组再次合并时，两份列表直接拼接，不会丢成员也不会去重。
- 飞行期间不遍历列表。只有代表珍珠会注册给某个玩家（用于原版的末影珍珠加载票）；列表只在合并、命中、Owner 死亡或下线、实体保存与读取时才会被处理。
- 有效命中时按列表逐条重放原版传送：同样用 `oldPosition()` 作落点、同样的 `TeleportTransition`、重置摔落距离与冲量状态、每颗独立 5% 末影螨判定、每颗独立 `hurtServer(..., 5.0F)`、传送门冷却照旧。所有成员处理完才移除代表珍珠；某个 Owner 不合法不会阻止其他人。
- 合并珍珠只随世界存档保存。Owner 列表写进实体 NBT 的 `CarpetDanMergedOwners`；它们**不会**写进 playerdata，也不会在玩家下线时被移除，所以重启服务器不会刷出重复副本。
- 代表 Owner 死亡时只移除它对应的成员；代表下线时从仍在线的成员里改选代表。不会因为有成员离开就移除整颗珍珠。

与原版的已知差异：所有 Owner 共享代表珍珠的那一次 raycast 结果；`EntityTickList` 的执行顺序也可能让合并珍珠对冻结 TNT、矿车等实体的反应与分开的珍珠略有不同。

- Type: `Double`（格/tick）
- Default: `-1.0`
- Categories: `dan`

```text
/carpet mergePearl -1    # 永不合并（默认）
/carpet mergePearl 0     # 任何速度都合并，包括静止珍珠
/carpet mergePearl 2.0   # 只合并速度 ≥ 2 格/tick 的珍珠
```

规则值在珍珠入索引时读取，切换后立刻生效。改回 `-1` 会停止新的合并，但不会丢弃已合并的珍珠：它们保留 Owner 列表，仍会传送所有 Owner。除 `-1` 以外的负数会被拒绝。只装服务端即可。

## OldXpFarm

1.21.1 中，愤怒的僵尸猪人每 tick 会在 AI 步骤把 `lastHurtByPlayerTime` 刷新为当前 tick，因此即使之后被非玩家来源杀死，也会被算作玩家击杀并掉落经验。26.3 删除了这次赋值，而 `LivingEntity#dropExperience` 仍要求 `lastHurtByPlayerMemoryTime > 0` 或“始终掉经验”的实体。本规则恢复 1.21.1 的赋值：猪人愤怒时把 `lastHurtByPlayerMemoryTime` 刷新为 `tickCount`，非玩家击杀也会掉正常经验（成年无装备为 5 XP）。同一个记忆字段在 26.3 也用于战利品表的 `playerKilled` 判定，因此 1.21.1 的该副作用一并保留。

本规则同时取消僵尸系随机首领（leader）判定。26.3 原版 `Zombie#handleAttributes` 可用 `random.nextFloat() < difficultyModifier * 0.05` 把僵尸系生物晋升为首领，获得 `+0.5` 到 `+0.75` 的增援概率并乘以最大生命值（2–5 倍）；开启后该随机判定强制失败，不再生成新的首领。已经存在的首领不会改变。

- Type: `Boolean`
- Default: `false`
- Categories: `dan`

```text
/carpet OldXpFarm false   # 26.3 原版：愤怒猪人仍需玩家记功；允许首领
/carpet OldXpFarm true    # 1.21.1 愤怒猪人经验；不再生成首领
```

规则在 AI 步骤和属性初始化时读取，游戏内切换对新 AI tick 和新生成的生物立即生效。只装服务端即可。
