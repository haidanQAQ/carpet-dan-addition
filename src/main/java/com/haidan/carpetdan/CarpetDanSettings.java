package com.haidan.carpetdan;

import carpet.api.settings.CarpetRule;
import carpet.api.settings.Rule;
import carpet.api.settings.Validator;
import net.minecraft.commands.CommandSourceStack;

public final class CarpetDanSettings {
    /** Carpet 决定空潜影盒堆叠上限，本规则只允许地面掉落物合并。 */
    @Rule(categories = {"dan", "survival", "feature"})
    public static boolean legacyStackableShulkerBoxes = false;

    /** 切石机：涂蜡铜同形态切换氧化阶段，木材同种同形态双向去皮。 */
    @Rule(categories = {"dan", "survival", "feature"})
    public static boolean enhancedStonecutter = false;

    @Rule(categories = {"dan", "optimization"})
    public static boolean optimizedSpawning = false;

    @Rule(categories = {"dan", "survival", "feature"}, options = {"false", "simple", "true"}, strict = true)
    public static String easyPlaceNoBlockUpdate = "false";

    @Rule(categories = {"dan", "survival", "feature"}, options = {"always", "sneaking", "standing"}, strict = true)
    public static String easyPlaceNoBlockUpdateCondition = "always";

    @Rule(categories = {"dan", "client", "survival", "feature"})
    public static boolean betterEasyPlaceProtocol = false;

    /** Allow selected enchantment pairs and anvil work costing 40 or more levels. */
    @Rule(categories = {"dan"})
    public static boolean enchantedEnchantment = false;

    public static boolean enchantedEnchantmentEnabled() {
        return enchantedEnchantment;
    }

    /** Skip out-of-height cells in server block collision rays, keeping the original hit tests. */
    @Rule(categories = {"dan", "optimization"})
    public static boolean optimizedOutOfBoundsBlockRaycast = false;

    /** Sneaking players collect their mining drops, with overflow left at the block. */
    @Rule(categories = {"dan"})
    public static boolean carefulBreak = false;

    /** Permission to enter /cam. An active camera can always return to its saved position. */
    @Rule(categories = {"dan", "command"}, options = {"false", "true", "ops", "0", "1", "2", "3", "4"}, strict = true)
    public static String commandCameraMode = "false";

    /** Personal sidebar and daily counters, excluding Carpet fake players. */
    @Rule(categories = {"dan", "command"})
    public static boolean commandStats = false;

    private CarpetDanSettings() {
    }

    /**
     * Cached threshold for {@code TNTchunkloading}. -1 means the rule is off. The validator only
     * validates; {@link #tntChunkLoadingThreshold()} owns the cache and re-parses only when the
     * rule string changes, so the TNT tick path never calls Double.parseDouble.
     */
    private static double tntChunkLoadingThreshold = -1.0D;
    private static String tntChunkLoadingLastSeen = null;

    /**
     * false  - off: no chunk-loading logic runs.
     * number - primed TNT whose combined horizontal speed sqrt(vx^2 + vz^2) is strictly greater
     *          than this many blocks/tick places an 80 gt loading ticket (ender-pearl equivalent)
     *          on its current chunk every tick. The next chunk is not predicted.
     *
     * <p>Any non-negative finite double is accepted, e.g. 0, 0.5, 1.25, 10. The listed options are
     * only for tab completion.</p>
     */
    @Rule(
            categories = {"dan"},
            options = {"false", "0.5", "1.0", "2.0"},
            strict = false,
            validators = TntChunkLoadingValidator.class)
    public static String TNTchunkloading = "false";

    public static final class TntChunkLoadingValidator extends Validator<String> {
        @Override
        public String validate(CommandSourceStack source, CarpetRule<String> currentRule, String newValue, String string) {
            if ("false".equalsIgnoreCase(newValue)) {
                return "false";
            }
            try {
                double value = Double.parseDouble(newValue);
                if (Double.isFinite(value) && value >= 0.0D) {
                    return newValue;
                }
            } catch (NumberFormatException ignored) {
            }
            return null;
        }

        @Override
        public String description() {
            return "Must be 'false' or a non-negative number";
        }
    }

    /**
     * Hot path used by the TNT mixin. A String reference comparison is enough: Carpet only replaces
     * the field when the rule actually changes, so this parses at most once per change.
     */
    public static double tntChunkLoadingThreshold() {
        String value = TNTchunkloading;
        if (value != tntChunkLoadingLastSeen) {
            tntChunkLoadingLastSeen = value;
            tntChunkLoadingThreshold = parseTntChunkLoadingThreshold(value);
        }
        return tntChunkLoadingThreshold;
    }

    /** Resets server-local caches when a new server starts. */
    public static void resetRuntimeCaches() {
        tntChunkLoadingLastSeen = null;
        tntChunkLoadingThreshold = -1.0D;
    }

    public static double parseTntChunkLoadingThreshold(String value) {
        if (value == null || "false".equalsIgnoreCase(value)) {
            return -1.0D;
        }
        try {
            double parsed = Double.parseDouble(value);
            return Double.isFinite(parsed) && parsed >= 0.0D ? parsed : -1.0D;
        } catch (NumberFormatException ignored) {
            return -1.0D;
        }
    }

    /**
     * false - vanilla 1.16+ behaviour: treasure only with an open water area.
     * true  - during a vanilla fishing hook's loot roll only, treat an explicit
     *         in_open_water=true condition as satisfied; the normal root table and luck weights
     *         still choose fish/junk/treasure; other predicates and progress conditions remain.
     * imba  - use the treasure loot table only: no fish, no junk.
     */
    @Rule(categories = {"dan"}, options = {"false", "true", "imba"})
    public static String fishingTreasureNoOpenWater = "false";

    /**
     * false - vanilla: bedrock cannot be broken.
     * true  - a hoe can break bedrock: no drops, 1 durability per block (Unbreaking applies),
     *         and the breaking time equals a pickaxe mining stone.
     */
    @Rule(categories = {"dan"})
    public static boolean hoebedrockbreaking = false;

    /** Use a hoe on regular obsidian to convert it to bedrock in place. */
    @Rule(categories = {"dan"})
    public static boolean hoeObsidianToBedrock = false;

    /**
     * false - vanilla: deepslate has hardness 3.0, twice as slow to mine as stone.
     * true  - the deepslate block is mined as if its hardness were stone's 1.5.
     *         Deepslate ores keep their own hardness.
     */
    @Rule(categories = {"dan"})
    public static boolean crispydeepslate = false;

    /**
     * float       - keep PrimedTnt.tick()'s vanilla float 0.98F widened to double.
     * doublefloat - replace only that exact widened 0.98F value with the double literal 0.98D;
     *               a value already changed by another mod is left untouched.
     */
    @Rule(categories = {"dan"}, options = {"float", "doublefloat"})
    public static String TNTdrag = "float";

    /**
     * false - vanilla: bots and players push each other.
     * true  - cancel Entity.push when both entities are players and at least one is a fake
     *         player (player<->bot and bot<->bot, both directions). Non-player entities can still
     *         push bots, and collision/crowding shapes are unchanged.
     */
    @Rule(categories = {"dan"})
    public static boolean botnoclip = false;

    /**
     * false - vanilla: bots keep whatever they are holding.
     * true  - when a bot picks up a tool, compare it with the selected tool of the same type:
     *         1) if exactly one has Mending, switch to that one;
     *         2) otherwise switch if the picked tool has a higher total enchantment score
     *            (curse levels count as -10, other levels +1);
     *         3) equal score falls back to greater max durability.
     *         Durability replacement scans only inventory/hotbar slots 0-35 (not offhand or
     *         equipment), triggers at 10% or less (and on a break), requires a 10% durability
     *         margin unless broken, and preserves offhand/converted-use safety.
     */
    @Rule(categories = {"dan"})
    public static boolean botToolSwap = false;

    /**
     * false - vanilla: bats spawn naturally in dark places.
     * true  - block natural AMBIENT category spawning in NaturalSpawner; spawn eggs, spawners,
     *         commands and existing mobs are unchanged, and Carpet spawn-rate multipliers are not
     *         written or disabled. Phantoms are covered by the vanilla spawn_phantoms gamerule.
     */
    @Rule(categories = {"dan"})
    public static boolean noBatSpawning = false;

    /**
     * false - vanilla: aquatic mobs keep spawning naturally.
     * true  - block natural spawning for the four categories WATER_CREATURE (dolphin, squid,
     *         nautilus), WATER_AMBIENT (fish), UNDERGROUND_WATER_CREATURE (glow squid) and
     *         AXOLOTLS through the same independent gate as noBatSpawning. Spawn-rate tables,
     *         Carpet multipliers, existing mobs, spawn eggs, spawners and commands are unaffected.
     */
    @Rule(categories = {"dan"})
    public static boolean noAquaticSpawning = false;

    /**
     * true  - /botmemo <name> save|run|remove manages memos for position, rotation, game mode, selected
     *         slot and actions per world under data/carpet-dan-addition/botmemo.json; offline run
     *         may spawn the bot and applies actions after the 2-tick creation delay.
     * false - all subcommands are disabled, including /botmemo migrate for the
     *         legacy config/carpet-dan-addition/botmemo.json. Saves may be lost if not flushed.
     */
    @Rule(categories = {"dan"})
    public static boolean botmemo = true;

    /** Trusted worlds only: powered signs can spawn Carpet players or restore saved bots. */
    @Rule(categories = {"dan", "command"})
    public static boolean botSign = false;

    /**
     * true  - /player and /botmemo creation accept quoted or unquoted Unicode names such as
     *         "测试"; suggestions quote only the player-name argument, not arbitrary commands.
     * false - creation of new Unicode-named bots is rejected, but managing, teleporting,
     *         dropping, killing or reconnecting an already existing Chinese-named bot still works.
     *
     * <p>The commands are always registered and the rule is checked at execution; no restart is
     * required. No client mod or custom packet is required.</p>
     */
    @Rule(categories = {"dan"})
    public static boolean botChineseName = true;

    /**
     * false - vanilla: a dead player's items are scattered on the ground.
     * true  - a dead player's items are stored in one or two real chests (up to 54 stacks)
     *         placed at the death position or a nearby loaded-column fallback. If placement or
     *         storage fails, remaining items are safely dropped instead of deleted; dangerous or
     *         unsupported spots are avoided. No owner, protection, lock or experience storage.
     */
    @Rule(categories = {"dan"})
    public static boolean deathchest = false;

    /**
     * false - vanilla: villagers and wandering traders cannot be leashed.
     * true  - a lead can be attached to villagers and wandering traders, and they
     *         can be pulled around like other leashable mobs.
     */
    @Rule(categories = {"dan"})
    public static boolean leashableVillagers = false;

    /**
     * false - vanilla: a trade locks after its max uses.
     * true  - freeze trade uses and demand for villagers and wandering traders: cancels
     *         increaseUses/updateDemand/resetUses/setToOutOfStock and reports no out-of-stock.
     *         Reputation/Hero/prices/XP stay independent; client network copies encode uses=0,
     *         maxUses=Integer.MAX_VALUE without rewriting saved offers; turning off restores vanilla.
     */
    @Rule(categories = {"dan"})
    public static boolean villagerneverstoptrading = false;

    /**
     * false - /mergeTNT is disabled.
     * true  - /mergeTNT <pos> [n] [m] (console/command source must have gamemaster permission)
     *         spawns a primed TNT with n memory-only TNT equivalents. pos is a three-part Vec3
     *         without integer centering; n positive integer default 1 with no extra business
     *         limit; m fuse 0..32767 default 80. Extra explosions run synchronously in one tick;
     *         fuse 0 still needs a tick; tntExplodes=false skips extra explosions.
     */
    @Rule(categories = {"dan"})
    public static boolean mergeTNTdebug = false;

    /**
     * false - /summon keeps the vanilla argument lists only.
     * true  - /summon <entity> <pos> [nbt] <count> (count positive integer, always registered,
     *         rule checked at execution) spawns entities one by one, strips UUID from the root
     *         and nested Passengers only, and stops at the first failure while reporting how
     *         many were already spawned.
     */
    @Rule(categories = {"dan"})
    public static boolean summoncount = false;

    /**
     * false - vanilla beacon pyramid requirements.
     * true  - a single beacon-base block directly under the beacon reports level 4 during the
     *         normal 80-tick beacon update cycle. Duration is controlled by beaconEffectDuration.
     *         Sky/obstruction/block updates and client beam prediction remain vanilla.
     *
     * <p>Behaviour ported from Carpet AMS Addition (easyMaxLevelBeacon).</p>
     */
    @Rule(categories = {"dan"})
    public static boolean easyMaxLevelBeacon = false;

    /** Seconds per beacon pulse for both powers. -1 preserves the existing duration. */
    @Rule(categories = {"dan"}, options = {"-1", "30", "60", "120", "300"}, strict = false,
            validators = BeaconEffectDurationValidator.class)
    public static int beaconEffectDuration = -1;

    public static final class BeaconEffectDurationValidator extends Validator<Integer> {
        @Override
        public Integer validate(CommandSourceStack source, CarpetRule<Integer> rule, Integer value, String input) {
            // 转为游戏刻后必须仍是正整数，避免溢出为负数或无限时长。
            return value != null && (value == -1 || (value > 0 && value <= Integer.MAX_VALUE / 20)) ? value : null;
        }

        @Override
        public String description() {
            return "Use -1 for vanilla or 1 to " + (Integer.MAX_VALUE / 20) + " seconds";
        }
    }

    /**
     * "false" - fake players keep their plain names.
     * team    - fake player creation validates the final name (suffix included, length bounds),
     *           adds "_<team>" and a coloured "[<team>]" prefix, and tracks ownership of the
     *           scoreboard team. A foreign team with the same name is rejected rather than
     *           deleted/overwritten; management runs every 20 ticks and existing names are not
     *           renamed. true/1 and invalid/blank names are rejected.
     *
     * <p>Behaviour ported from Carpet AMS Addition (fancyFakePlayerName).</p>
     */
    @Rule(
            categories = {"dan"},
            options = {"false", "bot", "fake_player"},
            strict = false,
            validators = FancyFakePlayerNameValidator.class)
    public static String fancyFakePlayerName = "false";

    /**
     * Rejects the boolean-looking values "true"/"1": this rule takes a <em>team name</em>, not a
     * switch. Typing "true" out of habit would otherwise create a team literally named "true"
     * and suffix every bot with "_true".
     */
    public static final class FancyFakePlayerNameValidator extends Validator<String> {
        @Override
        public String validate(CommandSourceStack source, CarpetRule<String> currentRule, String newValue, String string) {
            if (newValue == null || newValue.isBlank()) {
                return null;
            }
            if ("true".equalsIgnoreCase(newValue) || "1".equals(newValue)) {
                return null;
            }
            if (!FancyFakePlayerName.isValidNamePart(newValue)) {
                return null;
            }
            return newValue;
        }

        @Override
        public String description() {
            return "Use 'false' to disable, or a team name such as 'bot' (not true/1, no whitespace or control characters)";
        }
    }

    public static boolean ignoreOpenWater() {
        return !"false".equalsIgnoreCase(fishingTreasureNoOpenWater);
    }

    public static boolean onlyTreasure() {
        return "imba".equalsIgnoreCase(fishingTreasureNoOpenWater);
    }

    public static boolean hoeBedrockBreaking() {
        return hoebedrockbreaking;
    }

    public static boolean crispyDeepslate() {
        return crispydeepslate;
    }

    public static boolean tntDoubleDrag() {
        return "doublefloat".equalsIgnoreCase(TNTdrag);
    }

    public static boolean botNoClip() {
        return botnoclip;
    }

    public static boolean botToolSwapEnabled() {
        return botToolSwap;
    }

    public static boolean noBatSpawningEnabled() {
        return noBatSpawning;
    }

    public static boolean noAquaticSpawningEnabled() {
        return noAquaticSpawning;
    }

    public static boolean botMemoEnabled() {
        return botmemo;
    }

    public static boolean botChineseNameEnabled() {
        return botChineseName;
    }

    public static boolean deathChestEnabled() {
        return deathchest;
    }

    public static boolean leashableVillagersEnabled() {
        return leashableVillagers;
    }

    public static boolean villagerNeverStopTrading() {
        return villagerneverstoptrading;
    }

    public static boolean mergeTntDebugEnabled() {
        return mergeTNTdebug;
    }

    public static boolean summonCountEnabled() {
        return summoncount;
    }

    public static boolean easyMaxLevelBeaconEnabled() {
        return easyMaxLevelBeacon;
    }

    public static boolean fancyFakePlayerNameEnabled() {
        return !"false".equalsIgnoreCase(fancyFakePlayerName) && !fancyFakePlayerName.isBlank();
    }

    public static String fancyFakePlayerTeamName() {
        return fancyFakePlayerName;
    }

    /**
     * false - vanilla golden carrot.
     * true  - can be eaten at full hunger by non-spectators; Golden Apple effects (Regeneration II
     *         5s, Absorption I 120s); cures weakened zombie villagers.
     * ultra - same eating/curing support with Enchanted Golden Apple effects (Regeneration II 20s,
     *         Absorption IV 120s, Resistance I 300s, Fire Resistance I 300s).
     *
     * <p>The item prototype is never modified: every check reads this field at runtime, so a
     * {@code /carpet usefulgoldencarrot ...} change takes effect immediately.</p>
     */
    @Rule(categories = {"dan"}, options = {"false", "true", "ultra"}, strict = true)
    public static String usefulgoldencarrot = "false";

    public static boolean usefulGoldenCarrotEnabled() {
        return !"false".equalsIgnoreCase(usefulgoldencarrot);
    }

    public static boolean usefulGoldenCarrotUltra() {
        return "ultra".equalsIgnoreCase(usefulgoldencarrot);
    }

    /**
     * -1   - vanilla: every block keeps its own blast resistance.
     * 0-16 - for explosions whose direct source is a primed TNT, a block whose own and total
     *        vanilla explosion resistance are both at least 17 reports the configured resistance
     *        unless it is in the exemption set (bedrock, anvils, end portal frame/portal/gateway,
     *        command blocks, barrier, structure block, jigsaw, light, test blocks). Fluid
     *        resistance (water/lava 100), custom damage calculators and non-TNT explosions are
     *        preserved; the effective value is max(configured, fluid resistance). Exempt blocks,
     *        resistance getters and subclass delegation remain vanilla. Value 0 is not a guarantee
     *        of destruction, and 0.5 is not "almost stone".
     *
     * <p>17 is the mod's threshold, not a vanilla constant; values above 16 are rejected because
     * they could raise resistance. This is a fresh 26.3 implementation of the removed AMS idea.</p>
     */
    @Rule(
            categories = {"dan"},
            options = {"-1"},
            strict = false,
            validators = EnhancedWorldEaterValidator.class)
    public static double enhancedWorldEater = -1.0D;

    public static final class EnhancedWorldEaterValidator extends Validator<Double> {
        @Override
        public Double validate(CommandSourceStack source, CarpetRule<Double> currentRule, Double newValue, String string) {
            if (newValue == null) {
                return null;
            }
            if (newValue == -1.0D) {
                return newValue;
            }
            return newValue >= 0.0D && newValue <= 16.0D ? newValue : null;
        }

        @Override
        public String description() {
            return "Must be -1 (off) or a value between 0 and 16";
        }
    }

    public static boolean enhancedWorldEaterEnabled() {
        return enhancedWorldEater != -1.0D;
    }

    public static float enhancedWorldEaterResistance() {
        return (float) enhancedWorldEater;
    }

    /**
     * Distance (in blocks) at which a lead snaps.
     *
     * <p>12 passes the entity's original snap distance through (so a happy ghast can keep 16 and
     * third-party overrides survive). 0 only removes normal distance snapping; release, cutting,
     * death and invalidation still break the lead. Positive values replace the snap distance;
     * the 6-block elastic pull is untouched and no long-range chunk search is added.</p>
     */
    @Rule(
            categories = {"dan"},
            options = {"0", "6", "12", "16", "32"},
            strict = false,
            validators = LeashBreakLengthValidator.class)
    public static int leashbreakLength = 12;

    public static final class LeashBreakLengthValidator extends Validator<Integer> {
        @Override
        public Integer validate(CommandSourceStack source, CarpetRule<Integer> currentRule, Integer newValue, String string) {
            return newValue != null && newValue >= 0 ? newValue : null;
        }

        @Override
        public String description() {
            return "Must be a non-negative integer; 0 means the lead never breaks";
        }
    }

    /**
     * Applies {@code leashbreakLength} to the distance reported by the leashed entity.
     *
     * <p>12 is the vanilla default and must pass the entity's own value through unchanged:
     * entities and mods may use a different snap distance (for example a happy ghast's 16
     * blocks). 0 means the lead never snaps; positive values replace the reported distance.</p>
     */
    public static double leashSnapDistance(double original) {
        if (leashbreakLength == 12) {
            return original;
        }
        return leashbreakLength == 0 ? Double.MAX_VALUE : (double) leashbreakLength;
    }

    /**
     * false - vanilla: using a firework rocket while gliding calls
     *         {@code Entity#dropAllLeashConnections}, which drops every lead the player holds
     *         and also the lead the player is tied to.
     * true  - that active-drop call is skipped: the firework still boosts the player with leads
     *         kept attached. Normal over-distance snapping, cutting, riding, death and
     *         invalidation still apply; this does not disable leashbreakLength.
     */
    @Rule(categories = {"dan"})
    public static boolean leashableFirework = false;

    public static boolean leashableFireworkEnabled() {
        return leashableFirework;
    }

    /**
     * false - vanilla: a nether portal only rolls its zombified piglin spawn when a player is
     *         close enough for natural spawning (128 blocks horizontally, spectators excluded).
     * true  - only that player-distance check is skipped. Loaded chunk, vanilla random tick
     *         (nextInt(2000) < difficultyId), entity-tick level and all other requirements remain;
     *         loaded is not guaranteed to tick. Peaceful none, Easy 1/2000, Normal 2/2000,
     *         Hard 3/2000. No-player spawning and disappearance are separate vanilla behaviors;
     *         the rule adds no chunk tickets. NETHER_PORTAL_SPAWNS_PIGLINS is true in overworld
     *         dimension types and absent in the Nether, so test overworld portals.</p>
     */
    @Rule(categories = {"dan"})
    public static boolean portalSpawningNoPlayerCheck = false;

    public static boolean portalSpawningNoPlayerCheckEnabled() {
        return portalSpawningNoPlayerCheck;
    }

    /**
     * Double, blocks per tick - merging threshold for thrown ender pearls.
     *
     * <p>-1 (default) never merges: every pearl runs its own physics, block raycast, entity
     * raycast and loading-ticket refresh. 0 merges pearls at any speed, including pearls that
     * stand still; a positive value merges only pearls whose delta-movement length is at least
     * that value (inclusive).</p>
     *
     * <p>Only pearls in the same dimension with bit-identical position and motion (exact
     * comparison, no tolerance) and a compatible collision state merge. A merged group runs one
     * physics step and one raycast per tick; on a hit it teleports all valid distinct stored
     * owners (duplicate owners do not duplicate targets). All-offline members are not guaranteed
     * to teleport and a full reconnect does not necessarily wake every old member; shared flight
     * is not guaranteed to match separate vanilla physics exactly. Setting the value back to -1
     * stops new merges while existing groups keep their owner lists and maintenance.</p>
     */
    @Rule(
            categories = {"dan"},
            options = {"-1"},
            strict = false,
            validators = MergePearlValidator.class)
    public static double mergePearl = -1.0D;

    public static boolean mergePearlEnabled() {
        return mergePearl >= 0.0D;
    }

    public static boolean mergePearlAllowsSpeed(double speed) {
        return mergePearl >= 0.0D && speed >= mergePearl;
    }

    public static final class MergePearlValidator extends Validator<Double> {
        @Override
        public Double validate(CommandSourceStack source, CarpetRule<Double> currentRule, Double newValue, String string) {
            if (newValue == null) {
                return null;
            }
            if (newValue == -1.0D) {
                return newValue;
            }
            return newValue >= 0.0D ? newValue : null;
        }

        @Override
        public String description() {
            return "Must be -1 (never merge) or a non-negative speed in blocks per tick";
        }
    }

    /**
     * false - vanilla 26.3: angry zombified piglins only drop XP for player-attributed kills,
     *         and zombie-family mobs can roll the random leader bonus.
     *         Zombified piglins have a 5% chance to spawn with a golden spear.
     * true  - restores the legacy angry-piglin XP assignment behavior (non-player kills can
     *         grant XP), disables random zombie leader bonuses and replaces default golden spears
     *         with golden swords when zombified piglins spawn. The player-attribution memory
     *         is refreshed while active; player-kill XP/loot distinctions remain, with the
     *         intended legacy loot-flag side effect. This is a 26.3 adaptation, not a claim to
     *         reproduce every historical version snapshot.
     */
    @Rule(categories = {"dan"})
    public static boolean OldXpFarm = false;

    public static boolean oldXpFarmEnabled() {
        return OldXpFarm;
    }
}
