# Carpet Dan Addition

A Carpet addon for Minecraft 26.3. All rules are in the `dan` category.

English | [简体中文](README_zh.md)

## Requirements

- Minecraft 26.3 (`>=26.3 <26.4`)
- Fabric Loader 0.20.1 or newer (built against 0.20.1; minimum declared `>=0.20.1`)
- Fabric Carpet 26.3 (`>=26.3 <26.4`; built against v26.3)
- Java 25

The rules run on the server and are controlled with `/carpet`. A client-side copy is optional; no feature requires a custom client packet or a client-side rule change.

## Documentation

See the [Wiki](wiki/Rules.md) for the full rule list, metadata, limitations and examples.

| Rule | Summary |
| --- | --- |
| [optimizedOutOfBoundsBlockRaycast](wiki/Rules.md#optimizedoutofboundsblockraycast) | Skip out-of-height cells in server block collision rays while retaining full entity checks. |
| [TNTchunkloading](wiki/Rules.md#tntchunkloading) | Keeps fast-moving primed TNT chunk-loaded based on its combined horizontal speed. |
| [fishingTreasureNoOpenWater](wiki/Rules.md#fishingtreasurenoopenwater) | Relaxes the open-water condition for fishing treasure, or makes fishing treasure-only. |
| [hoebedrockbreaking](wiki/Rules.md#hoebedrockbreaking) | Lets a hoe break bedrock, with normal tool durability and no drop. |
| [hoeObsidianToBedrock](wiki/Rules.md#hoeobsidiantobedrock) | Right-click regular obsidian with a hoe to turn it into bedrock. |
| [crispydeepslate](wiki/Rules.md#crispydeepslate) | Mines deepslate at stone speed without touching deepslate ores. |
| [TNTdrag](wiki/Rules.md#tntdrag) | Chooses the air drag literal applied by primed TNT. |
| [mergeTNTdebug](wiki/Rules.md#mergetntdebug) | Adds `/mergeTNT` for spawning TNT with a chosen explosion count. |
| [summoncount](wiki/Rules.md#summoncount) | Adds an optional `<count>` to vanilla `/summon`. |
| [botnoclip](wiki/Rules.md#botnoclip) | Cancels push between players and fake players in both directions. |
| [botToolSwap](wiki/Rules.md#bottoolswap) | Lets fake players swap tools on pickup and before tools break. |
| [botmemo](wiki/Rules.md#botmemo) | Adds `/botmemo` to save, overwrite, restore and remove fake player memos per world. |
| [botSign](wiki/Rules.md#botsign) | Power a sign to spawn a fake player or restore a memo. Cut power to disconnect that bot. |
| [botChineseName](wiki/Rules.md#botchinesename) | Allows quoted Unicode names when creating fake players, without blocking management of existing bots. |
| [deathchest](wiki/Rules.md#deathchest) | Stores a dead player's items in chests at the death spot, with a safe-drop fallback. |
| [leashableVillagers](wiki/Rules.md#leashablevillagers) | Lets villagers and wandering traders be leashed and pulled. |
| [villagerneverstoptrading](wiki/Rules.md#villagerneverstoptrading) | Freezes trade uses and demand so offers never lock. |
| [noBatSpawning](wiki/Rules.md#nobatspawning) | Stops natural `AMBIENT` spawning, including bats, without changing spawn rates. |
| [noAquaticSpawning](wiki/Rules.md#noaquaticspawning) | Stops natural aquatic spawning for four categories, without changing spawn rates. |
| [easyMaxLevelBeacon](wiki/Rules.md#easymaxlevelbeacon) | A single base block directly under the beacon counts as a level 4 base. |
| [beaconEffectDuration](wiki/Rules.md#beaconeffectduration) | Set the duration of both beacon powers in seconds per pulse. |
| [fancyFakePlayerName](wiki/Rules.md#fancyfakeplayername) | Gives fake players a team suffix and a coloured team prefix. |
| [usefulgoldencarrot](wiki/Rules.md#usefulgoldencarrot) | Eats golden carrots at full hunger for golden-apple effects and cures zombie villagers. |
| [enhancedWorldEater](wiki/Rules.md#enhancedworldeater) | Lowers the blast resistance of selected high-resistance blocks for TNT explosions. |
| [leashbreakLength](wiki/Rules.md#leashbreaklength) | Sets the lead snap distance; `12` passes through the entity's original distance and `0` only removes distance breaking. |
| [enchantedEnchantment](wiki/Rules.md#enchantedenchantment) | Combine the three sword damage enchantments, all four Protection variants or Infinity and Mending. Anvils accept costs of 40 levels or more. |
| [leashableFirework](wiki/Rules.md#leashablefirework) | Keeps leads attached when a firework is used while gliding; normal lead breaks still apply. |
| [portalSpawningNoPlayerCheck](wiki/Rules.md#portalspawningnoplayercheck) | Removes the nearby-player check from portal spawning, keeping the vanilla random tick and loaded-chunk requirements. |
| [mergePearl](wiki/Rules.md#mergepearl) | Merges ender pearls with identical position, motion and collision state when their speed is at least n blocks/tick. |
| [OldXpFarm](wiki/Rules.md#oldxpfarm) | Restores legacy angry zombified piglin XP behaviour, disables zombie leader bonuses and replaces default golden spears with golden swords on spawning zombified piglins. |
| [carefulBreak](wiki/Rules.md#carefulbreak) | Collect drops directly while sneaking and mining. Excess items drop at the block. |
| [commandCameraMode](wiki/Rules.md#commandcameramode) | Toggle spectator camera with `/cam` and return to your original position and game mode. |
| [commandStats](wiki/Rules.md#commandstats) | Show a live personal overview and rotating mining, placement and mob kill rankings with `/stats`. |

## License

MIT

Some rules are behaviour ports of [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) (LGPL-3.0 upstream): `easyMaxLevelBeacon`, `fancyFakePlayerName` and the removed `enhancedWorldEater` concept. The implementations in this project are new code for 26.3; credit is noted in each rule section.
