// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public class EasyPlaceExtraProtocolHelper {
    public static boolean isProtocol(double relativeHitDim) {
        return relativeHitDim >= (double) 2.0F;
    }

    public static double getRelativeHitX(Vec3 hitPos, BlockPos blockPos) {
        return hitPos.x - (double) blockPos.getX();
    }

    public static double getRelativeHitZ(Vec3 hitPos, BlockPos blockPos) {
        return hitPos.z - (double) blockPos.getZ();
    }

    public static int decodeProtocolValueFromHitDim(double relativeHitDim) {
        return ((int) relativeHitDim - 2) >>> 1;
    }

    public static double encodeProtocolValueToHitDim(double relativeHitDim, int protocolValue) {
        return relativeHitDim + (double) ((protocolValue << 1) + 2);
    }

    public static Vec3 encodeProtocolValueToHitVecZ(int protocolAdditionValue, Vec3 hitVec) {
        return new Vec3(hitVec.x, hitVec.y, encodeProtocolValueToHitDim(hitVec.z, protocolAdditionValue));
    }
}
