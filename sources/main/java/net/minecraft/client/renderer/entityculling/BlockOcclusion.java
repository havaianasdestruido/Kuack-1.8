package net.minecraft.client.renderer.entityculling;

/**
 * Testable abstraction over "is the block at (x, y, z) opaque enough to block
 * line of sight". Production wraps {@link net.minecraft.world.World}; benchmarks
 * supply a fake grid. Kept allocation-free on the hot path: implementations
 * should reuse any scratch objects (e.g. a {@code MutableBlockPos}) between
 * calls.
 */
public interface BlockOcclusion {

    /**
     * @return {@code true} if the block at the given block coordinates blocks
     *         line of sight (i.e. it would hide an entity/tile entity behind
     *         it).
     */
    boolean isOpaque(int x, int y, int z);

}
