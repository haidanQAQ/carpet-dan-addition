package com.haidan.carpetdan;

import carpet.api.settings.CarpetRule;
import carpet.api.settings.Rule;
import carpet.api.settings.Validator;
import net.minecraft.commands.CommandSourceStack;

public final class CarpetDanSettings {
    private CarpetDanSettings() {
    }

    /**
     * Cached threshold for {@code TNTchunkloading}. -1 means the rule is off. Kept in sync by
     * {@link TntChunkLoadingValidator} and by {@link #tntChunkLoadingThreshold()}, which only
     * re-parses when the rule string changes, so the TNT tick path never calls Double.parseDouble.
     */
    public static double tntChunkLoadingThreshold = -1.0D;
    private static String tntChunkLoadingLastSeen = null;

    /**
     * false  - off: no chunk-loading logic runs.
     * number - primed TNT whose horizontal speed exceeds this many blocks/tick places an 80 gt
     *          loading ticket (ender-pearl equivalent) on its current chunk every tick.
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
                tntChunkLoadingThreshold = -1.0D;
                return "false";
            }
            try {
                double value = Double.parseDouble(newValue);
                if (Double.isFinite(value) && value >= 0.0D) {
                    tntChunkLoadingThreshold = value;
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
     * true  - old behaviour: ignore the open water requirement, treasure chance stays 5%.
     * imba  - only the treasure loot table: no fish, no junk.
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

    /**
     * false - vanilla: deepslate has hardness 3.0, twice as slow to mine as stone.
     * true  - the deepslate block is mined as if its hardness were stone's 1.5.
     *         Deepslate ores keep their own hardness.
     */
    @Rule(categories = {"dan"})
    public static boolean crispydeepslate = false;

    /**
     * float       - vanilla 26.2+: PrimedTnt.tick() scales its velocity by Entity#getAirDrag(),
     *               a float 0.98F that is widened to double for the scale() call.
     * doublefloat - pre-26.2 precision: the scale argument is the exact double literal 0.98D.
     */
    @Rule(categories = {"dan"}, options = {"float", "doublefloat"})
    public static String TNTdrag = "float";

    /**
     * false - vanilla: bots and players push each other.
     * true  - Carpet fake players (bots) and players no longer push each other,
     *         so a bot stays where it was placed when a player walks into it.
     */
    @Rule(categories = {"dan"})
    public static boolean botnoclip = false;

    /**
     * false - vanilla: bots keep whatever they are holding.
     * true  - when a bot picks up a tool, compare it with the main hand tool:
     *         1) if exactly one of them has Mending, switch to that one;
     *         2) otherwise switch if the picked tool has a higher total enchantment
     *            level, where every curse level counts as -10.
     *         Also, when the held tool has 10% durability or less left (minimum 1 point),
     *         swap it for the same tool with the most durability in the inventory.
     */
    @Rule(categories = {"dan"})
    public static boolean botToolSwap = false;

    /**
     * false - vanilla: bats spawn naturally in dark places.
     * true  - natural bat spawning is disabled; spawn eggs, spawners and
     *         commands still work. Phantoms are covered by the vanilla
     *         /gamerule spawn_phantoms.
     */
    @Rule(categories = {"dan"})
    public static boolean noBatSpawning = false;

    /**
     * false - vanilla: aquatic mobs keep spawning naturally.
     * true  - natural spawning of water_creature (fish, dolphins), water_ambient (squid),
     *         underground_water_creature and axolotls is disabled through Carpet's spawn rate
     *         table (the same thing /spawn rates writes to). Existing mobs, spawn eggs,
     *         spawners and commands are unaffected.
     */
    @Rule(categories = {"dan"})
    public static boolean noAquaticSpawning = false;

    /**
     * true  - /botmemo is available: save the position, rotation and actions of a bot,
     *         then restore them later (also spawning the bot if it is offline).
     * false - the command is disabled.
     */
    @Rule(categories = {"dan"})
    public static boolean botmemo = true;

    /**
     * true  - /player accepts quoted Unicode names such as "测试".
     * false - the vanilla name argument is kept (ASCII only).
     *
     * <p>The command tree is built once at startup, so a change takes effect after a restart
     * or reload.</p>
     */
    @Rule(categories = {"dan"})
    public static boolean botChineseName = true;

    /**
     * false - vanilla: a dead player's items are scattered on the ground.
     * true  - a dead player's items are stored in one or two chests at the death spot.
     *         No protection, no owner label, no experience storage. Chests that do not fit
     *         inside the world height limits are overwritten into the ground as a last resort.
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
     * true  - villagers and wandering traders never run out of trades: the used count is
     *         frozen, so every offer stays available forever and demand never grows.
     */
    @Rule(categories = {"dan"})
    public static boolean villagerneverstoptrading = false;

    /**
     * false - /mergedTNT is disabled.
     * true  - /mergedTNT <x> <y> <z> [n] [m] spawns a primed TNT that explodes n times, the
     *         same way mergeTNT does (each extra pass is a separate 4.0F explosion at the
     *         TNT's position). It works without mergeTNT, mergeTNTPro or mergeTNTMax.
     */
    @Rule(categories = {"dan"})
    public static boolean mergeTNTdebug = false;

    /**
     * false - /summon keeps the vanilla argument lists only.
     * true  - /summon <entity> <pos> [nbt] <count> spawns <count> entities at once,
     *         with the UUID field stripped from the template NBT.
     */
    @Rule(categories = {"dan"})
    public static boolean summoncount = false;

    /**
     * false - vanilla beacon pyramid requirements.
     * true  - a single block of a beacon base material right under the beacon is enough: the
     *         beacon always reports level 4 and can be powered with one base block.
     *
     * <p>Behaviour ported from Carpet AMS Addition (easyMaxLevelBeacon).</p>
     */
    @Rule(categories = {"dan"})
    public static boolean easyMaxLevelBeacon = false;

    /**
     * "false" - fake players keep their plain names.
     * team    - fake players spawned with /player &lt;name&gt; spawn get the suffix "_&lt;team&gt;" and
     *           are added to a scoreboard team named "&lt;team&gt;" with a "[&lt;team&gt;] " prefix.
     *           Any non-"false" string is accepted; the listed options are only suggestions.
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
            if (newValue == null) {
                return null;
            }
            if ("true".equalsIgnoreCase(newValue) || "1".equals(newValue)) {
                return null;
            }
            return newValue;
        }

        @Override
        public String description() {
            return "Use 'false' to disable, or a team name such as 'bot' (not true/1)";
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
     * true  - can be eaten at full hunger, grants the Golden Apple effects and cures weakened
     *         zombie villagers.
     * ultra - same, but grants the Enchanted Golden Apple effects.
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
     * 0-16 - every block whose vanilla blast resistance is 17.0 or higher (obsidian, ancient
     *        debris, a netherite block, reinforced deepslate, an enchanting table, a respawn
     *        anchor, an ender chest, ...) reports this resistance instead, so a normal TNT
     *        blast destroys it. Bedrock, the three anvils, the end portal frame, the end portal
     *        and the end gateway keep their vanilla resistance, because losing them would break
     *        the world or the way back.
     *
     * <p>Values above 16 are rejected on purpose: they would <em>raise</em> the resistance of
     * the blocks at the low end of that range, which is the opposite of the rule's job.</p>
     *
     * <p>Behaviour ported from Carpet AMS Addition (enhancedWorldEater, removed from AMS
     * master); this is a fresh implementation for Minecraft 26.3.</p>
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
     * <p>0 means the lead never breaks, no matter how far the holder and the leashed entity
     * drift apart. Any positive value replaces vanilla's 12-block snap distance; the 6-block
     * elastic pull is left untouched.</p>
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
     * The snap distance the leash code should use. {@link Double#MAX_VALUE} means "never".
     */
    public static double leashSnapDistance() {
        return leashbreakLength <= 0 ? Double.MAX_VALUE : (double) leashbreakLength;
    }

    /**
     * false - vanilla: using a firework rocket while gliding calls
     *         {@code Entity#dropAllLeashConnections}, which drops every lead the player holds
     *         and also the lead the player is tied to. The leads snap.
     * true  - that call is skipped: the firework still boosts the player, but nothing is
     *         dropped and the lead-break sound is not played either.
     */
    @Rule(categories = {"dan"})
    public static boolean leashableFirework = false;

    public static boolean leashableFireworkEnabled() {
        return leashableFirework;
    }

    /**
     * false - vanilla: a nether portal only rolls its zombified piglin spawn when a player is
     *         close enough for natural spawning (128 blocks horizontally, spectators excluded).
     * true  - that last check is skipped. As long as the portal's chunk is loaded and receives
     *         random ticks, the portal can attempt a spawn; every other condition is unchanged
     *         (spawn-monsters, difficulty, the nether-portal dimension attribute, the 1/2000
     *         roll, the block below and the space above).
     *
     * <p>The rule does not load chunks and does not make unloaded portals tick, so a portal in
     * an unloaded or non-entity-ticking chunk still never spawns anything.</p>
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
     * <p>Only pearls in the same dimension with bit-identical position and motion merge (exact
     * comparison, no epsilon or distance tolerance), so ordinary gameplay pearls almost never
     * merge; this is aimed at pearl cannons and pearl-storage setups where several pearls are
     * copied with identical position and motion. The merged pearl runs the physics once and, on
     * a valid hit, replays the vanilla teleport for every stored owner. Setting the value back to
     * -1 stops new merges; existing merged pearls keep their owner lists and still teleport every
     * owner, so no owner is ever dropped.</p>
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
     *         and zombie-family mobs can roll the leader bonus (up to 5x max health).
     * true  - restores the 1.21.1 angry-piglin behavior and disables the random zombie leader
     *         bonus. Angry piglins set lastHurtByPlayerMemoryTime = tickCount, exactly like
     *         1.21.1's lastHurtByPlayerTime = tickCount; the old playerKilled loot-table side
     *         effect is intentionally kept.
     */
    @Rule(categories = {"dan"})
    public static boolean OldXpFarm = false;

    public static boolean oldXpFarmEnabled() {
        return OldXpFarm;
    }
}
