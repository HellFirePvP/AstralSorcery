/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2026<p>
 * <p>
 * All rights reserved.<p>
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery<p>
 * For further details, see the License file there.
 ******************************************************************************/

package hellfirepvp.astralsorcery.common.perk;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.config.server.PerkConfig;
import hellfirepvp.astralsorcery.common.util.data.SidedReference;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import javax.annotation.Nullable;

/**
 * This class is part of the Astral Sorcery Mod
 * The complete source code for this mod can be found on GitHub.
 * Class: PerkLevelManager
 * Created by HellFirePvP
 * Date: 07.09.2026 / 10:00
 */
public class PerkLevelManager {

    private static final PerkLevelManager INSTANCE = new PerkLevelManager();

    private final SidedReference<LevelData> levelData = new SidedReference<>();

    private PerkLevelManager() {}

    public static PerkLevelManager getInstance() {
        return INSTANCE;
    }

    public void clearCache(LogicalSide side) {
        levelData.setData(side, null);
    }

    public void initializeClientLevels(LevelConfig config) {
        this.levelData.setData(LogicalSide.CLIENT, new LevelData(config));
    }

    public void initializeServerLevels() {
        int maxLevel = PerkConfig.CONFIG.perkLevelCap.getAsInt();
        int expConstant = PerkConfig.CONFIG.levelCostConstant.getAsInt();
        int expMultiplier = PerkConfig.CONFIG.levelCostMultiplier.getAsInt();
        double expExponent = PerkConfig.CONFIG.levelCostExponent.getAsDouble();
        LevelConfig config = new LevelConfig(maxLevel, expConstant, expMultiplier, expExponent);
        this.levelData.setData(LogicalSide.SERVER, new LevelData(config));
    }

    public int getLevel(double totalExp, @Nullable Player player, LogicalSide side) {
        return getLevel(Mth.lfloor(totalExp), player, side);
    }

    private int getLevel(long totalExp, @Nullable Player player, LogicalSide side) {
        if (totalExp <= 0) {
            return 1;
        }
        int levelCap = getMaxLevel(side, player);

        return this.levelData.getData(side).map(data -> {
            for (int i = 1; i < levelCap; i++) {
                if (totalExp < data.getMaximumExpForLevel(i)) {
                    return i;
                }
            }
            return levelCap;
        }).orElse(1);
    }

    public long getMinimumExpForLevel(int targetLevel, @Nullable Player player, LogicalSide side) {
        return this.levelData.getData(side).map(data -> data.getMinimumExpForLevel(targetLevel)).orElse(0L);
    }

    public long getMaximumExpForLevel(int targetLevel, @Nullable Player player, LogicalSide side) {
        return this.levelData.getData(side).map(data -> data.getMaximumExpForLevel(targetLevel)).orElse(0L);
    }

    public float getNextLevelPercent(double totalExp, @Nullable Player player, LogicalSide side) {
        int level = getLevel(totalExp, player, side);
        if (level >= getMaxLevel(side, player)) {
            return 1F; //Done.
        }
        return this.levelData.getData(side).map(data -> {
            long minForLevel = data.getMinimumExpForLevel(level);
            long maxForLevel = data.getMaximumExpForLevel(level);
            return ((float) (totalExp - minForLevel)) / ((float) (maxForLevel - minForLevel));
        }).orElse(1F);
    }

    public int getMaxLevel(LogicalSide side, @Nullable Player player) {
        return getLevelConfig(side, player).maxLevel;
    }

    public LevelConfig getLevelConfig(LogicalSide side, @Nullable Player player) {
        return this.levelData.getData(side).map(data -> data.config).orElse(LevelConfig.DEFAULT);
    }

    public record LevelConfig(int maxLevel, int expConstant, int expMultiplier, double expExponent) {
        public static final LevelConfig DEFAULT = new LevelConfig(30, 150, 100, 1.2);

        /**
         * Returns `true` if the configuration in use is very likely to cause an overflow.
         */
        public boolean isOverflowing() {
            int realMaxLevel = maxLevel - 1;
            if (realMaxLevel == 1 || expExponent <= 1.0) {
                // overflow is not possible due to the range limits in the configuration
                return false;
            } else {
                double exponentValue = (expExponent * (Math.pow(expExponent, realMaxLevel) - 1)) / (expExponent - 1);
                double maxLevelCost = (double) realMaxLevel * (double) expConstant + exponentValue * expMultiplier;
                return maxLevelCost > (double) (Long.MAX_VALUE / 2);
            }
        }

        public LevelConfig withMaxLevel(int maxLevel) {
            return new LevelConfig(maxLevel, expConstant, expMultiplier, expExponent);
        }
    }

    private static class LevelData {
        /**
         * This field is zero-indexed, so the maximum experience for level 1 is stored at index 0.
         */
        private final long[] maximumExpForLevel;
        private final LevelConfig config;

        public LevelData(LevelConfig config) {
            if (config.isOverflowing()) {
                AstralSorcery.LOG.warn("Perk experience configuration will cause an overflow. Reverting to default values.");
                config = LevelConfig.DEFAULT.withMaxLevel(config.maxLevel);
            }

            this.config = config;
            maximumExpForLevel = buildLevelRequirements(config);
        }

        public final long getMinimumExpForLevel(int level) {
            return getMaximumExpForLevel(level - 1);
        }

        public final long getMaximumExpForLevel(int level) {
            if (level <= 0) {
                return 0;
            }
            if (level >= config.maxLevel) {
                return Long.MAX_VALUE;
            }
            return maximumExpForLevel[level - 1];
        }

        private static long[] buildLevelRequirements(LevelConfig config) {
            long[] table = new long[config.maxLevel - 1];
            for (int i = 1; i <= config.maxLevel - 1; i++) {
                long prev = i == 1 ? 0 : table[i - 2];
                long cur = (long) config.expConstant + Mth.lfloor(config.expMultiplier * Math.pow(config.expExponent, i));
                table[i - 1] = prev + cur;
            }
            return table;
        }
    }
}
