package com.haidan.carpetdan;

import com.haidan.carpetdan.mixin.ClipContextAccessor;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;

public final class HeightRaycast {
    private HeightRaycast() {}

    // null 表示在调用任何回调前退回当前环境的原实现。getMaxY() 是可用的最后一层。
    public static Object tryClip(ServerLevel level, ClipContext clip,
            BiFunction<Object, BlockPos, Object> visit, Function<Object, Object> miss) {
        Vec3 from = clip.getFrom(), to = clip.getTo();
        int min = level.getMinY(), max = level.getMaxY();
        if (from.y >= min && from.y < max + 1.0 && to.y >= min && to.y < max + 1.0) return null;
        ClipContextAccessor access = (ClipContextAccessor) clip;
        if (access.carpetdan$block() != ClipContext.Block.COLLIDER) return null;
        CollisionContext collision = access.carpetdan$collisionContext();
        if (collision != CollisionContext.empty() && collision.getClass() != EntityCollisionContext.class) return null;
        return traverse(from, to, min, max, clip, visit, miss);
    }

    // 延伸后坐标、跨格计数必须能用 int 表示。异常数值不截断射线。
    private static boolean safe(Vec3 v) {
        return Math.abs(v.x) <= 1.0e9 && Math.abs(v.y) <= 1.0e9 && Math.abs(v.z) <= 1.0e9;
    }

    static Object traverse(Vec3 from, Vec3 to, int min, int max, Object context,
            BiFunction<Object, BlockPos, Object> visit, Function<Object, Object> miss) {
        if (from.equals(to) || !safe(from) || !safe(to)) return null;
        Axis y = new Axis(from.y, to.y);
        Axis x = new Axis(from.x, to.x);
        Axis z = new Axis(from.z, to.z);
        if (!Double.isFinite(x.next) || !Double.isFinite(y.next) || !Double.isFinite(z.next)) return null;

        if (y.cell < min || y.cell > max) {
            boolean below = y.cell < min;
            if (y.sign != (below ? 1 : -1)) return miss.apply(context);
            // 找到进入有效层的那一次 Y 步。不能用终点 floor 判断是否进入，累加舍入可能改变末步。
            y.skip((below ? min - y.cell : y.cell - max) - 1, 1.0);
            if (y.next > 1.0) return miss.apply(context);
            // 同一 t 的原版顺序是 Z、Y、X。进入时 Z 已走，X 尚未走。
            x.skip(Integer.MAX_VALUE, Math.nextDown(y.next));
            z.skip(Integer.MAX_VALUE, y.next);
            y.advance();
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (y.cell >= min && y.cell <= max) {
            // 保留原始上下文与方块/流体回调，形状求交始终使用未裁剪的端点。
            Object hit = visit.apply(context, pos.set(x.cell, y.cell, z.cell));
            if (hit != null) return hit;
            if (x.next > 1.0 && y.next > 1.0 && z.next > 1.0) break;
            if (x.next < y.next) {
                if (x.next < z.next) x.advance();
                else z.advance();
            } else if (y.next < z.next) y.advance();
            else z.advance();
        }
        return miss.apply(context);
    }

    private static final class Axis {
        private static final long FRACTION = (1L << 52) - 1;
        final int sign;
        final double step;
        int cell;
        double next;

        Axis(double from, double to) {
            double start = Mth.lerp(-1.0E-7, from, to);
            double delta = Mth.lerp(-1.0E-7, to, from) - start;
            cell = Mth.floor(start);
            sign = Mth.sign(delta);
            step = sign == 0 ? Double.MAX_VALUE : sign / delta;
            next = step * (sign > 0 ? 1.0 - Mth.frac(start) : Mth.frac(start));
        }

        void advance() {
            cell += sign;
            next += step;
        }

        void skip(int count, double limit) {
            while (count > 0 && next <= limit) {
                // 不能用 next + n * step 替代逐次加法。同一二进制指数区间内 ULP 固定，
                // 加固定步长的位增量恒定；恰好半 ULP 时首次舍入到偶数，此后稳定。
                // 检查前两步增量相同，批量推进只到本区间末尾。跨指数、零和尾步逐次执行。
                if (count > 2 && next > 0.0) {
                    long start = Double.doubleToRawLongBits(next);
                    long end = Math.min(start | FRACTION, Double.doubleToRawLongBits(limit));
                    double first = next + step;
                    long a = Double.doubleToRawLongBits(first);
                    long b = Double.doubleToRawLongBits(first + step);
                    long stride = a - start;
                    if (b <= end && stride > 0 && b - a == stride) {
                        int n = (int) Math.min(count, (end - start) / stride);
                        next = Double.longBitsToDouble(start + n * stride);
                        cell += sign * n;
                        count -= n;
                        continue;
                    }
                }
                advance();
                count--;
            }
        }
    }
}
