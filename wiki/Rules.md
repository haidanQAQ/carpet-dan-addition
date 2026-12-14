# Rules

English | [简体中文](Rules_zh.md)

All rules belong to the `dan` category and are changed with `/carpet <rule> <value>`. `/carpet list dan` prints the category. A rule change applies immediately unless a section says otherwise.

## TNTchunkloading

While a primed TNT moves horizontally faster than the threshold, it adds an 80 gt chunk ticket to its current chunk every tick. The ticket has the same flags as an ender pearl ticket and covers a radius of 2 chunks. Setting the rule to `false` disables it; any non-negative number is accepted, the listed options are only for tab completion.

- Type: `String`
- Default: `false`
- Options: `false`, or any non-negative number (`0`, `0.5`, `1.0`, `2.0` are suggested)
- Categories: `dan`

```text
/carpet TNTchunkloading 0.5
```

## fishingTreasureNoOpenWater

`false` keeps vanilla behaviour: treasure requires an open water area. `true` ignores the open water requirement, so treasure can be caught anywhere the bobber lands; the treasure chance stays at the vanilla 5% weight. `imba` uses the treasure loot table only: no fish and no junk.

- Type: `String`
- Default: `false`
- Options: `false`, `true`, `imba`
- Categories: `dan`

```text
/carpet fishingTreasureNoOpenWater true
```

## hoebedrockbreaking

A hoe can break bedrock. The block drops nothing, including with Silk Touch, and costs 1 durability per block (Unbreaking applies). Breaking time matches a pickaxe mining stone: the hoe's tier speed, Efficiency, Haste and the block break speed attribute are used against stone's hardness 1.5 with the correct-tool divisor. A diamond hoe with Efficiency V and Haste II breaks one bedrock per tick.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## crispydeepslate

The `minecraft:deepslate` block is mined as if its hardness were 1.5 instead of 3.0. Deepslate ores keep their own hardness, and the block still drops the same item.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## TNTdrag

Controls the air drag factor applied by `PrimedTnt.tick()`. `float` keeps vanilla 26.2+ behaviour, where the factor is the float `0.98F` widened to double. `doublefloat` uses the exact double literal `0.98D`, matching 26.2 and earlier.

- Type: `String`
- Default: `float`
- Options: `float`, `doublefloat`
- Categories: `dan`

## mergeTNTdebug

Enables `/mergeTNT <pos> [n] [m]`. It spawns one primed TNT that carries `n` TNT equivalents and explodes `n` times at its own position; every extra pass is a separate 4.0F explosion, the same repetition Carpet's `mergeTNT` performs. It never reads or writes the counters of `mergeTNT`, `mergeTNTPro` or `mergeTNTMax`, so it works with any of them enabled, disabled or absent.

`pos` uses vanilla coordinates: absolute (`0 70 0`), relative (`~ ~1 ~`) or local (`^ ^ ^`), with the vanilla tab completion. `n` defaults to 1 and has no upper limit. `m` is the fuse in ticks and defaults to 80. The spawned TNT starts with zero velocity, so it stays at the requested coordinates until gravity acts. The count is stored in memory only; if the TNT is merged into another TNT by a merge rule, its count is lost.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

```text
/carpet mergeTNTdebug true
/mergeTNT 0 70 0 5 80
/mergeTNT ~ ~1 ~ 5 80
```

## botnoclip

No entity can push a Carpet fake player, including players, mobs and other fake players. A bot therefore stays where it was placed. Bots still push players, so a bot and a player cannot fully overlap.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## botToolSwap

When a fake player picks up a tool, it compares it with the tool in the main hand. Only the same kind of tool is compared: pickaxes, axes, shovels, hoes and swords by item tag, shears by item. If exactly one of the two has Mending, that one wins. Otherwise the tool with the higher total enchantment level wins, with every curse level counted as -10.

The rule also replaces a held tool whose remaining durability is at 10% or less (at least 1 point) with the same tool that has the most durability in the inventory.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## botmemo

Enables `/botmemo <name> save` and `/botmemo <name> run`. `save` stores the bot's position, rotation and current actions. `run` restores them; if the bot is offline, it is spawned at the saved position first. Actions are applied after the bot has fully joined, so a restored `use continuous` keeps the vanilla 4 gt cooldown.

Memos are written to `config/carpet-dan-addition/botmemo.json` and survive server restarts. Inventory, health, effects and mounts are not stored.

- Type: `Boolean`
- Default: `true`
- Options: `true`, `false`
- Categories: `dan`

```text
/botmemo hai_dan save
/botmemo hai_dan run
```

## botChineseName

Allows Carpet's `/player` command to accept quoted Unicode names:

```text
/player "测试" spawn
```

The name argument is always the vanilla string type. When the rule is off, `/player` commands containing non-ASCII characters are rejected at execution, so toggling the rule takes effect immediately. Quotes are required because the unquoted argument still only accepts ASCII. If the mod is installed on the client, tab completion inserts the quotes as well.

- Type: `Boolean`
- Default: `true`
- Options: `true`, `false`
- Categories: `dan`

## deathchest

When a player dies, the items go into chests at the death spot instead of dropping: one chest for up to 27 stacks, two stacked chests for more. Chests are not protected, do not carry an owner label, and do not store experience. Creative and spectator players and `keepInventory` are skipped.

If the death point is outside the world height limits, the nearest valid height is used. If no air space is found, blocks are overwritten as a last resort.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## leashableVillagers

Villagers and wandering traders can be leashed and pulled like other leashable mobs.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## villagerneverstoptrading

Freezes the used count of every trade, so a trade never locks and demand never grows; prices stay at their current value. Applies to villagers and wandering traders. Each trade performs constant checks only, with no commands or NBT rewriting.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## noBatSpawning

Sets Carpet's ambient spawn rate to 0, so bats stop spawning naturally. Existing bats, spawn eggs, spawners and commands are unaffected. Phantoms are not covered; use the vanilla `/gamerule spawn_phantoms false`.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## noAquaticSpawning

Sets Carpet's spawn rate to 0 for `water_creature` (fish, dolphins), `water_ambient` (squid), `underground_water_creature` and `axolotls`. Existing mobs, spawn eggs, spawners and commands are unaffected.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## summoncount

Adds an optional `<count>` argument to vanilla `/summon`. `/summon <entity> <pos> <count>` and `/summon <entity> <pos> <nbt> <count>` spawn `<count>` entities at the given position; the NBT template's `UUID` field is removed so copies do not collide. The vanilla branches are untouched. The count argument is always registered, but using it while the rule is `false` prints a failure message and spawns nothing.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

```text
/summon minecraft:pig 0 -59 0 3
/summon minecraft:pig 0 -59 0 {NoAI:1b} 2
```

## easyMaxLevelBeacon

A beacon with at least one block of a beacon base material directly underneath is treated as a complete pyramid and reports level 4: maximum effect range and the secondary effect slot unlocked.

Toggling the rule only affects beacons whose base is recalculated afterwards: replace the beacon or change one block of its base.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

Ported from [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) (`easyMaxLevelBeacon`).

## fancyFakePlayerName

Fake players spawned with `/player <name> spawn` get the suffix `_<team>` and are added to a scoreboard team named `<team>` with a bold dark green `[<team>] ` prefix, so they are easy to tell apart in tab and chat. Changing the rule re-applies the team within about a second; `false` turns the feature off and removes the team the addon created.

This rule takes a team name, not a switch: `true` and `1` are rejected with an error, use `false` to disable it or a name such as `bot`.

- Type: `String`
- Default: `false`
- Options: `false`, `bot`, `fake_player` (any team name is accepted)
- Categories: `dan`

```text
/carpet fancyFakePlayerName bot
/player Steve spawn      # creates Steve_bot in team bot
```

Ported from [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) (`fancyFakePlayerName`).


## usefulgoldencarrot

- Type: `String`
- Default: `false`
- Options: `false`, `true`, `ultra`
- Categories: `dan`

```text
/carpet usefulgoldencarrot true    # golden apple effects + cures zombie villagers
/carpet usefulgoldencarrot ultra   # enchanted golden apple effects + still cures
```

- `false` — vanilla golden carrot.
- `true` — eat at full hunger; adds Regeneration II 5s and Absorption I 120s; right-click a weakened zombie villager to cure it (consumes one carrot).
- `ultra` — eat at full hunger; adds Regeneration II 20s, Absorption IV 120s, Resistance I 300s and Fire Resistance 300s; still cures zombie villagers.

The rule is evaluated at runtime, so switching it in game works immediately. Server-side installation is enough; install the same jar on the client for the eating animation.

## enhancedWorldEater

Blocks that vanilla makes explosion-proof report a different blast resistance, so a normal TNT blast can destroy them.

Vanilla treats a block as explosion-proof once its blast resistance reaches 17. That covers obsidian, crying obsidian, ancient debris, a netherite block, reinforced deepslate, an enchanting table, a respawn anchor and an ender chest (all 1200), plus a few blocks in the 17-100 range. With the rule on, every one of those reports the configured value instead, and since 0 makes a block break outright from the blast itself, `0` reproduces a "TNT destroys everything" world unless the block is exempt.

Bedrock, the three anvils, the end portal frame, the end portal and the end gateway are always exempt: losing them would break the world or the way back. Blocks below the threshold are never touched, so the rule cannot make an easy block harder to blow up either.

Only `Block#getExplosionResistance` is hooked. Blocks that override that method with their own implementation (vanilla stairs, fluids) are not affected; in vanilla every such block is already below the threshold, so nothing observable is missed.

- Type: `Double`
- Default: `-1`
- Options: `-1`, or any value from `0` to `16`
- Categories: `dan`

```text
/carpet enhancedWorldEater 0.5   # obsidian, ancient debris, ... break like stone-ish blocks
/carpet enhancedWorldEater 0     # the blast destroys them outright (bedrock and portals still safe)
/carpet enhancedWorldEater -1    # back to vanilla
```

Values above 16 are rejected: they would raise the resistance of the blocks at the low end of the affected range, which is the opposite of what the rule is for.

The value is read on every explosion, so switching it in game works immediately.

Ported from [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) (`enhancedWorldEater`, removed from AMS master).

## leashbreakLength

The distance, in blocks, at which a lead snaps. `0` means the lead never snaps at all.

Vanilla `Leashable#tickLeash` compares the distance between the leashed entity and its holder with
`Leashable#leashSnapDistance()` (12 by default); once the distance is larger it plays `LEAD_BREAK`
and runs `leashTooFarBehaviour()`, which drops the lead. The 6-block elastic pull
(`leashElasticDistance()`) is a separate threshold and is not touched by this rule. The same snap
distance is also read by `Leashable#canHaveALeashAttachedTo`, so with `0` a lead can be attached at
any distance instead of only within 12 blocks.

Positive values replace the vanilla 12-block snap distance; `0` is mapped to `Double.MAX_VALUE`, so
the lead survives any distance rather than merely postponing the snap. Negative values are
rejected. The value is read on every tick, so `/carpet leashbreakLength ...` takes effect
immediately and no restart is needed. Server-side installation is enough.

- Type: `Integer`
- Default: `12` (vanilla)
- Options: `0`, `6`, `12`, `16`, `32`, or any other non-negative integer
- Categories: `dan`

```text
/carpet leashbreakLength 0     # the lead never snaps
/carpet leashbreakLength 40    # snaps once the entity is more than 40 blocks away
/carpet leashbreakLength 12    # back to vanilla
```

## leashableFirework

Keeps leads attached when a firework rocket is used while gliding.

Vanilla `FireworkRocketItem#use` calls `Entity#dropAllLeashConnections` as soon as the player is fall-flying, i.e. exactly when the rocket is about to boost a glide. That helper drops the leads the player holds *and* the lead the player itself is tied to, so firing a rocket mid-flight snaps every lead in play and plays the `LEAD_BREAK` sound.

With this rule on, the call is replaced by a plain `false`, which the caller reads as "nothing was dropped": the rocket still spawns and boosts the player, the leads stay tied, and no break sound is played.

Only that one call is touched. Leads still break normally from distance (see [`leashbreakLength`](#leashbreaklength)), from shears, from a mob that breaks its own lead, and so on.

- Type: `Boolean`
- Default: `false`
- Categories: `dan`

```text
/carpet leashableFirework true    # keep the leads while elytra-flying
/carpet leashableFirework false   # vanilla
```

The rule is read when the rocket is used, so switching it in game works immediately. Server-side installation is enough.

## portalSpawningNoPlayerCheck

Vanilla nether portals roll a zombified piglin spawn in `NetherPortalBlock#randomTick`, and the last of its five conditions is `level.anyPlayerCloseEnoughForSpawning(pos)`. That check has two levels: `DistanceManager#hasPlayersNearby` uses the per-chunk natural-spawn counter (true within 5 chunks, false beyond 8, precise check in between), and `ChunkMap#playerIsCloseEnoughForSpawning` then requires a non-spectator player within 128 blocks horizontally of the chunk centre. Y, line of sight and block cover are ignored.

With this rule on, that one condition is treated as satisfied. The other four conditions, the walk down to the portal bottom, `isValidSpawn` and the space check above stay exactly as they are, so the rule never creates a piglin in a spot vanilla would reject.

**The rule does not load chunks and does not make portals tick.** "No nearby player" also means no `PLAYER_SIMULATION` ticket and no natural-spawn counter updates: a portal in an unloaded chunk, or in a chunk that is loaded but not entity-ticking, still never spawns anything. Load the area with `/forceload` or a portal ticket when you want the rule to matter.

- Type: `Boolean`
- Default: `false`
- Categories: `dan`

```text
/carpet portalSpawningNoPlayerCheck false   # vanilla: a player within 128 blocks is required
/carpet portalSpawningNoPlayerCheck true    # loaded + random-ticked is enough to try
```

The rule is read on every random tick, so switching it in game works immediately. Server-side installation is enough.

## mergePearl

Vanilla ticks every ender pearl separately: each one runs its own gravity, drag, block raycast, entity raycast, chunk-ticket refresh and block effects. This rule is a speed threshold in blocks per tick: pearls in the same dimension whose position and motion are **bit-identical** and whose motion length is at least the threshold are merged into one real `ThrownEnderpearl`; that single entity does the flight work, and the merged owners are kept aside.

- `-1` (default) never merges. `0` merges at any speed, including pearls that stand still. A positive value merges only pearls moving at least that fast (inclusive). Raising the value only filters which pearls may merge; it never loosens the exact comparison, and pearls already merged keep their owner lists.
- Merging is exact. Position and motion are compared with `Double.doubleToLongBits`, with no epsilon or distance tolerance. Ordinary gameplay pearls effectively never merge; only pearl cannons, cached pearls and weak-load setups produce identical copies.
- The list keeps duplicates. A pearl from A, one from B and another from A merge into three logical members, and two already merged groups merge again by appending both lists.
- Flight never walks the list. Only the representative pearl is registered with a player (for the vanilla ender-pearl chunk ticket); the list is touched only when merging, when the pearl hits, when an owner dies or logs out, and when the entity is saved or loaded.
- On a valid hit the vanilla teleport is replayed once per list entry: same `oldPosition()` destination, same `TeleportTransition`, fall-distance reset, impulse-context reset, per-pearl 5% endermite roll, per-pearl `hurtServer(..., 5.0F)` and portal-cooldown handling. The pearl is removed only after every member was processed, and one invalid owner does not block the others.
- Merged pearls live only in the world save. Their owner list is written into the entity NBT as `CarpetDanMergedOwners`; they are deliberately kept out of playerdata and out of the logout removal, so restarting the server never spawns a duplicate copy.
- If the representative dies, its entry is removed; if it goes offline, the representative is re-picked from the owners that are still online. The pearl itself is never removed just because one member left.

Known difference from vanilla: all owners share the representative pearl's single raycast result, and `EntityTickList` order can make a merged pearl react to a frozen TNT or a minecart slightly differently than separate pearls would.

- Type: `Double` (blocks per tick)
- Default: `-1.0`
- Categories: `dan`

```text
/carpet mergePearl -1    # never merge (default)
/carpet mergePearl 0     # merge at any speed, including stationary pearls
/carpet mergePearl 2.0   # only pearls moving at 2 blocks/tick or faster
```

The value is read when a pearl is indexed, so switching it in game works immediately. Setting it back to `-1` stops new merges but keeps already merged pearls alive: they keep their owner list and still teleport every owner. Negative values other than `-1` are rejected. Server-side installation is enough.

## OldXpFarm

In 1.21.1 an angry zombified piglin refreshed its `lastHurtByPlayerTime` to the current tick on every AI step, so a piglin that had been angered counted as player-killed even when it later died to a non-player source. 26.3 removed that assignment, while `LivingEntity#dropExperience` still requires player credit (`lastHurtByPlayerMemoryTime > 0`) or an always-experience-dropping entity. This rule restores the 1.21.1 assignment: while the piglin is angry, `lastHurtByPlayerMemoryTime` is refreshed to `tickCount`; a non-player kill then drops the normal experience (5 XP for an adult with no equipment). The same memory is also what the loot-table `playerKilled` test reads in 26.3, so the 1.21.1 loot-table side effect is kept as well.

The rule also disables the random zombie-family leader roll. In vanilla 26.3, `Zombie#handleAttributes` can promote a zombie-family mob to a leader with `random.nextFloat() < difficultyModifier * 0.05`, giving it `+0.5` to `+0.75` spawn reinforcement chance and multiplying its max health (2–5x). With the rule on, that roll is forced to fail, so no new leader is created. Existing leaders are unchanged.

- Type: `Boolean`
- Default: `false`
- Categories: `dan`

```text
/carpet OldXpFarm false   # vanilla 26.3: angry piglins need player credit; leaders can spawn
/carpet OldXpFarm true    # 1.21.1 angry-piglin XP; no new zombie leaders
```

The rule is read while the AI step runs and while attributes are initialized, so changing it in game affects new AI ticks and newly spawned mobs immediately. Server-side installation is enough.
