package perfbench;

import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;

import net.lax1dude.eaglercraft.v1_8.ReducedFarTick;

/**
 * Deterministic harness for Bare Metal reduced far tick
 * ({@code net.lax1dude.eaglercraft.v1_8.ReducedFarTick}, consumed by
 * {@code World.updateEntities()}).
 *
 * <p>
 * The decision class is import-free by design, so this bench compiles and
 * runs standalone against the exact production code, no full client build:
 *
 * <pre>
 * JAVA_HOME=~/workspace/kuack-1.8-opt/jdk
 * $JAVA_HOME/bin/javac -d /tmp/fartick-bench \
 *   sources/main/java/net/lax1dude/eaglercraft/v1_8/ReducedFarTick.java \
 *   perfbench/src/perfbench/ReducedFarTickBench.java
 * $JAVA_HOME/bin/java -cp /tmp/fartick-bench perfbench.ReducedFarTickBench \
 *   docs/perf/reduced-far-tick.json
 * </pre>
 *
 * <p>
 * Workload (fixed seed, stated explicitly): 4,000 synthetic entities --
 * 1 local player, 1,000 near (4-32 blocks), 99 far-but-critical
 * (33-128 blocks), 2,900 far (33-128 blocks) -- over 400 ticks. Counts
 * entity ticks executed OFF vs ON, the per-tick distribution ON (spike
 * check), phase balance for sequential ids and for stride-4 ids (the case
 * that would synchronise a naive {@code id & 3} phase), and the decision
 * cost in ns/op (median of rounds). Constants mirror
 * {@code BareMetal.FAR_TICK_INTERVAL} / {@code FAR_TICK_DISTANCE_SQ};
 * tests/test_bare_metal_reduced_far_tick.py pins them together.
 *
 * <p>
 * This measures ticks avoided and decision cost, not browser FPS: how
 * much wall time a skipped entity tick saves depends on the entity mix
 * in a real world.
 */
public final class ReducedFarTickBench {

	private static final int INTERVAL = 4; // BareMetal.FAR_TICK_INTERVAL
	private static final double FAR_DIST_SQ = 32.0D * 32.0D; // BareMetal.FAR_TICK_DISTANCE_SQ

	private static final int NEAR = 1000;
	private static final int FAR_CRITICAL = 99;
	private static final int FAR = 2900;
	private static final int TICKS = 400;

	private ReducedFarTickBench() {
	}

	/** Deterministic LCG, same family as the JS benches. */
	private static final class Rng {
		private int s;

		Rng(int seed) {
			this.s = seed;
		}

		double next() {
			this.s = this.s * 1664525 + 1013904223;
			return (this.s >>> 8) / 16777216.0D;
		}
	}

	public static void main(String[] args) throws IOException {
		String outPath = args.length > 0 ? args[0] : "docs/perf/reduced-far-tick.json";
		int n = 1 + NEAR + FAR_CRITICAL + FAR;
		double[] distSq = new double[n];
		boolean[] critical = new boolean[n];
		boolean[] localPlayer = new boolean[n];
		int[] ids = new int[n];
		Rng rng = new Rng(0x5eed);
		int idx = 0;
		localPlayer[idx] = true;
		distSq[idx] = 0.0D;
		ids[idx] = 100000;
		idx++;
		for (int i = 0; i < NEAR; i++, idx++) {
			double d = 4.0D + rng.next() * 28.0D; // 4..32 blocks: always tick
			distSq[idx] = d * d;
			ids[idx] = 100000 + idx;
		}
		for (int i = 0; i < FAR_CRITICAL; i++, idx++) {
			double d = 33.0D + rng.next() * 95.0D;
			distSq[idx] = d * d;
			critical[idx] = true;
			ids[idx] = 100000 + idx;
		}
		for (int i = 0; i < FAR; i++, idx++) {
			double d = 33.0D + rng.next() * 95.0D; // 33..128 blocks: 1-in-4
			distSq[idx] = d * d;
			ids[idx] = 100000 + idx;
		}

		// ---- equivalence / rule checks (fail loudly) ----
		long offTicks = countTicks(false, distSq, critical, localPlayer, ids, null);
		if (offTicks != (long) n * TICKS) {
			throw new AssertionError("OFF must tick everything: " + offTicks + " != " + ((long) n * TICKS));
		}
		int[] perTickOn = new int[TICKS];
		long onTicks = countTicks(true, distSq, critical, localPlayer, ids, perTickOn);
		long expectedOn = (long) (1 + NEAR + FAR_CRITICAL) * TICKS + (long) FAR * (TICKS / INTERVAL);
		if (onTicks != expectedOn) {
			throw new AssertionError("ON ticks " + onTicks + " != expected " + expectedOn);
		}
		// boundary: exactly 32 blocks ticks every tick; just beyond is 1-in-4
		for (long t = 0; t < TICKS; t++) {
			if (!ReducedFarTick.shouldTick(true, false, false, FAR_DIST_SQ, FAR_DIST_SQ, 7, t, INTERVAL)) {
				throw new AssertionError("entity at exactly 32 blocks must always tick");
			}
		}
		int boundaryFar = 0;
		for (long t = 0; t < TICKS; t++) {
			if (ReducedFarTick.shouldTick(true, false, false, FAR_DIST_SQ + 1.0D, FAR_DIST_SQ, 7, t, INTERVAL)) {
				boundaryFar++;
			}
		}
		if (boundaryFar != TICKS / INTERVAL) {
			throw new AssertionError("entity just beyond 32 blocks must tick 1-in-4: " + boundaryFar);
		}

		int maxPerTick = 0;
		int minPerTick = Integer.MAX_VALUE;
		for (int c : perTickOn) {
			maxPerTick = Math.max(maxPerTick, c);
			minPerTick = Math.min(minPerTick, c);
		}
		double meanPerTick = (double) onTicks / TICKS;

		// ---- phase balance: sequential ids and stride-4 ids ----
		int[] phaseSeq = phaseCounts(100000, 1, FAR);
		int[] phaseStride4 = phaseCounts(100000, 4, FAR);

		// ---- decision cost ----
		double nsOff = decisionNsPerOp(false, distSq, critical, localPlayer, ids);
		double nsOn = decisionNsPerOp(true, distSq, critical, localPlayer, ids);

		double reductionPct = 100.0D * (1.0D - (double) onTicks / (double) offTicks);
		System.out.printf("entities=%d ticks=%d off=%d on=%d reduction=%.1f%%%n", n, TICKS, offTicks, onTicks,
				reductionPct);
		System.out.printf("per-tick ON: mean=%.1f min=%d max=%d (OFF: %d every tick)%n", meanPerTick, minPerTick,
				maxPerTick, n);
		System.out.printf("phase counts sequential ids: %s%n", Arrays.toString(phaseSeq));
		System.out.printf("phase counts stride-4 ids:   %s%n", Arrays.toString(phaseStride4));
		System.out.printf("decision ns/op: OFF=%.2f ON=%.2f%n", nsOff, nsOn);

		String json = "{\n"
				+ "  \"bench\": \"ReducedFarTickBench\",\n"
				+ "  \"workload\": {\"entities\": " + n + ", \"localPlayer\": 1, \"near_le_32_blocks\": " + NEAR
				+ ", \"far_critical\": " + FAR_CRITICAL + ", \"far_33_to_128_blocks\": " + FAR
				+ ", \"ticks\": " + TICKS + ", \"interval\": " + INTERVAL + ", \"far_distance_blocks\": 32},\n"
				+ "  \"entity_ticks_off\": " + offTicks + ",\n"
				+ "  \"entity_ticks_on\": " + onTicks + ",\n"
				+ "  \"entity_tick_reduction_pct\": " + round1(reductionPct) + ",\n"
				+ "  \"per_tick_on\": {\"mean\": " + round1(meanPerTick) + ", \"min\": " + minPerTick
				+ ", \"max\": " + maxPerTick + ", \"off_every_tick\": " + n + "},\n"
				+ "  \"phase_counts_sequential_ids\": " + Arrays.toString(phaseSeq) + ",\n"
				+ "  \"phase_counts_stride4_ids\": " + Arrays.toString(phaseStride4) + ",\n"
				+ "  \"decision_ns_per_op\": {\"off\": " + round2(nsOff) + ", \"on\": " + round2(nsOn) + "},\n"
				+ "  \"checks\": \"OFF ticks everything; near/player/critical every tick; far exactly 1-in-4; "
				+ "exactly-32-blocks always ticks\",\n"
				+ "  \"note\": \"Ticks avoided + decision cost on the production decision class, standalone JVM. "
				+ "Not a browser FPS measurement. OFF ns/op is loop-invariant in this bench (JIT-hoisted); "
				+ "in production the OFF path never calls the decision -- World does one null test per entity.\"\n"
				+ "}\n";
		FileWriter w = new FileWriter(outPath);
		try {
			w.write(json);
		} finally {
			w.close();
		}
		System.out.println("wrote " + outPath);
	}

	private static long countTicks(boolean enabled, double[] distSq, boolean[] critical, boolean[] localPlayer,
			int[] ids, int[] perTick) {
		long total = 0;
		for (int t = 0; t < TICKS; t++) {
			int thisTick = 0;
			for (int i = 0; i < distSq.length; i++) {
				if (ReducedFarTick.shouldTick(enabled, localPlayer[i], critical[i], distSq[i], FAR_DIST_SQ, ids[i],
						t, INTERVAL)) {
					thisTick++;
				}
			}
			total += thisTick;
			if (perTick != null) {
				perTick[t] = thisTick;
			}
		}
		return total;
	}

	private static int[] phaseCounts(int firstId, int stride, int count) {
		int[] phases = new int[INTERVAL];
		for (int i = 0; i < count; i++) {
			phases[ReducedFarTick.phase(firstId + i * stride, INTERVAL)]++;
		}
		return phases;
	}

	/** Median ns/op over rounds; result consumed so nothing is optimised away. */
	private static double decisionNsPerOp(boolean enabled, double[] distSq, boolean[] critical,
			boolean[] localPlayer, int[] ids) {
		int rounds = 9;
		int repsPerRound = 500; // 500 * 4000 = 2M decisions per round
		double[] samples = new double[rounds];
		long sink = 0;
		for (int round = -3; round < rounds; round++) { // 3 warmup rounds
			long start = System.nanoTime();
			for (int rep = 0; rep < repsPerRound; rep++) {
				long t = rep;
				for (int i = 0; i < distSq.length; i++) {
					if (ReducedFarTick.shouldTick(enabled, localPlayer[i], critical[i], distSq[i], FAR_DIST_SQ,
							ids[i], t, INTERVAL)) {
						sink++;
					}
				}
			}
			long elapsed = System.nanoTime() - start;
			if (round >= 0) {
				samples[round] = (double) elapsed / ((double) repsPerRound * distSq.length);
			}
		}
		if (sink == 42) {
			System.out.println("unreachable " + sink);
		}
		Arrays.sort(samples);
		return samples[rounds / 2];
	}

	private static String round1(double v) {
		return String.format(java.util.Locale.US, "%.1f", v);
	}

	private static String round2(double v) {
		return String.format(java.util.Locale.US, "%.2f", v);
	}
}
