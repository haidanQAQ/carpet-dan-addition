# Rules

English | [简体中文](Rules_zh.md)

All rules belong to the `dan` category and are changed with `/carpet <rule> <value>`. Use `/carpet list dan` to list them. Rule changes apply immediately unless a section says otherwise. Some features are client-prediction limited; the server remains authoritative, and this mod does not add a custom synchronization protocol.

## optimizedOutOfBoundsBlockRaycast

Skips empty cells outside the current dimension's build height during server-side block collision rays (`COLLIDER`). For example, a pearl flying entirely above the ceiling can miss blocks in constant time. A crossing ray still visits the in-range cells in the original grid order, using the original endpoints for shape and fluid tests. Endpoint extension can bring a ray back into range. Rays with both endpoints inside, unusual numeric inputs and unsupported contexts use the existing implementation.

This does not shorten movement or entity searches. World border checks, pearl tickets and hits on tracked, non-ticking TNT are preserved. Lithium is optional. Its 0.26.6 raycast can stay enabled. If another implementation removes the traversal call, this optimization does not apply. REMS `projectileRaycastLength` can shorten a ray and `noSensationPearlLoad` can bypass high-altitude entity checks. Leave both disabled for vanilla interception behaviour. This rule does not undo their effects.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`, `optimization`

```text
/carpet optimizedOutOfBoundsBlockRaycast true
```

## TNTchunkloading

While a primed TNT is alive, the horizontal speed of its motion vector is checked every tick. When `sqrt(vx² + vz²)` is strictly greater than the threshold (in blocks per tick), an 80 game-tick chunk ticket is added to the chunk currently containing the TNT. The ticket has the same flags as an ender pearl ticket and covers a radius of 2 chunks. It is issued for the current chunk only; next-tick movement is not predicted. Vertical motion does not count. `false` disables the rule; `0` loads every ticking TNT with non-zero horizontal speed. Values are non-negative finite numbers.

- Type: `String`
- Default: `false`
- Options: `false` or any non-negative number (`0`, `0.5`, `1.0`, `2.0`, `5.0`)
- Categories: `dan`

```text
/carpet TNTchunkloading 0.5
```

## fishingTreasureNoOpenWater

`false` keeps vanilla fishing. `true` removes the open-water requirement for the treasure pool only during the loot roll of a vanilla fishing hook: the normal fishing table is still used with its fish/junk/treasure pools and luck weights (base weights 85/10/5), so treasure still competes with fish and junk. Other predicates, explicit `in_open_water=false` conditions, non-fishing-hook entities and progress/data-pack conditions are left alone. `imba` uses the treasure table instead of the normal fishing table, so only treasure can be produced. These changes do not replace the whole fishing system.

- Type: `String`
- Default: `false`
- Options: `false`, `true`, `imba`
- Categories: `dan`

```text
/carpet fishingTreasureNoOpenWater true
```

## hoeObsidianToBedrock

Enable with `/carpet hoeObsidianToBedrock true`. Use a hoe on any face of regular obsidian to turn it into bedrock in place, without drops. Crying obsidian is unaffected. A successful conversion costs one durability in survival, subject to Unbreaking. Creative mode costs no durability. If a shield takes priority, sneak to use the hoe.

The change persists when the rule is disabled. Enable `hoebedrockbreaking` separately to mine bedrock with a hoe.

- Type: `Boolean`
- Default: `false`
- Categories: `dan`

## hoebedrockbreaking

With this rule and Tweakeroo's `tweakToolSwitch` enabled on the client, tool selection treats bedrock like a hay bale. Tweakeroo's slot and durability settings still apply.

A hoe held in the main hand can break bedrock. Breaking grants no drop (not even with Silk Touch) and uses the normal tool mining rules for durability and statistics. Progress is calculated as though a hoe were mining stone: player destroy speed against the hay-block reference divided by 1.5 hardness and the correct-tool divisor; Efficiency, Haste and player attributes are included. A diamond hoe with Efficiency V and Haste II can break one bedrock per tick. The server remains authoritative; an unmodified vanilla client does not gain instant-mining prediction and must wait for server confirmation.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## crispydeepslate

Only the `minecraft:deepslate` block uses hardness 1.5 instead of 3.0 for block-breaking progress. The correct-tool divisor (30) or incorrect-tool divisor (100) and the player's destroy speed are still applied; deepslate ores, other blocks and block drops are unchanged.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## TNTdrag

Controls the air drag literal used by `PrimedTnt.tick()`. `float` keeps the vanilla float `0.98F` widened to double. `doublefloat` changes only the exact widened value `0.98F` to the double literal `0.98D`; if another mod has already replaced the value, it is left untouched. The two options are not claims about which Minecraft version used which literal.

- Type: `String`
- Default: `float`
- Options: `float`, `doublefloat`
- Categories: `dan`

## mergeTNTdebug

Enables `/mergeTNT <pos> [n] [m]`, which spawns one primed TNT carrying `n` TNT-equivalent explosions. `pos` is a vanilla three-part coordinate using absolute, relative (`~`) or local (`^`) coordinates; integer X/Z values are not rounded or centered because `Vec3Argument.vec3(false)` is used. `n` is a positive integer, defaults to 1, and has no extra business limit beyond the integer range. `m` is the fuse in ticks and defaults to 80 (allowed integer range 0..32767). The command requires gamemaster permission and is always registered; the rule is checked when the command executes. The TNT starts with zero velocity and `n` is stored in memory only, so merging it into another TNT discards the count. When the entity explodes, `n-1` extra explosions plus the final explosion run synchronously at that position, which may cause a definite lag spike. If `tntExplodes` is false, no extra explosion is performed. A fuse of 0 does not explode during command execution; the entity still needs a tick.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

```text
/carpet mergeTNTdebug true
/mergeTNT ~ ~1 ~ 5 80
```

## summoncount

Adds an optional positive integer `<count>` to vanilla `/summon` on both branches: `/summon <entity> <pos> [nbt] <count>`. The command keeps the vanilla permission check and is always registered; the rule is checked at execution and the command fails when disabled. Top-level and nested `Passengers` entity `UUID` tags are removed before spawning, while owner fields, references and unrelated NBT are preserved. Each entity is created separately; on the first failure, creation stops, already-created entities remain, and the command reports how many were spawned.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## botnoclip

When enabled, `Entity.push` is cancelled whenever both entities are players and at least one is a Carpet fake player. Player↔fake-player and fake-player↔fake-player pushing are cancelled in both directions. Non-player entities can still push fake players, and normal collision/crowding remains; this rule does not change collision shapes, statistics or client movement prediction.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## botToolSwap

Two behaviours apply to Carpet fake players on the server:

- **Pickup:** when a fake player picks up a tool, it is compared with the selected tool of the same type. Mending always wins over no Mending; otherwise the enchantment score is summed (each curse level −10, other levels +1). On equal scores, the greater maximum durability wins. If the picked-up tool is better, it is swapped into the selected slot and the old tool is placed in the source slot.
- **Durability:** before a used tool reaches 10% remaining durability or breaks, the bot scans normal inventory and hotbar slots 0–35 (never the offhand or equipment slots) for the same item with the most remaining durability. A replacement is used only if the old tool is broken or the candidate has at least one durability point more than the old remaining durability plus 10% of max durability. Vanilla use/attack cleanup runs first; conversion results (such as a carrot on a stick turning into a fishing rod) and the offhand are never overwritten. The rule off-state takes the vanilla path without copying stacks.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## botSign

Write one command starting with `/` on either side of a normal or hanging sign. Powering it attempts one spawn. Removing power disconnects only the bot it created, just like `/player <name> kill`. The front takes priority if both sides start with a supported command prefix.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`, `command`

Blank lines are ignored. Line breaks insert a space. End a line with `\` to join a split word without a space. The second example reads `/botmemo FarmBot run`. Quote Unicode names with double quotes.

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

- On signs, `/player <name> spawn` defaults to survival even with coordinates. An explicit mode such as `spawn in creative` overrides this default. Relative coordinates use the sign center. Manual commands and saved memo modes are unchanged.
- `/botmemo <name> run` requires `botmemo` and a saved memo. Online players are never claimed or restored. Cycle power after a manual disconnect.
- Power is sampled each tick. Very short pulses can be missed. Breaking the sign, changing its command, unloading its chunk or disabling the rule releases its bot. A loaded powered sign tries again after reload. Signs add no chunk tickets.
- **Trusted worlds only.** Anyone who can write signs can use the sign's permissions to spawn bots or run existing memos. Only the two command forms above are allowed.

```text
/carpet botSign true
```

## botmemo

`/botmemo <name> save` overwrites an existing memo. `/botmemo <name> run` restores a saved memo. `/botmemo <name> remove` removes only the current world’s memo. It works offline and leaves online bots connected. All three commands require the rule to be enabled. A memo stores position, rotation, game mode, selected slot and fake-player action (including continuous use actions) in the current world's `data/carpet-dan-addition/botmemo.json`. `run` restores an online bot, spawns an offline one when possible, and re-applies actions after the fake player has finished its initial creation (2 ticks later). With the rule disabled, all subcommands are unavailable. With the rule enabled, `/botmemo migrate` can still migrate the legacy file. Legacy files are read from `config/carpet-dan-addition/botmemo.json`; migration resolves duplicate names by preferring the current world's own records, then unresolved or conflicting records are reported instead of silently overwriting. Writes are persisted through a temporary file and failed saves are reported. Unsaved or unflushed state may be lost; the file is per-world, not global.

- Type: `Boolean`
- Default: `true`
- Options: `true`, `false`
- Categories: `dan`

## botChineseName

Allows quoted Unicode (for example Chinese) names when a fake player is created. The world/player argument uses Brigadier string parsing, so names containing spaces or escapes can be quoted. Quoted and unquoted Unicode names are accepted when enabled; when disabled, creation through `/player` and `/botmemo` spawn is rejected, but managing, teleporting, dropping, killing or reconnecting an already existing Chinese-named fake player still works. Name completion quotes only the player-name argument of `/player` and `/botmemo`; no command-wide rewriting of quoting, NBT, coordinates, selectors or third-party command arguments is performed. The client does not require the mod; there is no custom name synchronization packet.

- Type: `Boolean`
- Default: `true`
- Options: `true`, `false`
- Categories: `dan`

## deathchest

When a real player dies, a real chest is created at the death position and as much of the inventory as possible is stored in it. Up to 27 stacks use one chest; 28–54 stacks use two chests stacked vertically. A height limit is respected and a nearby loaded-column fallback is searched. If no place can be found or storage partially fails, remaining items are safely dropped instead of being deleted; hazardous or unsupported spots are avoided. Cursed items follow vanilla handling. The chest is an ordinary inventory chest with no owner, protection, lock or persistence guarantee. Items may be edited by other players and the rule does not promise absolute item safety in every failure case.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## leashableVillagers

Villagers and wandering traders can be leashed and pulled like other leashable mobs. The vanilla cooldown only exists outside interaction with those mobs, so their trade, zombie-curing and related interactions retain priority when appropriate. Normal lead release, cutting, death and other vanilla removal paths still work.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## villagerneverstoptrading

While enabled, merchant offers freeze their used count and demand: `increaseUses`, `updateDemand`, `resetUses` and `setToOutOfStock` are cancelled, and `isOutOfStock`/`needsRestock` report false. This prevents restock and daily demand catch-up from changing locked offers while the rule is on. Reputation, Hero of the Village, trade XP, leveling, prices, wandering traders and other merchant mechanics remain independent. On the network path, the client copies are encoded as zero uses and `Integer.MAX_VALUE` max uses so the vanilla client does not exhaust its local copy; the persistent offer data is never rewritten. Turning the rule off restores vanilla stock, restock and demand behaviour; existing offers may already meet the vanilla exhaustion condition and become exhausted/restock normally.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## noBatSpawning

Natural spawning of the `AMBIENT` category (bats and any future/modded ambient category entries) is blocked in `NaturalSpawner.spawnCategoryForChunk`. The rule does not rewrite spawn-rate tables, Carpet's spawn rates or spawn tries, so Carpet multipliers still work for other categories. Spawn eggs, spawners, commands, existing entities and other categories are unaffected.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## noAquaticSpawning

Blocks natural spawning for the four actual categories `WATER_CREATURE` (dolphin, squid, nautilus), `WATER_AMBIENT` (cod, salmon, pufferfish, tropical fish), `UNDERGROUND_WATER_CREATURE` (glow squid) and `AXOLOTLS` (axolotl). It uses the same independent natural-spawn gate as `noBatSpawning`, leaves spawn-rate tables and Carpet multipliers untouched, and does not affect spawn eggs, spawners, commands or existing entities.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## beaconEffectDuration

Use `-1` for vanilla durations (11, 13, 15 or 17 seconds). A positive value sets seconds per pulse for primary, upgraded primary and secondary powers. Works with `easyMaxLevelBeacon`.

Beacons still pulse every 80 ticks (four seconds at normal speed). With `60`, leaving the area usually gives 56–60 seconds of remaining time. Values below four can leave gaps. Changes apply on the next pulse and do not shorten existing effects of the same strength.

- Type: `Integer`
- Default: `-1`
- Options: `-1`, `1`–`107374182`
- Categories: `dan`

```text
/carpet beaconEffectDuration 60
```

## easyMaxLevelBeacon

If a beacon-base block is directly below the beacon and the rule is on, the beacon reports pyramid level 4 and can run its maximum-level effects with a single base block. The normal beacon update period (80 game ticks) is kept; level 4 grants 340 ticks by default unless `beaconEffectDuration` overrides it, so turning the rule off does not instantly remove an already granted effect and does not retroactively extend sky/obstruction conditions. Sky access, obstruction, block updates and client beam/effect prediction still follow vanilla/server rules. Ported from [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) (`easyMaxLevelBeacon`).

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## fancyFakePlayerName

Contains the configured team name (the rule value; a blank or `false` value disables the rule). When enabled, fake players are given a team name suffix `<name>_<team>` and a coloured `[team]` prefix. The final name is validated before creation; the team suffix is included in length limits, and blank names, invalid Unicode, `true`/`1` and invalid team values are rejected by the validator/command. Existing fake-player names are not renamed. Ownership of a team is tracked, and another player's/external party's team state is not deleted or overwritten by this rule; a foreign team with the same name is rejected with an error rather than stolen. Management ticks every 20 ticks and re-checks display name, prefix, suffix, friendly-fire, visibility, color, collision rule and member set.

Ported from [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) (`fancyFakePlayerName`).

- Type: `String`
- Default: `false`
- Options: `false` or a team name (not `true`/`1`)
- Categories: `dan`

## usefulgoldencarrot

`false` keeps vanilla. With the rule enabled, a golden carrot can be consumed even at full hunger (done only when the player is not a spectator). `true` applies the effects of the ordinary golden apple when consumed (Regeneration II for 5 s, Absorption I for 2 minutes); `ultra` applies the effects of an enchanted golden apple (Regeneration II for 20 s, Absorption IV for 2 minutes, Resistance I for 5 minutes, Fire Resistance I for 5 minutes). The same rule allows a golden carrot to cure a weakened zombie villager (consumes one carrot, starts conversion, respects weakness). It does not modify the static `Items.GOLDEN_CARROT` prototype; effects are applied only on the logical server. Vanilla client eating animation/prediction limitations remain; the server is authoritative.

- Type: `String`
- Default: `false`
- Options: `false`, `true`, `ultra`
- Categories: `dan`

## enhancedWorldEater

For explosions whose direct source entity is a primed TNT, selected high-blast-resistance blocks can have their resistance lowered. The rule value is `-1` (disabled) or `0`..`16` (the block resistance used when the conditions match); the mod threshold is 17, not a vanilla constant. Only blocks not in the exemption set (`bedrock`, anvils, end portal frame/end portal/end gateway, command blocks, barrier, structure block, jigsaw, light, test blocks) are changed. The original total explosion resistance must be at least 17 and the block must also be at least 17; fluid resistances (lava/water 100; vanilla reference values include stone 6.0 and ender chest 600), custom explosion damage calculators and non-TNT explosions are preserved. The effective resistance is max(configured value, fluid resistance). Exempt blocks and blocks below the threshold remain unchanged. Vanilla's sequential ray energy, resistance getters and subclass behavior (stairs may delegate to a base block) are still followed; the configured value 0 does not guarantee destruction in every setup and 0.5 is not "almost stone". Based on the removed [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) `enhancedWorldEater` concept; this is a fresh implementation for 26.3.

- Type: `Double`
- Default: `-1.0`
- Options: `-1.0` or `0.0`–`16.0`
- Categories: `dan`

## leashbreakLength

Sets the distance at which a lead snaps. `12` passes through the entity's original `leashSnapDistance()`: vanilla happy ghasts therefore keep their own 16-block distance and third-party overrides are preserved. A positive value replaces the snap distance with that value. `0` only removes normal distance-based snapping; intentional release, cutting, death, removal and invalidation still break the lead. The six-block elastic pull distance is not changed, and no long-range chunk search is added. Values are read each tick; negative values are rejected.

- Type: `Integer`
- Default: `12`
- Options: `0`, `6`, `12`, `16`, `32`
- Categories: `dan`

## legacyStackableShulkerBoxes

Requires Carpet's `stackableShulkerBoxes`. Carpet sets the limit (`true` means 64, or use 2–64). This rule alone does not enable stacking.

- Empty shulker boxes with matching color and components merge on the ground, leaving any excess in a separate stack. Filled boxes are excluded.
- Pickup preserves each dropped stack. Left-click picks up or places a whole stack, or swaps it with an identical box stack in an ordinary slot. Right-click places one in an empty slot without adding to occupied stacks. Shift + left-click moves the stack into a free slot.
- Hoppers collect dropped stacks intact. Transfers between containers move one box at a time into a separate slot. When no slot is available the box stays at the source.

Disabling this rule restores Carpet behavior. Install on both sides for consistent click prediction. Split oversized stacks before lowering or disabling Carpet's stack limit.

- Type: `Boolean`
- Default: `false`
- Options: `false`, `true`
- Categories: `dan`, `survival`, `feature`

```text
/carpet stackableShulkerBoxes true
/carpet legacyStackableShulkerBoxes true
```

## enhancedStonecutter

Each added conversion consumes one item and produces one item. It preserves components such as custom names and copper chest contents.

- **Waxed copper**: choose any of the three other oxidation stages within each of 15 waxed copper families. The item keeps its form and wax. Unwaxed copper is excluded.
- **Wood**: strip or restore 25 matching pairs of logs, wood, stems, hyphae and bamboo blocks. No changes between species or between logs and bark-covered wood.

Vanilla recipes remain available. Standard data pack recipes with matching input and output take priority. Vanilla recipe synchronization works without a client mod. Toggling the rule or running `/reload` while enabled closes open stonecutters and returns inputs using vanilla handling.

- Type: `Boolean`
- Default: `false`
- Options: `false`, `true`
- Categories: `dan`, `survival`, `feature`

```text
/carpet enhancedStonecutter true
```

## optimizedSpawning

Skip further natural spawn attempts for a mob category once it reaches the dimension cap during this tick.

Checks the current dimension’s global cap before each chunk attempt. It does not interrupt a pack already spawning or change Carpet spawn multipliers. Skipping attempts changes random number consumption.

- Type: `Boolean`
- Default: `false`
- Options: `false`, `true`
- Categories: `dan`, `optimization`

```text
/carpet optimizedSpawning true
```

Adapted from [Carpet IGNY Addition](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee658ac6c0e97bcfaead4f4484e0b174454c0).

## easyPlaceNoBlockUpdate

For protocol placements, simple suppresses neighbor and shape updates. true also suppresses onPlace, scheduled ticks and block events.

Start with `simple` to place a redstone block without immediately lighting a neighboring lamp. With `true`, sand can also stay suspended. Subsequent external updates still apply. Ordinary clicks are unmarked. Other tools using the same X marker can also trigger suppression. Install on both sides to mark propertyless blocks.

- Type: `String`
- Default: `false`
- Options: `false`, `simple`, `true`
- Categories: `dan`, `survival`, `feature`

```text
/carpet easyPlaceNoBlockUpdate simple
```

Adapted from [Carpet IGNY Addition](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee658ac6c0e97bcfaead4f4484e0b174454c0).

## easyPlaceNoBlockUpdateCondition

Apply easyPlaceNoBlockUpdate always, only while sneaking, or only while not sneaking (standing).

Only controls update suppression. The extended protocol is independent. `standing` checks that the player is not sneaking and does not require ground contact.

- Type: `String`
- Default: `always`
- Options: `always`, `sneaking`, `standing`
- Categories: `dan`, `survival`, `feature`

```text
/carpet easyPlaceNoBlockUpdateCondition sneaking
```

Adapted from [Carpet IGNY Addition](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee658ac6c0e97bcfaead4f4484e0b174454c0).

## betterEasyPlaceProtocol

Extend Litematica Easy Place state encoding for rails, pistons, hoppers and more. Install on both sides for encoding and decoding.

Enable Easy Place in Litematica on the client. Extra Z data complements the existing X encoding for repeater delay, rail shape, piston facing, disabled crafter slots and more. Stacked candles and snow consume materials per placement. No extra piston heads are created. The separate upstream waterlogging rule is not included. Servers do not require Litematica. Avoid combining protocols that use the same encoding.

- Type: `Boolean`
- Default: `false`
- Options: `false`, `true`
- Categories: `dan`, `client`, `survival`, `feature`

```text
/carpet betterEasyPlaceProtocol true
```

Adapted from [Carpet IGNY Addition](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee658ac6c0e97bcfaead4f4484e0b174454c0).

## enchantedEnchantment

One switch enables all four changes.

- Sharpness, Smite and Bane of Arthropods can coexist.
- Protection, Fire Protection, Projectile Protection and Blast Protection can coexist.
- A bow can have both Infinity and Mending in either order.
- Survival players can take anvil results costing 40 levels or more. They still need enough levels and pay the full cost on pickup. Rename-only work retains the vanilla 39-level discount cap.

Anvils, enchanting tables and `/enchant` share the compatibility check. Item eligibility, maximum enchantment levels and other conflicts such as Silk Touch with Fortune are unchanged. Disabling the rule leaves existing enchantments intact. Reinsert the inputs to refresh an open anvil after a rule change.

The server handles payment. Clients without this mod may still show “Too Expensive!”. Clients with the mod and rule enabled show the actual cost.

Inspired by Carpet-Org-Addition's `damageEnchantmentCompatible` and `protectionEnchantmentCompatible`, Carpet-AMS-Addition's `superBow` and plusls-carpet-addition's `avoidAnvilTooExpensive`.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

```text
/carpet enchantedEnchantment true
```

## leashableFirework

When a player is gliding and uses a firework rocket while a lead is attached, the rocket-use path no longer drops the lead. Other removal paths—including normal over-distance snapping, cutting, riding, death and invalidation—still work. This rule does not disable `leashbreakLength` or replace the vanilla leash connection logic.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## portalSpawningNoPlayerCheck

Removes only the nearby-player check from nether portal spawning. The vanilla random-tick chance (`nextInt(2000) < difficultyId`) and loaded-chunk requirements still apply; a loaded portal is not guaranteed to tick. The vanilla path also needs an entity-tick level for the portal. Difficulty still changes the chance (Peaceful none; Easy 1/2000, Normal 2/2000, Hard 3/2000). Spawning with no nearby player and disappearance with no effective player in the dimension are separate vanilla behaviors; this rule does not add ender-pearl-style loading tickets or change loading/global distance management, and does not guarantee all zombie-piglin spawning conditions beyond the removed player check. If the server is paused while empty (`pause-when-empty-seconds`), portal random ticks do not run either. Note that `NETHER_PORTAL_SPAWNS_PIGLINS` is true in the overworld dimension type and absent in the Nether; test overworld portals.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## mergePearl

Merges thrown ender pearls only in the same dimension with bit-identical position and motion (exact comparison, no tolerance) and compatible collision state (no-gravity and in-water flags, `leftOwner`, portal cooldown, tick-based collision margin saturating at tickCount 8, and owner vehicle id). The speed threshold is the length of the per-tick motion vector in blocks per tick, inclusive: `-1` never merges, `0` merges any speed, a positive value merges only at or above that speed. A merged group runs one physics step and one raycast/tick; all still-valid distinct owners are teleported when the shared raycast reaches a hit, while duplicate/shared owners do not produce duplicate teleport targets. Members that are removed/dead or have their owner disconnect are handled by the owner snapshot; all-offline members are not guaranteed to teleport, and a full reconnect does not necessarily wake every old member. Flight/raycast behavior is shared, not guaranteed to be identical to running each pearl's vanilla physics separately; group maintenance may still traverse the member list while flying. When `-1` is set, existing groups continue their group maintenance and new merges stop. The rule does not change vanilla collision order or add a custom sync protocol; offline/save restrictions and duplicate-UUID semantics remain.

- Type: `Double`
- Default: `-1.0`
- Options: `-1.0` or any non-negative number (blocks/tick)
- Categories: `dan`

## commandStats

With Dan Addition installed on the client, the personal sidebar renders at 85% of its vanilla size. Other HUD elements keep their normal scale.

Enable with `/carpet commandStats true`, then run `/stats on`. Install locally for singleplayer or on the server for multiplayer. Vanilla clients can display the sidebar. Each real player sees only their own stats. Carpet bots are excluded.

- Type: `Boolean`
- Default: `false`
- Categories: `dan`, `command`

| Command | Action |
| --- | --- |
| `/stats`, `/stats on`, `/stats off` | Toggle, rebuild and open the overview, or hide and restore the vanilla sidebar |
| `/stats overview` | Lifetime mining, placements, bedrock, mob kills, deaths and play time, plus today's mining, placements, bedrock and time |
| `/stats mined`, `/stats placed`, `/stats killed` | Top 10 block or mob types and the total across all types. Player kills are excluded |
| `/stats name Not Vanilla SSP` | Set a title of up to 48 characters including spaces. Use `/stats name` alone to restore Scoreboard or 计分榜 |
| `/stats roll [gametick]` | Cycle through overview, mined, placed and killed. The interval is a positive integer, default 6000 ticks (5 minutes at 20 TPS). Also accepts `/states roll` |
| `/stats roll off` | Stop on the current page. Selecting a page manually also stops rotation |
| `/stats refresh` | Reload statistics and rebuild the visible sidebar while keeping the current page and rotation progress |

Title, visibility, rotation progress and daily counters are saved per player. Daily counters start when enabled and reset at midnight UTC+8. Hiding the panel keeps tracking active. Disabling the rule pauses it. Time is measured in game ticks. The private sidebar uses vanilla packets without adding objectives to the world.

Mining and kills use vanilla statistics. Bedrock mined with a hoe counts toward both bedrock and mining totals. Piston breaks do not count. Placements before enabling or while disabled are estimated from block item uses. While enabled, successful vanilla placement events are counted.

## commandCameraMode

Enable with `/carpet commandCameraMode true`. Run `/cam` to spectate, then run it again to return to the original dimension, position, rotation and game mode (survival, creative or adventure). The return point is stored in player data and survives reconnects.

- Type: `String`
- Default: `false`
- Options: `false` disables entry, `true` allows everyone, `ops` requires operator permissions, and `0` through `4` set the minimum permission level.
- Categories: `dan`, `command`

Players who entered with `/cam` can still exit after the rule is disabled or permission is revoked. Ordinary spectators cannot use it to switch modes. An external change to a non-spectator mode clears the return point. If the original dimension is unavailable, the return point is kept for a later retry.

Inspired by [EssentialAddons](https://github.com/Super-Santa/EssentialAddons/tree/26.3). This port uses `/cam`, always returns to the saved location and imposes no additional danger checks.

## carefulBreak

Enable with `/carpet carefulBreak true`. When you mine while sneaking, block drops go straight into your inventory. Anything that does not fit drops at the block. Mining while standing works as usual.

Tool requirements, Silk Touch, Fortune, XP and the block drops game rule still apply. Items spilled from ordinary chests are not collected. Inspired by [Carpet Addons](https://github.com/imt314/carpet-addons/tree/1.16.x/src/main/java/carpetaddons/mixins/carefulbreak).

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`

## OldXpFarm

When enabled, zombified piglins that would spawn with a golden spear receive a golden sword instead. Disabling the rule restores the vanilla 5% spear chance. Existing equipment and later pickups are unaffected.

Restores the legacy angry-zombified-piglin XP behavior: when an angry zombified piglin is killed, even a non-player kill grants XP via the old assignment path. It also disables the random zombie-leader bonuses (the leader's random enchant/equipment boost). Only the explicit rule-controlled behavior is changed; regular zombie/piglin loot, player-kill XP distinction between XP and item drops, and the rest of ZombifiedPiglin AI are kept. The memory `lastHurtByPlayerMemoryTime` is refreshed to avoid the 100-tick timeout while the rule is active; the rule does not fake a player attacker. When the rule is off, the memory ticks down in vanilla fashion. This is a 26.3 adaptation; old-version behavior is not guaranteed to match every historical snapshot.

- Type: `Boolean`
- Default: `false`
- Options: `true`, `false`
- Categories: `dan`
