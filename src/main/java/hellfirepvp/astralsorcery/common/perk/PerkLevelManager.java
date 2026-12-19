/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2026<p>
 * <p>
 * All rights reserved.<p>
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery<p>
 * For further details, see the License file there.
 ******************************************************************************/

package hellfirepvp.astralsorcery.common.perk;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.util.data.SidedReference;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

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
        int maxLevel = hellfirepvp.astralsorcery.common.config.server.PerkConfig.CONFIG.perkLevelCap.getAsInt();
        int expConstant = hellfirepvp.astralsorcery.common.config.server.PerkConfig.CONFIG.levelCostConstant.getAsInt();
        int expMultiplier = hellfirepvp.astralsorcery.common.config.server.PerkConfig.CONFIG.levelCostMultiplier.getAsInt();
        double expExponent = hellfirepvp.astralsorcery.common.config.server.PerkConfig.CONFIG.levelCostExponent.getAsDouble();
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
            for (int i = 1; i <= levelCap; i++) {
                if (totalExp < data.totalExpLevelRequired.getOrDefault(i, Long.MAX_VALUE)) {
                    return i;
                }
            }
            return levelCap;
        }).orElse(1);
    }

    public long getExpForLevel(int targetLevel, @Nullable Player player, LogicalSide side) {
        if (targetLevel <= 1) {
            return 0;
        }
        int levelCap = getMaxLevel(side, player);

        return this.levelData.getData(side).map(data -> {
            int level = targetLevel;
            if (level > levelCap) {
                level = levelCap;
            }
            return data.totalExpLevelRequired.get(level);
        }).orElse(0L);
    }

    public float getNextLevelPercent(double totalExp, @Nullable Player player, LogicalSide side) {
        int level = getLevel(totalExp, player, side);
        if (level >= getMaxLevel(side, player)) {
            return 1F; //Done.
        }
        return this.levelData.getData(side).map(data -> {
            long nextLevel = data.totalExpLevelRequired.getOrDefault(level, 0L);
            long prevLevel = data.totalExpLevelRequired.getOrDefault(level - 1, 0L);
            return ((float) (totalExp - prevLevel)) / ((float) (nextLevel - prevLevel));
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
            double exponentValue = (expExponent * (Math.pow(expExponent, realMaxLevel) - 1)) / (expExponent - 1);
            double maxLevelCost = (double) realMaxLevel * (double) expConstant + exponentValue * expMultiplier;
            return maxLevelCost > (double) (Long.MAX_VALUE / 2);
        }

        public LevelConfig withMaxLevel(int maxLevel) {
            return new LevelConfig(maxLevel, expConstant, expMultiplier, expExponent);
        }
    }

    private static class LevelData {
        private final Map<Integer, Long> totalExpLevelRequired = new HashMap<>();
        private final LevelConfig config;

        public LevelData(LevelConfig config) {
            if (config.isOverflowing()) {
                AstralSorcery.LOG.warn("Perk experience configuration will cause an overflow. Reverting to default values.");
                config = LevelConfig.DEFAULT.withMaxLevel(config.maxLevel);
            }

            this.config = config;
            this.buildLevelRequirements();
        }

        private void buildLevelRequirements() {
            if (this.totalExpLevelRequired.isEmpty()) {
                for (int i = 1; i <= this.config.maxLevel; i++) {
                    long prev = this.totalExpLevelRequired.getOrDefault(i - 1, 0L);
                    long cur = (long) this.config.expConstant +
                            (long) Math.floor(this.config.expMultiplier * Math.pow(this.config.expExponent, i));
                    this.totalExpLevelRequired.put(i, prev + cur);
                }
            }
        }
    }
}
