package net.lax1dude.eaglercraft.v1_8;

/**
 * Copyright (c) 2022-2026 lax1dude, ayunami2000, Kuack contributors. All Rights Reserved.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT
 * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 */

/**
 * Pure decision for the Bare Metal {@code reducedFarTick} sub-toggle,
 * consumed by {@code World.updateEntities()}.
 *
 * <p>
 * This class deliberately has no imports and takes only primitives, so the
 * exact production decision can be compiled and benchmarked standalone
 * ({@code perfbench/src/perfbench/ReducedFarTickBench.java}) without the
 * whole client, and unit-checked exhaustively. All entity classification
 * (who is the local player, who is "critical") happens in {@code World},
 * which passes the resulting booleans in.
 *
 * <h2>Rule</h2>
 * <ul>
 * <li>Toggle OFF: everything ticks, exactly as vanilla. The caller does not
 * even compute a distance in that case, so OFF is behaviourally identical
 * (one boolean test per entity).</li>
 * <li>Local player and critical entities: always tick (see
 * {@code World.isCriticalFarEntity} for the critical set and why).</li>
 * <li>Entities at most {@code BareMetal.FAR_TICK_DISTANCE_SQ} (32 blocks,
 * squared, no sqrt) from the local player: always tick.</li>
 * <li>Farther entities: tick once every {@code BareMetal.FAR_TICK_INTERVAL}
 * ticks, on a per-entity phase derived from the entity id, so the far
 * population is spread over all phases instead of synchronising into one
 * spike tick every interval.</li>
 * </ul>
 *
 * <h2>Client only, never the integrated server</h2>
 * {@code World.updateEntities()} runs on both sides: the client
 * ({@code WorldClient}, {@code isRemote == true}, called from
 * {@code Minecraft.runTick}) and the integrated server
 * ({@code WorldServer}, {@code isRemote == false}, called from
 * {@code MinecraftServer.tick}, in a separate worker context that has no
 * {@code GameSettings} and no local player). The caller gates on
 * {@code isRemote}, so the authoritative simulation -- mob AI, damage,
 * drops, despawning, redstone scheduled updates (which are not in this
 * loop at all) and tile entities -- is never touched by this toggle, in
 * singleplayer or on a remote server. Only the local client's per-entity
 * update (client physics/animation and the interpolation steps that
 * consume server position packets) is reduced.
 *
 * <h2>Gameplay effect when ON (documented, "too bad" by design)</h2>
 * <ul>
 * <li>Far mobs/items/vehicles update at quarter rate on this client: they
 * visibly move in slow motion / stepping (one update, then three frozen
 * ticks), and their client interpolation toward server positions catches
 * up at quarter rate, so a far entity can lag behind its true server
 * position and then jump. Anything that comes within 32 blocks resumes
 * full-rate ticking immediately.</li>
 * <li>{@code ticksExisted} also advances at quarter rate for far entities
 * (it is incremented inside the skipped update), so age-based client
 * animation/effects on far entities run slow. Server-side age, despawn
 * and lifetimes are unaffected.</li>
 * <li>Tile entities are NOT reduced: client tile ticking drives visual
 * state machines that assume every-tick updates (piston progress, chest
 * lid, beacon, furnace flame), their count is usually far below the
 * entity count, and on the integrated server they are gameplay (furnace,
 * hopper, brewing). Keeping them out removes any risk to smelting/
 * redstone-adjacent behaviour; redstone itself runs on scheduled block
 * updates, which this toggle does not touch.</li>
 * <li>Other players always tick, as do mounts/vehicles carrying any
 * player, recently-hurt living entities, projectiles, primed TNT,
 * falling blocks and fishing hooks: short-lived or timing-critical
 * entities whose quarter-rate update would be plainly wrong (an arrow
 * frozen mid-flight, a TNT fuse running 4x long).</li>
 * </ul>
 */
public final class ReducedFarTick {

	private ReducedFarTick() {
	}

	/**
	 * Phase in {@code [0, interval)} for an entity. Entity ids are handed
	 * out sequentially, so {@code id & (interval - 1)} alone would already
	 * spread a sequentially-spawned population evenly; the xor-fold also
	 * spreads ids that arrive in strides of {@code interval} (e.g. every
	 * fourth spawn being the same kind), which would otherwise all land on
	 * one phase. {@code interval} must be a power of two
	 * (the production value is 4).
	 */
	public static int phase(int entityId, int interval) {
		int h = entityId ^ (entityId >>> 16);
		h ^= h >>> 8;
		return h & (interval - 1);
	}

	/**
	 * Whether a far entity's phase comes up on {@code worldTick}. Uses the
	 * world's total time, which advances once per tick on the client
	 * (synced from the server), so no extra counter state is kept and the
	 * OFF path writes nothing.
	 */
	public static boolean isPhaseTick(int entityId, long worldTick, int interval) {
		return (worldTick & (interval - 1)) == phase(entityId, interval);
	}

	/**
	 * The whole decision. Allocation-free, no sqrt: the caller passes the
	 * squared distance to the local player.
	 *
	 * @param enabled     master + sub-toggle effective (see
	 *                    {@code BareMetal.isReducedFarTickEnabled}); when
	 *                    false this always returns true
	 * @param localPlayer entity is the local player (never reduced)
	 * @param critical    entity is in the always-tick critical set
	 * @param distSq      squared distance from the local player, blocks^2
	 * @param farDistSq   {@code BareMetal.FAR_TICK_DISTANCE_SQ}; passed in
	 *                    (like {@code interval}) so this class stays
	 *                    import-free and compilable/benchmarkable alone
	 * @param entityId    {@code Entity.getEntityId()}, for the phase
	 * @param worldTick   {@code World.getTotalWorldTime()}
	 * @param interval    {@code BareMetal.FAR_TICK_INTERVAL} (power of two)
	 */
	public static boolean shouldTick(boolean enabled, boolean localPlayer, boolean critical, double distSq,
			double farDistSq, int entityId, long worldTick, int interval) {
		if (!enabled || localPlayer || critical) {
			return true;
		}
		if (distSq <= farDistSq) {
			return true;
		}
		return isPhaseTick(entityId, worldTick, interval);
	}
}
