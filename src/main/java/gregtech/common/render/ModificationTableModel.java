package gregtech.common.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class ModificationTableModel {

    static final float TEXTURE_SIZE = 64F;

    private static final float TEXTURE_INSET = 0.01F;
    private static final int RING_SIDES = 8;
    private static final int[][] CAP_QUADS = { { 0, 1, 2, 3 }, { 0, 3, 4, 7 }, { 7, 4, 5, 6 } };

    private ModificationTableModel() {}

    @FunctionalInterface
    interface QuadConsumer {

        void accept(float[] x, float[] y, float[] z, float[] u, float[] v, float normalX, float normalY, float normalZ);
    }

    enum Part {

        // spotless:off
        FRAME(
            box(0F, 0F, 0F, 16F, 14F, 16F).texture(0, 0, 16, 14, 16).glowing(),
            box(3.4F, 14F, 1.9F, 4.6F, 16F, 3.9F).texture(0, 34, 1, 2, 2),
            box(11.4F, 14F, 1.9F, 12.6F, 16F, 3.9F).texture(0, 34, 1, 2, 2),
            box(2.8F, 15F, 2.5F, 13.2F, 15.75F, 3.3F).texture(0, 13, 6, 1, 1),
            box(3F, -0.5F, 2.5F, 4.4F, 0F, 11.4F).texture(48, 0, 1, 1, 6).tilted(15.4F, 1.2F, 14F),
            box(2.65F, 14F, 10.2F, 4.75F, 14.6F, 12.9F).texture(0, 30, 2, 1, 3),
            box(3.15F, -3.259F, -0.55F, 4.25F, 0.15F, 0.55F).texture(6, 34, 1, 3, 1).tilted(17.577F, 11.17F, 12.949F),
            box(11.6F, -0.5F, 2.5F, 13F, 0F, 11.4F).texture(48, 0, 1, 1, 6).tilted(15.4F, 1.2F, 14F),
            box(11.25F, 14F, 10.2F, 13.35F, 14.6F, 12.9F).texture(0, 30, 2, 1, 3),
            box(11.75F, -3.259F, -0.55F, 12.85F, 0.15F, 0.55F).texture(6, 34, 1, 3, 1).tilted(17.577F, 11.17F, 12.949F),
            box(4.4F, -0.45F, 9.4F, 11.6F, -0.1F, 10.6F).texture(48, 13, 6, 1, 1).tilted(15.4F, 1.2F, 14F),
            box(7.68F, -5.558F, -0.32F, 8.32F, 0.1F, 0.32F).texture(7, 30, 1, 2, 1).tilted(17.456F, 10.684F, -58.584F),
            box(7.45F, -5.958F, -0.55F, 8.55F, -2.681F, 0.55F).texture(56, 0, 2, 3, 2).tilted(17.456F, 10.684F, -58.584F),
            box(6.9F, 14F, 4.6F, 9.1F, 14.5F, 6.6F).texture(52, 34, 2, 1, 2),
            box(2F, 0F, 0F, 14F, 2F, 12F).texture(0, 30, 12, 3, 12).tilted(15.4F, 1.2F, 14F).glowing(),
            box(4F, 14F, 13F, 12F, 16F, 16F).texture(0, 45, 8, 2, 3),
            box(6F, 29.9F, 3.4F, 10F, 32F, 14F).texture(36, 30, 4, 3, 8),
            box(5F, 28.4F, 14F, 11F, 32F, 16F).texture(48, 7, 6, 4, 2),
            ring(29.9F, 1.8F, 29.3F, 1.8F).texture(36, 35, 8, 1).top().at(8F, 6.1F),
            ring(29.3F, 1.8F, 28.85F, 1.35F).texture(0, 40, 8, 1).bottom().at(8F, 6.1F),
            box(7.38F, 27.4F, 5.68F, 8.62F, 29.1F, 6.52F).texture(60, 34, 1, 2, 1),
            box(5F, 25.3F, 14F, 11F, 28.4F, 16F).texture(0, 8, 6, 3, 2),
            box(5F, 16F, 14F, 11F, 22.2F, 16F).texture(0, 0, 6, 6, 2),
            box(5F, 22.2F, 14F, 6F, 25.3F, 16F).texture(48, 0, 1, 3, 2),
            box(10F, 22.2F, 14F, 11F, 25.3F, 16F).texture(36, 30, 1, 3, 2),
            box(6F, 22.2F, 15.7F, 10F, 25.3F, 16F).texture(52, 30, 4, 3, 1),
            box(6.01F, -1.897F, 0F, 9.99F, 0F, 0.3F).texture(0, 38, 4, 1, 1).tilted(23.3F, 15.6F, -56.395F)),
        SHOULDER(
            ring(1.12F, 0.86F, -1.12F, 0.86F).texture(48, 41, 8, 1).top().bottom(),
            ring(-1.11F, 0.5F, -1.27F, 0.5F).texture(56, 41, 8, 1).top().bottom(),
            ring(1.27F, 0.5F, 1.11F, 0.5F).texture(56, 41, 8, 1).top().bottom()),
        ELBOW(
            ring(1.12F, 0.98F, -1.12F, 0.98F).texture(48, 41, 8, 1).top().bottom(),
            ring(-1.11F, 0.58F, -1.29F, 0.58F).texture(48, 43, 8, 1).top().bottom(),
            ring(1.29F, 0.58F, 1.11F, 0.58F).texture(48, 43, 8, 1).top().bottom()),
        UPPER_ARM(
            box(-0.7F, -3.9F, 0.54F, 0.7F, 0F, 1.02F).texture(60, 37, 1, 2, 1),
            box(-0.7F, -3.9F, -1.02F, 0.7F, 0F, -0.54F).texture(60, 37, 1, 2, 1)),
        FOREARM(
            box(-0.62F, -2.4F, -0.41F, 0.62F, 0F, 0.41F).texture(60, 37, 1, 2, 1),
            box(-0.74F, -2.7F, -0.49F, 0.74F, -2.25F, 0.49F).texture(43, 45, 1, 2, 1),
            box(-0.3F, -3.75F, -0.3F, 0.3F, -2.7F, 0.3F).texture(40, 30, 1, 1, 1)),
        HAND(
            ring(0.74F, 0.311F, 0.311F, 0.74F).texture(56, 43, 8, 1).top(),
            ring(0.311F, 0.74F, -0.311F, 0.74F).texture(56, 5, 8, 1),
            ring(-0.311F, 0.74F, -0.74F, 0.311F).texture(19, 45, 8, 1).bottom(),
            box(-0.3F, -1.05F, -0.3F, 0.3F, -0.5F, 0.3F).texture(40, 30, 1, 1, 1),
            box(-1F, -1.62F, -0.62F, 1F, -1F, 0.62F).texture(47, 45, 1, 2, 1)),
        FINGER(
            box(-0.25F, -1.5F, -0.46F, 0.25F, 0F, 0.46F).texture(8, 40, 1, 1, 1)),
        KNUCKLE(
            ring(0.53F, 0.34F, -0.53F, 0.34F).texture(48, 41, 8, 1).top().bottom()),
        FINGER_END(
            box(-0.21F, -1.5F, -0.36F, 0.21F, 0F, 0.36F).texture(59, 40, 1, 1, 1)),
        FINGERTIP(
            box(-0.32F, -2.7F, -0.46F, 0.32F, -2.28F, 0.46F).texture(51, 45, 1, 1, 1)),
        PROJECTOR_DRUM(
            ring(1.92F, 0.64F, -1.92F, 0.64F).texture(27, 45, 8, 1).top().bottom()),
        PROJECTOR(
            ring(-0.5F, 0.5F, -0.72F, 0.5F).texture(0, 40, 8, 1).bottom()),
        PROJECTOR_LENS(
            ring(-0.6F, 0.38F, -0.82F, 0.38F).texture(35, 45, 8, 1).bottom().glowing());
        // spotless:on

        static final Part[] VALUES = values();

        private final Shape[] shapes;
        private final boolean glowing;

        Part(Shape... shapes) {
            this.shapes = shapes;
            boolean anyGlowing = false;
            for (Shape shape : shapes) anyGlowing |= shape.glowing;
            this.glowing = anyGlowing;
        }

        boolean isGlowing() {
            return glowing;
        }

        void emit(boolean glow, QuadConsumer consumer) {
            for (Shape shape : shapes) {
                if (!glow || shape.glowing) shape.emit(consumer);
            }
        }
    }

    private static Box box(float x0, float y0, float z0, float x1, float y1, float z1) {
        return new Box(x0, y0, z0, x1, y1, z1);
    }

    private static Ring ring(float topY, float topRadius, float bottomY, float bottomRadius) {
        return new Ring(topY, topRadius, bottomY, bottomRadius);
    }

    private abstract static class Shape {

        protected int u, v;
        protected boolean glowing;

        abstract void emit(QuadConsumer consumer);

        Shape glowing() {
            glowing = true;
            return this;
        }
    }

    private static final class Box extends Shape {

        private final float x0, y0, z0, x1, y1, z1;
        private int width, height, depth;
        private float originY, originZ;
        private float sin, cos = 1F;

        Box(float x0, float y0, float z0, float x1, float y1, float z1) {
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
        }

        Box texture(int u, int v, int width, int height, int depth) {
            this.u = u;
            this.v = v;
            this.width = width;
            this.height = height;
            this.depth = depth;
            return this;
        }

        Box tilted(float originY, float originZ, float degrees) {
            this.originY = originY;
            this.originZ = originZ;
            sin = (float) Math.sin(Math.toRadians(degrees));
            cos = (float) Math.cos(Math.toRadians(degrees));
            return this;
        }

        @Override
        void emit(QuadConsumer consumer) {
            float[] top = { y1, y0, y0, y1 };
            float east = u, north = east + depth, west = north + width, south = west + depth;
            float side = v + depth, end = side + height;
            face(
                consumer,
                new float[] { x1, x1, x1, x1 },
                top,
                new float[] { z1, z1, z0, z0 },
                east,
                side,
                north,
                end,
                1F,
                0F,
                0F);
            face(
                consumer,
                new float[] { x1, x1, x0, x0 },
                top,
                new float[] { z0, z0, z0, z0 },
                north,
                side,
                west,
                end,
                0F,
                0F,
                -1F);
            face(
                consumer,
                new float[] { x0, x0, x0, x0 },
                top,
                new float[] { z0, z0, z1, z1 },
                west,
                side,
                south,
                end,
                -1F,
                0F,
                0F);
            face(
                consumer,
                new float[] { x0, x0, x1, x1 },
                top,
                new float[] { z1, z1, z1, z1 },
                south,
                side,
                south + width,
                end,
                0F,
                0F,
                1F);
            face(
                consumer,
                new float[] { x1, x1, x0, x0 },
                new float[] { y1, y1, y1, y1 },
                new float[] { z1, z0, z0, z1 },
                north,
                v,
                west,
                side,
                0F,
                1F,
                0F);
            face(
                consumer,
                new float[] { x0, x0, x1, x1 },
                new float[] { y0, y0, y0, y0 },
                new float[] { z1, z0, z0, z1 },
                west + width,
                v,
                west,
                side,
                0F,
                -1F,
                0F);
        }

        private void face(QuadConsumer consumer, float[] x, float[] y, float[] z, float u0, float v0, float u1,
            float v1, float normalX, float normalY, float normalZ) {
            float insetU = u1 > u0 ? TEXTURE_INSET : -TEXTURE_INSET;
            float left = u0 + insetU, right = u1 - insetU, top = v0 + TEXTURE_INSET, bottom = v1 - TEXTURE_INSET;
            float[] tiltedY = new float[4], tiltedZ = new float[4];
            for (int i = 0; i < 4; i++) {
                tiltedY[i] = originY + y[i] * cos + z[i] * sin;
                tiltedZ[i] = originZ + z[i] * cos - y[i] * sin;
            }
            consumer.accept(
                x,
                tiltedY,
                tiltedZ,
                new float[] { left, left, right, right },
                new float[] { top, bottom, bottom, top },
                normalX,
                normalY * cos + normalZ * sin,
                normalZ * cos - normalY * sin);
        }
    }

    private static final class Ring extends Shape {

        private final float topY, topRadius, bottomY, bottomRadius;
        private int columns, rows;
        private float centerX, centerZ;
        private boolean top, bottom;

        Ring(float topY, float topRadius, float bottomY, float bottomRadius) {
            this.topY = topY;
            this.topRadius = topRadius;
            this.bottomY = bottomY;
            this.bottomRadius = bottomRadius;
        }

        Ring texture(int u, int v, int columns, int rows) {
            this.u = u;
            this.v = v;
            this.columns = columns;
            this.rows = rows;
            return this;
        }

        Ring top() {
            top = true;
            return this;
        }

        Ring bottom() {
            bottom = true;
            return this;
        }

        Ring at(float x, float z) {
            centerX = x;
            centerZ = z;
            return this;
        }

        @Override
        void emit(QuadConsumer consumer) {
            float[] topX = cornersX(topRadius), topZ = cornersZ(topRadius);
            float[] bottomX = cornersX(bottomRadius), bottomZ = cornersZ(bottomRadius);
            float width = (float) columns / RING_SIDES;
            float v0 = v + (top || bottom ? 1 : 0) + TEXTURE_INSET;
            float v1 = v0 + rows - TEXTURE_INSET * 2F;
            float slope = (bottomRadius - topRadius) / (topY - bottomY);
            float length = (float) Math.sqrt(1F + slope * slope);
            for (int left = 0; left < RING_SIDES; left++) {
                int right = (left + RING_SIDES - 1) % RING_SIDES;
                double angle = Math.toRadians(360.0 / RING_SIDES * left);
                float u0 = u + left * width + TEXTURE_INSET;
                float u1 = u0 + width - TEXTURE_INSET * 2F;
                consumer.accept(
                    new float[] { topX[left], bottomX[left], bottomX[right], topX[right] },
                    new float[] { topY, bottomY, bottomY, topY },
                    new float[] { topZ[left], bottomZ[left], bottomZ[right], topZ[right] },
                    new float[] { u0, u0, u1, u1 },
                    new float[] { v0, v1, v1, v0 },
                    (float) Math.sin(angle) / length,
                    slope / length,
                    (float) -Math.cos(angle) / length);
            }
            if (top) cap(consumer, topX, topZ, topY, u, true);
            if (bottom) cap(consumer, bottomX, bottomZ, bottomY, u + 1, false);
        }

        private void cap(QuadConsumer consumer, float[] cornerX, float[] cornerZ, float y, int column, boolean up) {
            float texelU = column + 0.5F, texelV = v + 0.5F;
            for (int[] quad : CAP_QUADS) {
                float[] x = new float[4], z = new float[4];
                for (int i = 0; i < 4; i++) {
                    int corner = quad[up ? 3 - i : i];
                    x[i] = cornerX[corner];
                    z[i] = cornerZ[corner];
                }
                consumer.accept(
                    x,
                    new float[] { y, y, y, y },
                    z,
                    new float[] { texelU, texelU, texelU, texelU },
                    new float[] { texelV, texelV, texelV, texelV },
                    0F,
                    up ? 1F : -1F,
                    0F);
            }
        }

        private float[] cornersX(float radius) {
            float[] corners = new float[RING_SIDES];
            for (int i = 0; i < RING_SIDES; i++)
                corners[i] = centerX + (float) Math.sin(cornerAngle(i)) * cornerRadius(radius);
            return corners;
        }

        private float[] cornersZ(float radius) {
            float[] corners = new float[RING_SIDES];
            for (int i = 0; i < RING_SIDES; i++)
                corners[i] = centerZ - (float) Math.cos(cornerAngle(i)) * cornerRadius(radius);
            return corners;
        }

        private static double cornerAngle(int corner) {
            return Math.PI * (2 * corner + 1) / RING_SIDES;
        }

        private static float cornerRadius(float radius) {
            return radius / (float) Math.cos(Math.PI / RING_SIDES);
        }
    }
}
