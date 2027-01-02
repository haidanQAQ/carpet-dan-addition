# 规则

[English](Rules.md) | 简体中文

所有规则都属于 `dan` 分类，用 `/carpet <规则> <值>` 修改。`/carpet list dan` 可以列出该分类。除非某条规则单独说明，修改立即生效。部分功能受原版客户端预测限制；服务端保持权威，本模组不添加自定义同步协议。

## optimizedOutOfBoundsBlockRaycast

**建筑高度外方块射线优化**。服务端按当前维度的建筑高度，跳过方块碰撞射线（`COLLIDER`）在高度外的空格。例如，整段都在上限以上的珍珠可在常数时间内完成方块检测。跨界时按原顺序访问高度内的格子，方块形状和流体求交仍使用原始端点。原版端点延伸触及有效层时仍会检测。两端都在高度内、数值异常或上下文不受支持时沿用已有实现。

不缩短运动距离或实体搜索范围，保留世界边界判定、珍珠加载票以及对可追踪但未运算的 TNT 的命中。无需安装 Lithium，安装 0.26.6 时可保留其射线优化。若其他实现移除了遍历调用点，本优化不生效。REMS 的 `projectileRaycastLength` 可能缩短射线，`noSensationPearlLoad` 可能跳过高空实体检测。使用 Entity Anchor 时建议关闭这两项，本规则不会撤销它们的效果。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`、`optimization`

```text
/carpet optimizedOutOfBoundsBlockRaycast true
```

## TNTchunkloading

已点燃的 TNT 存活期间，每 tick 检查其运动向量在水平方向上的合速度。当 `sqrt(vx² + vz²)` 严格大于阈值（单位为格/tick）时，给它当前所在的区块加一张 80 游戏刻的加载票。加载票的 flags 与末影珍珠票相同，覆盖半径 2 个区块。只给当前区块发票，不预测下一 tick 的移动；竖直速度不计入。`false` 关闭；`0` 会让每个仍在 tick 且有非零水平速度的 TNT 加载当前区块。阈值必须是非负有限数字。

- Type: `String`
- Default: `false`
- Options: `false`，或任意非负数字（建议值 `0`、`0.5`、`1.0`、`2.0`、`5.0`）
- Categories: `dan`

```text
/carpet TNTchunkloading 0.5
```

## fishingTreasureNoOpenWater

`false` 保持原版。`true` 只在原版鱼钩进行战利品掷骰时移除宝藏池的开放水域要求：仍然使用普通钓鱼表及其鱼/垃圾/宝藏池和幸运权重（基础权重 85/10/5），因此宝藏仍要和鱼、垃圾竞争；其他谓词、显式 `in_open_water=false` 条件、非鱼钩实体、进度及数据包条件保持不变。`imba` 用宝藏表代替普通钓鱼表，只产出宝藏。这些改动不替换整个钓鱼系统。

- Type: `String`
- Default: `false`
- Options: `false`、`true`、`imba`
- Categories: `dan`

```text
/carpet fishingTreasureNoOpenWater true
```

## hoeObsidianToBedrock

用 `/carpet hoeObsidianToBedrock true` 开启。用锄头右键普通黑曜石的任意面，原地转化为基岩，无掉落。哭泣的黑曜石不受影响。生存模式成功转化时消耗 1 点基础耐久，耐久附魔生效。创造模式不消耗耐久。若副手盾牌优先格挡，可潜行使用锄头。

关闭规则不会还原已转化的基岩。如需用锄头挖掉基岩，请另行开启 `hoebedrockbreaking`。

- Type: `Boolean`
- Default: `false`
- Categories: `dan`

## hoebedrockbreaking

开启本规则并在客户端启用 Tweakeroo 的 `tweakToolSwitch` 后，挖基岩时会按干草块选择工具，仍遵循 Tweakeroo 的槽位和耐久设置。

主手拿锄头可以破坏基岩。破坏时不掉落物品（精准采集也不掉），使用正常工具挖掘规则处理耐久和统计。进度按“锄头挖石头”计算：玩家对干草块参考状态的破坏速度除以 1.5 硬度和正确工具除数，包含效率、急迫和玩家属性。钻石锄带效率 V 与急迫 II 时每 tick 可以挖掉一块基岩。服务端保持权威；未安装模组的原版客户端不会获得瞬挖预测，需要等待服务端确认。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## crispydeepslate

只让 `minecraft:deepslate` 方块在计算破坏进度时按硬度 1.5 而非 3.0；正确工具除数（30）或错误工具除数（100）以及玩家破坏速度仍正常应用。深板岩矿石、其他方块和方块掉落都不变。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## TNTdrag

控制 `PrimedTnt.tick()` 使用的空气阻尼字面量。`float` 保留原版单精度 `0.98F` 扩宽成 double 的结果；`doublefloat` 只把精确的扩宽值 `0.98F` 改成双精度字面量 `0.98D`，如果需要其他模组已经替换了该值，则不会改动。文档不对两个选项对应哪个历史版本作绝对断言。

- Type: `String`
- Default: `float`
- Options: `float`、`doublefloat`
- Categories: `dan`

## mergeTNTdebug

启用 `/mergeTNT <pos> [n] [m]`，生成一个携带 `n` 份 TNT 当量的点燃 TNT。`pos` 是原版三段坐标，支持绝对坐标、相对坐标（`~`）和局部坐标（`^`）；使用 `Vec3Argument.vec3(false)`，整数 X/Z 不会自动取方块中心。`n` 为正整数，默认 1，除整数范围外没有额外业务上限。`m` 是引信 tick 数，默认 80（允许范围 0..32767）。命令需要 gamemaster 权限且始终注册，规则在命令执行时检查。TNT 初速度为零，当量只保存在内存中，被其他合并规则合并时数量会丢失。爆炸时先同步执行 `n-1` 次额外爆炸，再执行最后原版爆炸，可能造成明显卡顿；游戏规则 `tntExplodes` 为 false 时不执行额外爆炸。引信为 0 也不会在命令执行时当场爆炸，仍要等待实体 tick。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

```text
/carpet mergeTNTdebug true
/mergeTNT ~ ~1 ~ 5 80
```

## summoncount

给原版 `/summon` 的两条分支增加可选正整数 `<count>`：`/summon <entity> <pos> [nbt] <count>`。命令保留原版权限检查并始终注册，规则在执行时判断，关闭时命令失败。生成前会递归移除实体根及 `Passengers` 乘客的 `UUID`，保留 owner 字段、引用及其他无关 NBT。每个实体单独创建；遇到第一个失败就停止，已创建的实体保留，并报告成功创建了多少个。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## botnoclip

规则开启时，只要两个实体都是玩家且至少一个是 Carpet 假人，就取消 `Entity.push`。玩家↔假人和假人↔假人都双向取消推挤。非玩家实体仍可推动假人，正常碰撞/拥挤仍然存在；不修改碰撞形状、统计或客户端移动预测。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## botToolSwap

对服务端的 Carpet 假人有两种行为：

- **拾取换手**：假人捡到工具时，与当前选中槽中同类型的工具比较。经验修补优先于没有经验修补；否则统计附魔分数（每级诅咒 −10，其他附魔每级 +1）。分数相同时最大耐久更高者优先。捡到的工具更好时，把它换到当前选中槽，旧工具放回来源槽。
- **耐久替换**：工具剩余耐久即将降到最大耐久的 10% 以内或已经损坏前，扫描普通背包和快捷栏 0–35 槽（绝不使用副手或装备槽），寻找同物品且剩余耐久最高的候选。只有旧工具已损坏，或候选剩余耐久大于“旧工具剩余耐久 + 最大耐久的 10%（至少 1）”时才替换。必须先让原版的使用/攻击清理完成；转换结果（例如胡萝卜钓竿变成钓鱼竿）和副手不会被覆盖。规则关闭时直接走原版路径，不复制物品。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## botSign

红石假人告示牌。普通或悬挂告示牌的一面写一条命令，保留开头的 `/`。通电后尝试一次，断电时用 `/player <名字> kill` 的断线路径踢出该牌召唤的假人。正反面都写了受支持的命令前缀时优先正面。

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`, `command`

空行忽略，普通换行补一个空格。要在名字或单词中间换行，在上一行末尾加 `\`，例如第二块牌读取的是 `/botmemo FarmBot run`。中文名用英文双引号。

```text
/player FarmBot
spawn at
100 64 200
```

```text
/botmemo
Farm\
Bot run
```

- 牌上的 `/player <名字> spawn` 默认使用生存模式，指定坐标时也无需写 `in survival`。显式指定模式（如 `spawn in creative`）时按指令执行。默认位置和相对坐标原点均为牌中心。手动指令和备忘保存的模式不受影响。
- `/botmemo <名字> run` 需要开启 `botmemo` 且已有同名备忘。不会接管在线玩家或重置已在线假人。手动踢出后需重新通电。
- 每游戏刻采样，极短脉冲可能错过。拆牌、修改命令、区块卸载或关闭规则会释放该牌的假人。带电的牌重新加载后会重新尝试。不会为告示牌添加加载票。
- **仅在可信环境开启。** 任何能写牌的玩家都可用告示牌权限召唤假人或调用已有备忘。仅允许上述两类指令，不能在牌上执行其他命令。

```text
/carpet botSign true
```

## botmemo

`/botmemo <name> save` 会覆盖同名记录。`/botmemo <name> remove` 只删除当前世界的记录，假人离线时也能使用，不会让在线假人下线。`/botmemo <name> run` 恢复已保存的状态。`save` 把位置、朝向、游戏模式、选中槽和假人动作（包括 `continuous` 持续使用动作）保存到当前世界的 `data/carpet-dan-addition/botmemo.json`。`run` 恢复在线假人；离线时在可能的情况下生成，并在假人初始创建完成后延迟 2 tick 重新应用动作。规则关闭时所有子命令均不可用。开启后可用 `/botmemo migrate` 迁移旧文件。旧文件位于 `config/carpet-dan-addition/botmemo.json`；迁移遇到重名时优先当前世界自己的记录，其余冲突或无法处理的记录会报告，不会静默覆盖。写入使用临时文件并报告保存失败。未保存或尚未落盘的状态可能丢失；文件按世界隔离，不是全局文件。

- Type: `Boolean`
- Default: `true`
- Options: `true`、`false`
- Categories: `dan`

## botChineseName

允许在创建假人时使用带引号的 Unicode（例如中文）名称。玩家参数使用 Brigadier 字符串解析，所以包含空格或转义的名称可以加引号。规则开启时接受带引号和不带引号的 Unicode 名称；关闭时 `/player` 和 `/botmemo` 创建会被拒绝，但管理、传送、丢弃、杀死或重连已有中文名假人仍然可用。补全只会给 `/player` 和 `/botmemo` 的玩家名参数添加必要引号；不会全局改写其他命令的引号、NBT、坐标、选择器或第三方命令参数。客户端不需要安装模组，也没有自定义名称同步数据包。

- Type: `Boolean`
- Default: `true`
- Options: `true`、`false`
- Categories: `dan`

## deathchest

真实玩家死亡时，在死亡位置创建真实箱子，并尽可能把物品栏装入。27 组以内使用一个箱子，28–54 组使用上下叠放的两个箱子。遵守高度限制，并在附近已加载列中寻找可用位置。找不到位置或部分存放失败时，剩余物品会安全掉落到可接受的位置，而不是直接删除；危险或不支持的位置会被避开。带诅咒的物品按原版处理。箱子是普通容器，没有所有者、保护、锁定或持久化保证，可能被其他玩家改动；本规则不承诺所有失败情况下物品都绝对安全。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## leashableVillagers

村民和流浪商人可以像其他可拴生物一样被拴住并拉动。原版交互冷却只在这些生物之外存在，因此村民交易、僵尸村民治疗等交互在需要时仍优先。正常解绳、剪断、死亡等原版断开路径仍然有效。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## villagerneverstoptrading

开启后，商人报价的已用次数和需求被冻结：取消 `increaseUses`、`updateDemand`、`resetUses` 和 `setToOutOfStock`，并让 `isOutOfStock`/`needsRestock` 返回 false。规则开启期间，补货和每日需求追补不会改变已锁定的报价。声望、村庄英雄、交易经验、升级、价格、流浪商人及其他商人机制仍然独立工作。网络路径上，客户端副本会把已用次数编码为 0、最大次数编码为 `Integer.MAX_VALUE`，避免原版客户端本地耗尽；不会重写存档里的报价数据。关闭规则后恢复原版库存、补货和需求行为；已有报价可能已经满足原版耗尽条件，因此会按原版立即耗尽或补货。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## noBatSpawning

在 `NaturalSpawner.spawnCategoryForChunk` 阻止 `AMBIENT` 类别（蝙蝠及其他模组/数据包加入该类别的内容）的自然生成。不改写刷怪率表、Carpet 刷怪率或生成尝试次数，因此 Carpet 倍率仍对其他类别生效。刷怪蛋、刷怪笼、命令、已有实体和其他类别不受影响。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## noAquaticSpawning

阻止四个实际水生类别的自然生成：`WATER_CREATURE`（海豚、鱿鱼、鹦鹉螺）、`WATER_AMBIENT`（鳕鱼、鲑鱼、河豚、热带鱼）、`UNDERGROUND_WATER_CREATURE`（发光鱿鱼）和 `AXOLOTLS`（美西螈）。使用与 `noBatSpawning` 相同的独立自然生成门禁，不修改刷怪率表和 Carpet 倍率，不影响刷怪蛋、刷怪笼、命令或已有实体。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## beaconEffectDuration

信标效果持续时间。`-1` 沿用原版各级时长（11、13、15、17 秒）。正整数指定每次刷新的秒数，同时适用于主效果、升级后的主效果和副效果，可与 `easyMaxLevelBeacon` 同用。

每 80 游戏刻（正常速度下 4 秒）刷新一次。设为 `60` 时，离开范围后通常还剩 56～60 秒。小于 4 秒时可能出现间断。改动从下次施加起生效，不会截短已有的同级效果。

- Type: `Integer`
- Default: `-1`
- Options: `-1`, `1`–`107374182`
- Categories: `dan`

```text
/carpet beaconEffectDuration 60
```

## easyMaxLevelBeacon

信标正下方直接有底座方块且规则开启时，信标按 4 级金字塔计算，并可用一块底座运行最高级效果。保留原版信标刷新周期（80 游戏刻）；4 级效果默认持续 340 tick，可用 `beaconEffectDuration` 调整，所以关闭规则不会立刻移除已有效果，也不会反向补足天空或无遮挡条件。天空、遮挡、方块更新及客户端光柱/效果预测仍按原版与服务端规则。移植自 [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition)（`easyMaxLevelBeacon`）。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## fancyFakePlayerName

包含已配置的队伍名（规则值；空白或 `false` 关闭规则）。开启后，假人使用 `<name>_<team>` 队伍后缀，并显示彩色的 `[team]` 前缀。最终名字在创建前校验，长度限制包含队伍后缀；空名、非法 Unicode、`true`/`1` 及非法队伍值会被校验器/命令拒绝。不会重命名已有假人。规则会跟踪队伍所有权，不会删除或覆盖其他玩家/外部队伍的状态；遇到同名外部队伍时返回错误而不是抢占。每 20 tick 管理一次，重新检查显示名、前后缀、友伤、可见性、颜色、碰撞规则和成员集合。

移植自 [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition)（`fancyFakePlayerName`）。

- Type: `String`
- Default: `false`
- Options: `false` 或队伍名（不能是 `true`/`1`）
- Categories: `dan`

## usefulgoldencarrot

`false` 保持原版。规则开启后，满饱食度也能吃金胡萝卜（仅非旁观玩家）。`true` 在食用时附加普通金苹果效果（生命恢复 II 5 秒、伤害吸收 I 2 分钟）；`ultra` 附加附魔金苹果效果（生命恢复 II 20 秒、伤害吸收 IV 2 分钟、抗性提升 I 5 分钟、防火 I 5 分钟）。同一规则还允许金胡萝卜治疗虚弱的僵尸村民：消耗一个金胡萝卜、开始转化并遵守虚弱条件。不修改静态 `Items.GOLDEN_CARROT` 原型；效果只在逻辑服务端应用。原版客户端食用动画/预测限制仍然存在，服务端权威。

- Type: `String`
- Default: `false`
- Options: `false`、`true`、`ultra`
- Categories: `dan`

## enhancedWorldEater

对直接来源实体为点燃 TNT 的爆炸，可以降低选定高抗性方块的爆炸抗性。规则值为 `-1`（关闭）或 `0`–`16`（条件匹配时采用的方块抗性）；17 是本模组的阈值，不是原版常量。只处理不在豁免集合中的方块（基岩、铁砧系列、末地传送门框架/末地传送门/末地折跃门、命令方块系列、屏障、结构方块、拼图方块、光源方块、测试方块）；原版总抗性必须至少为 17，且方块自身抗性也至少为 17。流体抗性（水/岩浆 100；原版参考值包括石头 6.0、末影箱 600）、自定义爆炸伤害计算器和非 TNT 爆炸均保留；最终抗性取“配置值与流体抗性的最大值”。豁免方块和低于阈值的方块不变。原版顺序射线能量、抗性 getter 和子类行为（楼梯可能委托基础方块）仍照常处理；配置为 0 不保证不同环境下必定炸毁，0.5 也不等于接近石头。源自已移除的 [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) `enhancedWorldEater` 思路，本项目为 26.3 全新实现。

- Type: `Double`
- Default: `-1.0`
- Options: `-1.0` 或 `0.0`–`16.0`
- Categories: `dan`

## leashbreakLength

设置拴绳断裂距离。`12` 透传实体原始的 `leashSnapDistance()`：快乐恶魂仍保持原版 16 格，第三方覆盖也会保留。正值会用该值替换断裂距离。`0` 只免除正常距离断裂；主动解绳、剪断、死亡、移除和失效仍会断开。六格的弹性拉扯距离不变，也不会增加长距离区块检索。数值每 tick 读取；拒绝负数。

- Type: `Integer`
- Default: `12`
- Options: `0`、`6`、`12`、`16`、`32`
- Categories: `dan`

## legacyStackableShulkerBoxes

旧版空潜影盒堆叠。需同时启用 Carpet 的 `stackableShulkerBoxes`。上限由 Carpet 控制，`true` 为 64，也可指定 2 至 64。只开启本规则没有效果。

- 地面上颜色及组件相同的空盒可合并，超过上限的部分留在地上。装有物品的盒子不参与。
- 玩家捡起时保留原有整组，不并入背包中的另一组。左键整组拿起或放入空格，右键向空格放一个。左键点击已有同款空盒的普通槽位时交换两组，右键不追加。Shift + 左键整组转移至可用空格。
- 漏斗直接吸入地面掉落物时保留整组。从容器抽取或向下游输出时一次一个，每个占用独立空格；没有空格则保留在来源处。

关闭本规则后恢复 Carpet 当前行为。建议双端安装，避免客户端预测与服务端不一致。降低 Carpet 上限或关闭 Carpet 主规则前，建议先拆开超过新上限的堆叠。

- 类型: `Boolean`
- 默认值: `false`
- 选项: `false`, `true`
- 分类: `dan`, `survival`, `feature`

```text
/carpet stackableShulkerBoxes true
/carpet legacyStackableShulkerBoxes true
```

## enhancedStonecutter

增强切石机。新增的转换均为 1:1，保留物品自定义名称、铜箱内容等组件。

- **涂蜡铜**：15 类涂蜡铜制品各有四个氧化阶段，可任选其余三个阶段，形态和涂蜡状态不变。例如涂蜡铜灯只能变为其他阶段的涂蜡铜灯。未涂蜡铜不参与。
- **木材**：25 对木材可双向去皮与还原，包括原木、木头、下界菌柄、菌核及竹块。不跨木种，不把原木换成六面树皮木。

原版配方保留。若数据包已有同输入、同输出的标准切石配方，优先采用数据包的配方。使用原版配方同步，客户端无需安装本模组。切换规则或在开启时执行 `/reload` 会关闭已打开的切石机，输入物按原版流程退回。

- 类型: `Boolean`
- 默认值: `false`
- 选项: `false`, `true`
- 分类: `dan`, `survival`, `feature`

```text
/carpet enhancedStonecutter true
```

## optimizedSpawning

本刻某类生物达到当前维度上限后，跳过该类后续区块的自然生成尝试。

每次开始区块生成尝试前重新检查当前维度的全局上限。不会中断已经开始的群体生成，也不改 Carpet 的刷怪倍率。达到上限后会少消耗随机数，生成结果可能变化。

- 类型: `Boolean`
- 默认值: `false`
- 选项: `false`, `true`
- 分类: `dan`, `optimization`

```text
/carpet optimizedSpawning true
```

移植自 [Carpet IGNY Addition](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee658ac6c0e97bcfaead4f4484e0b174454c0)。

## easyPlaceNoBlockUpdate

simple 抑制邻居和形状更新，true 还抑制放置回调、计划刻和方块事件。仅对有协议标记的放置生效。

建议先用 `simple`。例如用投影放置红石块时，相邻的红石灯不会立即亮起。`true` 还可让沙子暂时悬空。两档都不阻止后续外部更新。普通右键不打标；其他工具发送相同 X 标记时也会触发。两端安装可识别无属性方块。

- 类型: `String`
- 默认值: `false`
- 选项: `false`, `simple`, `true`
- 分类: `dan`, `survival`, `feature`

```text
/carpet easyPlaceNoBlockUpdate simple
```

移植自 [Carpet IGNY Addition](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee658ac6c0e97bcfaead4f4484e0b174454c0)。

## easyPlaceNoBlockUpdateCondition

always 始终，sneaking 仅潜行，standing 仅非潜行。需启用 easyPlaceNoBlockUpdate。

只控制更新抑制，独立于更好的轻松放置协议。`standing` 判断未按潜行键，不要求落地。

- 类型: `String`
- 默认值: `always`
- 选项: `always`, `sneaking`, `standing`
- 分类: `dan`, `survival`, `feature`

```text
/carpet easyPlaceNoBlockUpdateCondition sneaking
```

移植自 [Carpet IGNY Addition](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee658ac6c0e97bcfaead4f4484e0b174454c0)。

## betterEasyPlaceProtocol

扩展投影轻松放置的状态编码，支持铁轨、活塞、漏斗等。建议客户端和服务端同时安装。

客户端需启用 Litematica 轻松放置。保留原有 X 编码，使用额外的 Z 编码传递中继器延迟、铁轨形状、活塞朝向、合成器禁用槽等信息。叠放蜡烛和雪片按次消耗材料。不会生成额外的活塞头，不包含上游独立的含水规则。服务端不需要安装 Litematica。请避免与其他占用同一编码的协议同时使用。

- 类型: `Boolean`
- 默认值: `false`
- 选项: `false`, `true`
- 分类: `dan`, `client`, `survival`, `feature`

```text
/carpet betterEasyPlaceProtocol true
```

移植自 [Carpet IGNY Addition](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee658ac6c0e97bcfaead4f4484e0b174454c0)。

## enchantedEnchantment

**附魔增强**。开启后以下四项同时生效。

- 锋利、亡灵杀手、节肢杀手可以共存。
- 保护、火焰保护、弹射物保护、爆炸保护可以共存。
- 弓可以同时拥有无限和经验修补，合并顺序不限。
- 生存玩家可以取走费用达到或超过 40 级的铁砧成品。必须有足够的等级，取件时按实际费用扣除。纯改名仍享受原版最高 39 级的优惠。

铁砧、附魔台和 `/enchant` 共用附魔兼容判定。物品适用范围、附魔等级上限和其他互斥关系（如精准采集与时运）保持原样。关闭规则不会移除已有附魔。切换后若铁砧已打开，可重新放入材料刷新预览。

服务端决定铁砧结算。未安装本模组的客户端仍可能显示“过于昂贵”。客户端安装本模组且规则生效时会显示实际费用。

功能参考 Carpet-Org-Addition 的 `damageEnchantmentCompatible`、`protectionEnchantmentCompatible`，Carpet-AMS-Addition 的 `superBow` 和 plusls-carpet-addition 的 `avoidAnvilTooExpensive`。

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

```text
/carpet enchantedEnchantment true
```

## leashableFirework

玩家滑翔时带着拴绳使用烟花火箭，烟花使用路径不再主动断开拴绳。其他断开路径，包括正常超距离断裂、剪断、骑乘、死亡和失效，仍然生效。本规则不关闭 `leashbreakLength`，也不替换原版拴绳连接逻辑。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## portalSpawningNoPlayerCheck

只移除下界传送门生成附近的玩家检查。原版随机刻概率（`nextInt(2000) < difficultyId`）和区块加载要求仍保留；区块加载不等于一定会随机刻。原版路径还需要传送门所在区域的实体刻等级。难度仍影响概率（和平不生成；简单 1/2000、普通 2/2000、困难 3/2000）。附近没有玩家与同维度完全无有效玩家时消失是两套不同的原版行为；本规则不添加末影珍珠式加载票，也不改变加载与全局距离管理，不保证移除检查后所有僵尸猪人生成条件都满足。服务器因空载暂停（`pause-when-empty-seconds`）时，传送门同样不会随机刻。注意 `NETHER_PORTAL_SPAWNS_PIGLINS` 在主世界维度类型为 true、下界没有，测试应使用主世界的传送门。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`

## mergePearl

只合并同一维度中位置和运动逐位完全相同（精确比较、无容差）且碰撞状态兼容（无重力/水中标记、`leftOwner`、传送门冷却、在 tickCount 8 处饱和的 tick 碰撞余量及所有者载具 id）的末影珍珠。速度阈值是每 tick 运动向量的长度（格/tick），包含边界：`-1` 从不合并，`0` 合并任意速度，正值只在达到或超过该速度时合并。一个合并组每 tick 只执行一次物理和一次射线检测；当共享射线命中时，所有仍有效的不同所有者仍会被传送，重复/共享所有者不会产生重复传送目标。被移除/死亡或所有者离线的成员由所有者快照处理；全部离线不保证仍能传送，完整重连也不一定唤醒每个旧成员。飞行/射线行为是共享的，不保证与每颗珍珠单独运行原版物理完全相同；维护过程仍可能遍历成员列表，不承诺飞行期间完全不遍历。把规则设为 `-1` 后已有组继续维护，但不再接受新成员。规则不改变原版碰撞顺序，也不添加自定义同步协议；离线/存档限制和重复 UUID 语义仍然存在。

- Type: `Double`
- Default: `-1.0`
- Options: `-1.0` 或任意非负数字（格/tick）
- Categories: `dan`

## commandStats

客户端安装 Dan Addition 后，个人计分榜按原版尺寸的 85% 显示，其他界面元素保持原有大小。

用 `/carpet commandStats true` 启用个人计分榜，再输入 `/stats on`。单人游戏只需在本地安装。联机时服务器必须安装本模组，客户端可用原版。每位真人玩家只看自己的记录，Carpet 假人不参与。

- Type: `Boolean`
- Default: `false`
- Categories: `dan`, `command`

| 命令 | 用途 |
| --- | --- |
| `/stats`、`/stats on`、`/stats off` | 切换、重建并打开综合榜、关闭并恢复原版侧边栏 |
| `/stats overview` | 累计挖掘、放置、手破基岩、生物击杀、死亡次数、游戏时长，以及今日挖掘、放置、基岩和在线时长 |
| `/stats mined`、`/stats placed`、`/stats killed` | 分别按挖掘方块、放置方块、生物种类显示前 10 名及全部合计，不计玩家击杀 |
| `/stats name Not Vanilla SSP` | 自定义标题，最多 48 个字符，支持空格。单独输入 `/stats name` 恢复默认「计分榜」或「Scoreboard」 |
| `/stats roll [gametick]` | 综合 → 挖掘 → 放置 → 生物击杀。间隔为正整数，默认 6000 游戏刻（20 TPS 下 5 分钟），也接受 `/states roll` |
| `/stats roll off` | 停在当前页。手动选页也会停止轮播 |
| `/stats refresh` | 重新读取统计，若面板已开启则重建显示，保留当前页面和轮换进度 |

标题、显示状态、轮播进度和今日数据随玩家存档保存。今日数据从规则开启后开始记录，按北京时间零点重置。隐藏面板仍记录，关闭规则则暂停。时长按游戏刻折算。面板通过原版数据包显示，不创建世界计分板目标。

挖掘和击杀使用原版个人统计。手破基岩包含锄头挖掉的基岩，属于累计挖掘的一部分，不含活塞破坏。旧存档和规则关闭期间的放置量按方块物品使用次数估算，开启后按原版成功放置事件计数。

## commandCameraMode

管理员使用 `/carpet commandCameraMode true` 开放相机模式。玩家输入 `/cam` 进入旁观，再次输入 `/cam` 返回原维度、坐标和视角，并恢复进入前的生存、创造或冒险模式。返回点保存在玩家数据中，重连后仍可使用。

- Type: `String`
- Default: `false`
- Options: `false` 禁止进入，`true` 允许所有人，`ops` 需要管理员权限，`0` 到 `4` 为最低权限等级。
- Categories: `dan`, `command`

关闭规则或收回权限后，已经使用 `/cam` 进入相机的玩家仍可原路退出。普通旁观者不能用此命令切换游戏模式。管理员另行切换到非旁观模式会清除返回点。原维度不可用时将保留返回点，可稍后重试。

功能参考 [EssentialAddons](https://github.com/Super-Santa/EssentialAddons/tree/26.3)。本实现固定使用 `/cam`，始终回原位，不额外限制危险状态下进入。

## carefulBreak

使用 `/carpet carefulBreak true` 开启。按住潜行键挖掘时，方块的实际掉落物直接进入背包。背包只能装下一部分时，剩余物品掉在方块原处。正常站立挖掘仍按原版掉落。

保留原版工具要求、精准采集、时运、经验和方块掉落游戏规则。普通箱子里散落的物品不会自动收集。功能参考 [Carpet Addons](https://github.com/imt314/carpet-addons/tree/1.16.x/src/main/java/carpetaddons/mixins/carefulbreak)。

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## OldXpFarm

开启后，新生成的僵尸猪人若原本会自带金长矛，改为持金剑。关闭后恢复原版 5% 的金长矛生成概率。已有装备和后续拾取不受影响。

恢复旧版愤怒僵尸猪人的经验行为：愤怒僵尸猪人被击杀时，即使不是玩家击杀也会沿旧版赋值路径产生经验；同时取消僵尸系随机首领的额外附魔/装备加成。只改变规则明确控制的部分；普通僵尸/猪人战利品、玩家击杀时的经验与物品区别，以及其他僵尸猪人 AI 保持不变。规则开启时刷新记忆 `lastHurtByPlayerMemoryTime`，避免 100 tick 超时；不会伪造玩家攻击者。关闭规则后记忆按原版递减。这是 26.3 的适配，不保证与每个历史旧版本快照完全一致。

- Type: `Boolean`
- Default: `false`
- Options: `true`、`false`
- Categories: `dan`
