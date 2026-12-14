# Carpet Dan Addition

A Carpet addon for Minecraft 26.3+. All rules are in the `dan` category.

English | [简体中文](README_zh.md)

## Requirements

- Minecraft 26.3
- Fabric Loader 0.19.5 or newer
- Fabric Carpet 26.3 or newer
- Java 25

## Documentation

See the [Wiki](wiki/Rules.md) for the full rule list, metadata and examples.

| Rule | Summary |
| --- | --- |
| [TNTchunkloading](wiki/Rules.md#tntchunkloading) | Keeps fast-moving primed TNT chunk-loaded. |
| [fishingTreasureNoOpenWater](wiki/Rules.md#fishingtreasurenoopenwater) | Removes the open water requirement for fishing treasure, or makes fishing treasure-only. |
| [hoebedrockbreaking](wiki/Rules.md#hoebedrockbreaking) | Lets a hoe break bedrock. |
| [crispydeepslate](wiki/Rules.md#crispydeepslate) | Mines deepslate at stone speed. |
| [TNTdrag](wiki/Rules.md#tntdrag) | Chooses the air drag precision applied to primed TNT. |
| [mergeTNTdebug](wiki/Rules.md#mergetntdebug) | Adds `/mergeTNT` for spawning TNT with a chosen explosion count. |
| [summoncount](wiki/Rules.md#summoncount) | Adds an optional `<count>` to vanilla `/summon`. |
| [botnoclip](wiki/Rules.md#botnoclip) | Stops entities from pushing Carpet fake players. |
| [botToolSwap](wiki/Rules.md#bottoolswap) | Makes fake players switch to better tools and replace worn ones. |
| [botmemo](wiki/Rules.md#botmemo) | Adds `/botmemo` to save and restore fake player state. |
| [botChineseName](wiki/Rules.md#botchinesename) | Allows quoted Unicode names in `/player`. |
| [deathchest](wiki/Rules.md#deathchest) | Stores a dead player's items in chests at the death spot. |
| [leashableVillagers](wiki/Rules.md#leashablevillagers) | Lets villagers and wandering traders be leashed. |
| [villagerneverstoptrading](wiki/Rules.md#villagerneverstoptrading) | Freezes trade uses so offers never lock. |
| [noBatSpawning](wiki/Rules.md#nobatspawning) | Stops natural bat spawning. |
| [noAquaticSpawning](wiki/Rules.md#noaquaticspawning) | Stops natural aquatic mob spawning. |
| [easyMaxLevelBeacon](wiki/Rules.md#easymaxlevelbeacon) | One base block is enough for a level 4 beacon. |
| [fancyFakePlayerName](wiki/Rules.md#fancyfakeplayername) | Gives fake players a team suffix and a coloured team prefix. |
| [usefulgoldencarrot](wiki/Rules.md#usefulgoldencarrot) | Eat golden carrots at full hunger for golden-apple effects; cures zombie villagers. |
| [enhancedWorldEater](wiki/Rules.md#enhancedworldeater) | Lowers the blast resistance of explosion-proof blocks so normal TNT breaks them. |
| [leashbreakLength](wiki/Rules.md#leashbreaklength) | Sets the distance at which a lead breaks; `0` never breaks. |
| [leashableFirework](wiki/Rules.md#leashablefirework) | Keeps leads attached when a firework rocket is used while gliding. |
| [portalSpawningNoPlayerCheck](wiki/Rules.md#portalspawningnoplayercheck) | Portals can try to spawn zombified piglins with no nearby player; the chunk still has to be loaded and random-ticked. |
| [mergePearl](wiki/Rules.md#mergepearl) | Merges ender pearls with identical position and motion when their speed is at least n blocks/tick: one tick and one raycast, every stored owner still teleported. -1 never merges, 0 merges any speed. |
| [OldXpFarm](wiki/Rules.md#oldxpfarm) | Restores 1.21.1 angry zombified piglin XP behavior (non-player kills drop XP) and disables zombie leader bonuses. |

## License

MIT

Some rules are behaviour ports of [Carpet AMS Addition](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) (LGPL-3.0 upstream). The implementations in this project are new code for 26.3; credit is noted in each rule section.
