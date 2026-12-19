/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2026<p>
 * <p>
 * All rights reserved.<p>
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery<p>
 * For further details, see the License file there.
 ******************************************************************************/

package hellfirepvp.astralsorcery.common.config.server;

import hellfirepvp.astralsorcery.common.config.ConfigEntry;
import hellfirepvp.astralsorcery.common.perk.tree.perk.key.*;
import hellfirepvp.astralsorcery.common.perk.tree.perk.root.*;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * This class is part of the Astral Sorcery Mod
 * The complete source code for this mod can be found on GitHub.
 * Class: PerkConfig
 * Created by HellFirePvP
 * Date: 07.09.2026 / 10:00
 */
public class PerkConfig extends ConfigEntry {

    public static final PerkConfig CONFIG = new PerkConfig();

    public ModConfigSpec.IntValue perkLevelCap;
    public ModConfigSpec.IntValue levelCostConstant;
    public ModConfigSpec.IntValue levelCostMultiplier;
    public ModConfigSpec.DoubleValue levelCostExponent;

    private PerkConfig() {
        super("perks");
    }

    @Override
    public void createEntries(ModConfigSpec.Builder cfgBuilder) {
        this.perkLevelCap = cfgBuilder
                .comment("Sets the max level for the perk tree levels.")
                .translation(translationKey("perkLevelCap"))
                .defineInRange("perkLevelCap", 30, 1, 100);
        this.levelCostConstant = cfgBuilder
                .comment("Sets the constant factor in the level formula. This affects the cost of lower levels more than higher levels. It requires `levelCostConstant + levelCostMultiplier * levelCostExponent ^ n` additional experience to increase your level from n to (n + 1).")
                .translation(translationKey("levelCostConstant"))
                .defineInRange("levelCostConstant", 150, 0, 100000);
        this.levelCostMultiplier = cfgBuilder
                .comment("Sets the multiplier in the level formula. This affects the experience of all levels equally. See levelCostConstant for the full formula.")
                .translation(translationKey("levelCostMultiplier"))
                .defineInRange("levelCostMultiplier", 100, 0, 100000);
        this.levelCostExponent = cfgBuilder
                .comment("Sets the exponent in the level formula. This affects the experience of higher levels more than lower levels. See levelCostConstant for the full formula.")
                .translation(translationKey("levelCostExponent"))
                .defineInRange("levelCostExponent", 1.2, 1.0, 3.0);
    }

    public static void addPerkConfigs() {
        CONFIG.newSubSection(RootPerkAevitas.CONFIG);
        CONFIG.newSubSection(RootPerkArmara.CONFIG);
        CONFIG.newSubSection(RootPerkDiscidia.CONFIG);
        CONFIG.newSubSection(RootPerkEvorsio.CONFIG);
        CONFIG.newSubSection(RootPerkVicio.CONFIG);

        CONFIG.newSubSection(KeyPerkMendArmor.CONFIG);
        CONFIG.newSubSection(KeyPerkCullingAttack.CONFIG);
        CONFIG.newSubSection(KeyPerkDamageArmor.CONFIG);
        CONFIG.newSubSection(KeyPerkDisarm.CONFIG);
        CONFIG.newSubSection(KeyPerkCheatDeath.CONFIG);
        CONFIG.newSubSection(KeyPerkDamageEffects.CONFIG);
        CONFIG.newSubSection(KeyPerkProjectileDistance.CONFIG);
        CONFIG.newSubSection(KeyPerkProjectileProximity.CONFIG);
        CONFIG.newSubSection(KeyPerkLastBreath.CONFIG);
        CONFIG.newSubSection(KeyPerkNoArmor.CONFIG);
        CONFIG.newSubSection(KeyPerkGrowPlants.CONFIG);
    }
}
