package com.haidan.carpetdan.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Hud.class)
public abstract class StatsSidebarScaleMixin {
    @Unique private static final float CARPETDAN_STATS_SCALE = 0.85F;

    @WrapMethod(method = "displayScoreboardSidebar")
    private void carpetdan$scaleStats(GuiGraphicsExtractor graphics, Objective objective, Operation<Void> original) {
        // StatsSidebar uses dan_ followed by the first 12 characters of a UUID.
        String id = objective.getName();
        if (id.length() != 16 || !id.startsWith("dan_") || id.charAt(12) != '-'
                || !(objective.numberFormat() instanceof BlankFormat)) {
            original.call(graphics, objective);
            return;
        }

        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            // Keep the vanilla right edge and vertical reference point fixed.
            float x = graphics.guiWidth() - 1;
            float y = graphics.guiHeight() / 2;
            pose.translate(x, y).scale(CARPETDAN_STATS_SCALE).translate(-x, -y);
            original.call(graphics, objective);
        } finally {
            pose.popMatrix();
        }
    }
}
