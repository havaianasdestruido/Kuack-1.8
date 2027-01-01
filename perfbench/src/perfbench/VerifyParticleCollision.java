package perfbench;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;

/**
 * Differential test for the exact collision-query optimization
 * (HOTSPOTS.md item 0): {@code World.getCollidingBoundingBoxes} now reuses
 * depth-guarded scratch, hoists the stationary world-border bounds, resolves
 * each column's chunk once, and inlines the nearby-entity pass into a
 * caller-owned scratch list; {@code Entity.moveEntity} queries through
 * per-entity scratch lists. The result must be identical: same boxes, same
 * order, bit-for-bit.
 *
 * <p>{@link #oldGetCollidingBoundingBoxes} is a verbatim transcription of the
 * pre-change algorithm (fresh ArrayList/MutableBlockPos per call, per-column
 * {@code worldborder.contains}, per-block {@code World.getBlockState},
 * {@code getEntitiesWithinAABBExcludingEntity} for the entity pass). Every
 * randomized case compares it against both the public API and the scratch
 * API, including the {@code isOutsideBorder} side effect. Scenarios: default
 * border over stub terrain + multi-box blocks (stairs/fence/cauldron/hopper/
 * pane/slab/...), a small stationary border, a moving border (the
 * non-hoisted branch), nearby boats/items (entity collision boxes, riding
 * flags), unloaded columns, out-of-range y, forced re-entrancy-fallback
 * branches, and {@code moveEntity} itself (scratch path vs forced-fallback
 * path, including step-up).
 *
 * Run: {@code ./perfbench/run_bench.sh perfbench.VerifyParticleCollision}
 */
public final class VerifyParticleCollision {
    private static long checks;
    private static long failures;

    /** Verbatim transcription of the pre-change World.getCollidingBoundingBoxes. */
    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static List<AxisAlignedBB> oldGetCollidingBoundingBoxes(World world, Entity entityIn, AxisAlignedBB bb) {
        ArrayList arraylist = new ArrayList();
        int i = MathHelper.floor_double(bb.minX);
        int j = MathHelper.floor_double(bb.maxX + 1.0D);
        int k = MathHelper.floor_double(bb.minY);
        int l = MathHelper.floor_double(bb.maxY + 1.0D);
        int i1 = MathHelper.floor_double(bb.minZ);
        int j1 = MathHelper.floor_double(bb.maxZ + 1.0D);
        WorldBorder worldborder = world.getWorldBorder();
        boolean flag = entityIn.isOutsideBorder();
        boolean flag1 = world.isInsideBorder(worldborder, entityIn);
        IBlockState iblockstate = Blocks.stone.getDefaultState();
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int k1 = i; k1 < j; ++k1) {
            for (int l1 = i1; l1 < j1; ++l1) {
                if (world.isBlockLoaded(blockpos$mutableblockpos.func_181079_c(k1, 64, l1))) {
                    if (flag && flag1) {
                        entityIn.setOutsideBorder(false);
                    } else if (!flag && !flag1) {
                        entityIn.setOutsideBorder(true);
                    }
                    boolean inBorder = worldborder.contains((BlockPos) blockpos$mutableblockpos) || !flag1;

                    for (int i2 = k - 1; i2 < l; ++i2) {
                        blockpos$mutableblockpos.func_181079_c(k1, i2, l1);
                        IBlockState iblockstate1 = inBorder ? world.getBlockState(blockpos$mutableblockpos)
                                : iblockstate;

                        iblockstate1.getBlock().addCollisionBoxesToList(world, blockpos$mutableblockpos, iblockstate1,
                                bb, arraylist, entityIn);
                    }
                }
            }
        }

        double d0 = 0.25D;
        List list = world.getEntitiesWithinAABBExcludingEntity(entityIn, bb.expand(d0, d0, d0));

        for (int j2 = 0; j2 < list.size(); ++j2) {
            if (entityIn.riddenByEntity != list && entityIn.ridingEntity != list) {
                AxisAlignedBB axisalignedbb = ((Entity) list.get(j2)).getCollisionBoundingBox();
                if (axisalignedbb != null && axisalignedbb.intersectsWith(bb)) {
                    arraylist.add(axisalignedbb);
                }

                axisalignedbb = entityIn.getCollisionBox((Entity) list.get(j2));
                if (axisalignedbb != null && axisalignedbb.intersectsWith(bb)) {
                    arraylist.add(axisalignedbb);
                }
            }
        }

        return arraylist;
    }

    private static boolean sameBoxes(List<AxisAlignedBB> a, List<AxisAlignedBB> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); ++i) {
            AxisAlignedBB x = a.get(i);
            AxisAlignedBB y = b.get(i);
            if (Double.doubleToRawLongBits(x.minX) != Double.doubleToRawLongBits(y.minX)
                    || Double.doubleToRawLongBits(x.minY) != Double.doubleToRawLongBits(y.minY)
                    || Double.doubleToRawLongBits(x.minZ) != Double.doubleToRawLongBits(y.minZ)
                    || Double.doubleToRawLongBits(x.maxX) != Double.doubleToRawLongBits(y.maxX)
                    || Double.doubleToRawLongBits(x.maxY) != Double.doubleToRawLongBits(y.maxY)
                    || Double.doubleToRawLongBits(x.maxZ) != Double.doubleToRawLongBits(y.maxZ)) {
                return false;
            }
        }
        return true;
    }

    private static void fail(String what, AxisAlignedBB bb, List<AxisAlignedBB> expected, List<AxisAlignedBB> actual) {
        ++failures;
        if (failures <= 10) {
            System.out.println("MISMATCH " + what + " bb=" + bb + " expected=" + expected + " actual=" + actual);
        }
    }

    /**
     * One differential case: old algorithm vs public API vs scratch API, each
     * starting from the same probe position / outside-border flag, comparing
     * the box list bit-for-bit and the outside-border side effect.
     */
    private static void compareCase(WorldStub world, Entity probe, AxisAlignedBB bb, double probeX, double probeY,
            double probeZ, boolean outsideBorder, List<AxisAlignedBB> scratchBoxes, List<Entity> scratchEntities) {
        probe.setPosition(probeX, probeY, probeZ);
        probe.setOutsideBorder(outsideBorder);
        List<AxisAlignedBB> expected = oldGetCollidingBoundingBoxes(world, probe, bb);
        boolean expectedOutside = probe.isOutsideBorder();

        probe.setPosition(probeX, probeY, probeZ);
        probe.setOutsideBorder(outsideBorder);
        List<AxisAlignedBB> actual = world.getCollidingBoundingBoxes(probe, bb);
        ++checks;
        if (!sameBoxes(expected, actual) || probe.isOutsideBorder() != expectedOutside) {
            fail("public API", bb, expected, actual);
        }

        // Pre-fill the scratch lists: the query must clear them, and must
        // leave the entity scratch cleared afterwards.
        scratchBoxes.clear();
        scratchBoxes.add(new AxisAlignedBB(-999, -999, -999, -998, -998, -998));
        scratchEntities.clear();
        scratchEntities.add(probe);
        probe.setPosition(probeX, probeY, probeZ);
        probe.setOutsideBorder(outsideBorder);
        List<AxisAlignedBB> into = world.getCollidingBoundingBoxesInto(probe, bb, scratchBoxes, scratchEntities);
        ++checks;
        if (into != scratchBoxes || !sameBoxes(expected, into) || probe.isOutsideBorder() != expectedOutside
                || !scratchEntities.isEmpty()) {
            fail("scratch API", bb, expected, into);
        }
    }

    private static AxisAlignedBB randomBox(Random rng, double cx, double cy, double cz, double spread) {
        double x = cx + (rng.nextDouble() * 2.0D - 1.0D) * spread;
        double y = cy + (rng.nextDouble() * 2.0D - 1.0D) * spread;
        double z = cz + (rng.nextDouble() * 2.0D - 1.0D) * spread;
        double w;
        double h;
        switch (rng.nextInt(4)) {
            case 0: // particle
                w = 0.2D;
                h = 0.2D;
                break;
            case 1: // item
                w = 0.25D;
                h = 0.25D;
                break;
            case 2: // player
                w = 0.6D;
                h = 1.8D;
                break;
            default:
                w = 0.1D + rng.nextDouble() * 2.9D;
                h = 0.1D + rng.nextDouble() * 2.9D;
                break;
        }
        return new AxisAlignedBB(x - w / 2.0D, y, z - w / 2.0D, x + w / 2.0D, y + h, z + w / 2.0D);
    }

    private static void place(WorldStub world, Block block, int x, int y, int z) {
        world.getChunkFromBlockCoords(new BlockPos(x, y, z)).setBlockState(new BlockPos(x, y, z),
                block.getDefaultState());
        ++checks;
        if (world.getBlockState(new BlockPos(x, y, z)).getBlock() != block) {
            ++failures;
            System.out.println("SETUP FAILURE placing " + block + " at " + x + "," + y + "," + z);
        }
    }

    public static void main(String[] args) throws Exception {
        BenchBootstrap.register();
        WorldStub world = new WorldStub(4242L);
        ((ChunkProviderStub) world.getChunkProvider()).preload(0, 0, 2);

        // Multi-box / neighbour-reading blocks around the probe area.
        Block[] special = { Blocks.stone_stairs, Blocks.oak_fence, Blocks.cauldron, Blocks.hopper, Blocks.glass_pane,
                Blocks.stone_slab, Blocks.soul_sand, Blocks.snow_layer, Blocks.brewing_stand, Blocks.anvil,
                Blocks.enchanting_table, Blocks.oak_fence_gate, Blocks.oak_stairs, Blocks.nether_brick_fence };
        for (int i = 0; i < special.length; ++i) {
            place(world, special[i], 4 + (i % 7), 64 + (i / 7), 4 + (i % 5));
            place(world, special[i], 20 - (i % 7), 66, 20 - (i % 5));
        }

        // Nearby entities with collision boxes (boats) and without (items).
        EntityBoat boat1 = new EntityBoat(world, 8.5D, 64.0D, 8.5D);
        EntityBoat boat2 = new EntityBoat(world, 10.5D, 65.0D, 7.5D);
        EntityItem nearItem = new EntityItem(world, 9.5D, 64.5D, 9.5D, new ItemStack(Items.stick));
        world.spawnEntityInWorld(boat1);
        world.spawnEntityInWorld(boat2);
        world.spawnEntityInWorld(nearItem);

        EntityItem probe = new EntityItem(world, 8.5D, 70.0D, 8.5D, new ItemStack(Items.stick));
        EntityBoat boatProbe = new EntityBoat(world, 8.5D, 70.0D, 8.5D);
        List<AxisAlignedBB> scratchBoxes = new ArrayList<AxisAlignedBB>();
        List<Entity> scratchEntities = new ArrayList<Entity>();
        Random rng = new Random(20270101L);

        // Comparator sensitivity: a corrupted copy must be detected.
        List<AxisAlignedBB> probeList = world.getCollidingBoundingBoxes(probe,
                new AxisAlignedBB(8.0D, 60.0D, 8.0D, 9.0D, 68.0D, 9.0D));
        List<AxisAlignedBB> corrupted = new ArrayList<AxisAlignedBB>(probeList);
        if (!corrupted.isEmpty()) {
            AxisAlignedBB b0 = corrupted.get(0);
            corrupted.set(0, new AxisAlignedBB(b0.minX, b0.minY, b0.minZ, b0.maxX, b0.maxY, b0.maxZ + 1.0D));
        } else {
            corrupted.add(new AxisAlignedBB(0, 0, 0, 1, 1, 1));
        }
        ++checks;
        if (sameBoxes(probeList, corrupted)) {
            ++failures;
            System.out.println("SENSITIVITY FAILURE: comparator missed a corrupted box");
        }

        // 1. Default (huge, stationary) border: terrain, special blocks,
        //    unloaded columns, out-of-range y.
        for (int t = 0; t < 6000; ++t) {
            AxisAlignedBB bb = randomBox(rng, 8.0D, 64.0D, 8.0D, 14.0D);
            compareCase(world, probe, bb, 8.5D, 70.0D, 8.5D, rng.nextBoolean(), scratchBoxes, scratchEntities);
        }
        for (int t = 0; t < 1000; ++t) {
            AxisAlignedBB bb = randomBox(rng, 8.0D, rng.nextBoolean() ? -3.0D : 254.0D, 8.0D, 6.0D);
            compareCase(world, probe, bb, 8.5D, 70.0D, 8.5D, rng.nextBoolean(), scratchBoxes, scratchEntities);
        }
        for (int t = 0; t < 1000; ++t) { // far outside the preloaded chunks
            AxisAlignedBB bb = randomBox(rng, 200.0D, 64.0D, -200.0D, 20.0D);
            compareCase(world, probe, bb, 200.5D, 70.0D, -200.5D, rng.nextBoolean(), scratchBoxes, scratchEntities);
        }

        // 2. Nearby-entity pass: boat probe (getCollisionBox non-null),
        //    riding/ridden flags set (the always-true vanilla condition).
        boatProbe.ridingEntity = boat1;
        boatProbe.riddenByEntity = boat2;
        for (int t = 0; t < 2000; ++t) {
            AxisAlignedBB bb = randomBox(rng, 9.0D, 64.5D, 8.5D, 3.0D);
            compareCase(world, boatProbe, bb, 9.0D, 65.0D, 8.5D, rng.nextBoolean(), scratchBoxes, scratchEntities);
            compareCase(world, probe, bb, 9.0D, 65.0D, 8.5D, rng.nextBoolean(), scratchBoxes, scratchEntities);
        }
        boatProbe.ridingEntity = null;
        boatProbe.riddenByEntity = null;

        // 3. Small stationary border: columns inside, outside and straddling
        //    the edge, probe inside/outside, both outside-border flags.
        world.getWorldBorder().setCenter(8.0D, 8.0D);
        world.getWorldBorder().setTransition(20.0D);
        for (int t = 0; t < 4000; ++t) {
            AxisAlignedBB bb = randomBox(rng, 8.0D, 64.0D, 8.0D, 16.0D);
            double px = 8.0D + (rng.nextDouble() * 2.0D - 1.0D) * 16.0D;
            double pz = 8.0D + (rng.nextDouble() * 2.0D - 1.0D) * 16.0D;
            compareCase(world, probe, bb, px, 70.0D, pz, rng.nextBoolean(), scratchBoxes, scratchEntities);
        }

        // 4. Moving border: the non-hoisted per-column contains() branch.
        //    Near-zero growth rate so the diameter cannot cross a column edge
        //    between the old and new calls of one case.
        world.getWorldBorder().setTransition(20.0D, 20.001D, 600000L);
        for (int t = 0; t < 1000; ++t) {
            AxisAlignedBB bb = randomBox(rng, 8.0D, 64.0D, 8.0D, 16.0D);
            double px = 8.0D + (rng.nextDouble() * 2.0D - 1.0D) * 16.0D;
            double pz = 8.0D + (rng.nextDouble() * 2.0D - 1.0D) * 16.0D;
            compareCase(world, probe, bb, px, 70.0D, pz, rng.nextBoolean(), scratchBoxes, scratchEntities);
        }
        world.getWorldBorder().setCenter(0.0D, 0.0D);
        world.getWorldBorder().setTransition(6.0E7D);

        // 5. Forced re-entrancy fallback: pretend a query is already in
        //    flight on this world; both APIs must take the fresh-allocation
        //    branch and still match the old algorithm.
        Field depth = World.class.getDeclaredField("collisionScratchDepth");
        depth.setAccessible(true);
        depth.setInt(world, 1);
        try {
            for (int t = 0; t < 500; ++t) {
                AxisAlignedBB bb = randomBox(rng, 8.0D, 64.0D, 8.0D, 10.0D);
                compareCase(world, probe, bb, 8.5D, 70.0D, 8.5D, rng.nextBoolean(), scratchBoxes, scratchEntities);
            }
        } finally {
            depth.setInt(world, 0);
        }

        // 6. moveEntity: scratch path vs forced-fallback path, same start,
        //    sequence of moves (scratch lists refilled each time), with and
        //    without step height, comparing position/box/flags bit-for-bit.
        Field inUse = Entity.class.getDeclaredField("collisionScratchInUse");
        inUse.setAccessible(true);
        for (int t = 0; t < 800; ++t) {
            double sx = 4.0D + rng.nextDouble() * 10.0D;
            double sy = 62.0D + rng.nextDouble() * 8.0D;
            double sz = 4.0D + rng.nextDouble() * 10.0D;
            float step = rng.nextBoolean() ? 0.6F : 0.0F;
            EntityItem a = new EntityItem(world, sx, sy, sz, new ItemStack(Items.stick));
            EntityItem b = new EntityItem(world, sx, sy, sz, new ItemStack(Items.stick));
            a.motionX = a.motionY = a.motionZ = 0.0D;
            b.motionX = b.motionY = b.motionZ = 0.0D;
            a.stepHeight = step;
            b.stepHeight = step;
            a.onGround = b.onGround = rng.nextBoolean();
            inUse.setBoolean(b, true); // force b onto the allocating fallback
            for (int m = 0; m < 5; ++m) {
                double dx = (rng.nextDouble() * 2.0D - 1.0D) * 0.9D;
                double dy = (rng.nextDouble() * 2.0D - 1.0D) * 0.9D;
                double dz = (rng.nextDouble() * 2.0D - 1.0D) * 0.9D;
                a.moveEntity(dx, dy, dz);
                b.moveEntity(dx, dy, dz);
                ++checks;
                AxisAlignedBB ba = a.getEntityBoundingBox();
                AxisAlignedBB bb2 = b.getEntityBoundingBox();
                if (Double.doubleToRawLongBits(a.posX) != Double.doubleToRawLongBits(b.posX)
                        || Double.doubleToRawLongBits(a.posY) != Double.doubleToRawLongBits(b.posY)
                        || Double.doubleToRawLongBits(a.posZ) != Double.doubleToRawLongBits(b.posZ)
                        || !sameBoxes(java.util.Collections.singletonList(ba),
                                java.util.Collections.singletonList(bb2))
                        || a.onGround != b.onGround || a.isCollided != b.isCollided
                        || a.isCollidedHorizontally != b.isCollidedHorizontally
                        || a.isCollidedVertically != b.isCollidedVertically) {
                    ++failures;
                    if (failures <= 10) {
                        System.out.println("MISMATCH moveEntity trial=" + t + " move=" + m + " a=(" + a.posX + ","
                                + a.posY + "," + a.posZ + ") b=(" + b.posX + "," + b.posY + "," + b.posZ + ")");
                    }
                    break;
                }
            }
        }

        System.out.println("checks=" + checks + " failures=" + failures);
        System.out.println("allocations/call by code count: public API 4 -> 2 (result list + expanded AABB;"
                + " MutableBlockPos + entity list now scratch), moveEntity sweep 4 -> 1 (expanded AABB only;"
                + " result/entity lists are per-entity scratch), plus one AxisAlignedBB per colliding block"
                + " from Block.addCollisionBoxesToList, unchanged");
        if (failures != 0) {
            throw new AssertionError("collision query behaviour changed");
        }
    }
}
