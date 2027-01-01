package perfbench;

import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Random;

import net.lax1dude.eaglercraft.v1_8.FramePerformanceDebug;
import net.lax1dude.eaglercraft.v1_8.FrameStats;
import net.lax1dude.eaglercraft.v1_8.ProfilerOverlay;

/**
 * Verification + overhead benchmark for the profiler overlay kernel
 * (FrameStats / ProfilerOverlay / FramePerformanceDebug level 2).
 *
 * Run: ./perfbench/run_bench.sh perfbench.ProfilerOverlayBench
 *  or: java -cp <classes> perfbench.ProfilerOverlayBench verify
 *      java -cp <classes> perfbench.ProfilerOverlayBench bench docs/perf/profiler-overlay-bench.json
 *
 * verify: exact checks of ring wrap/chronology, nearest-rank percentiles
 * (same definition as perfbench/js/frametime_collector.js), bucket mapping,
 * draw counters, refresh cadence and snapshot JSON shape. Exits non-zero on
 * any failure.
 *
 * bench: median ns/op over repeated trials after warmup, OFF vs level 1 vs
 * level 2 for a synthetic frame (8 bucketed sections + 20 generic profiler
 * sections + 500 draw calls), plus the kernel operations. The synthetic
 * frame contains no game work, so the numbers are profiler overhead only.
 * Note the JVM stub PlatformRuntime.getFramePerformanceDebugLevel() is a
 * system-property read; in the browser it is one @JSBody call per frame,
 * the same call the level-1 profiler already made every frame.
 */
public final class ProfilerOverlayBench {

	private static int failures;
	private static long checksum;

	private ProfilerOverlayBench() {
	}

	public static void main(String[] args) throws IOException {
		String mode = args.length > 0 ? args[0] : "all";
		if (mode.equals("verify") || mode.equals("all")) {
			verify();
			if (failures > 0) {
				System.out.println("ProfilerOverlayBench verify: " + failures + " FAILURES");
				System.exit(1);
			}
			System.out.println("ProfilerOverlayBench verify: ALL CHECKS PASSED");
		}
		if (mode.equals("bench") || mode.equals("all")) {
			String json = bench();
			System.out.println(json);
			if (args.length > 1) {
				FileWriter w = new FileWriter(args[1]);
				w.write(json);
				w.write('\n');
				w.close();
				System.out.println("wrote " + args[1]);
			}
		}
	}

	// ------------------------------------------------------------- verify

	private static void check(boolean cond, String label) {
		if (!cond) {
			++failures;
			System.out.println("FAIL: " + label);
		}
	}

	private static void verify() {
		// Ring wrap + chronological copy + running mean.
		FrameStats.Ring ring = new FrameStats.Ring(4);
		for (long v = 1; v <= 6; ++v) ring.push(v);
		long[] dst = new long[4];
		check(ring.count() == 4, "ring count capped");
		check(ring.copyTo(dst) == 4 && dst[0] == 3 && dst[1] == 4 && dst[2] == 5 && dst[3] == 6,
				"ring chronological after wrap");
		check(ring.sum() == 18 && ring.mean() == 4.5D, "ring sum/mean after wrap");
		ring.clear();
		check(ring.count() == 0 && ring.mean() == 0.0D, "ring clear");

		// Nearest-rank percentiles, identical definition to the JS collector:
		// samples 1..100 -> median 50, p95 95, p99 99.
		FrameStats.Ring hundred = new FrameStats.Ring(100);
		for (long v = 1; v <= 100; ++v) hundred.push(v);
		long[] scratch = new long[100];
		double[] out = new double[FrameStats.SUMMARY_SIZE];
		check(FrameStats.summarize(hundred, scratch, out) == 100, "summarize n");
		check(out[FrameStats.MEAN] == 50.5D, "mean 1..100");
		check(out[FrameStats.MEDIAN] == 50.0D, "median nearest-rank");
		check(out[FrameStats.P95] == 95.0D, "p95 nearest-rank");
		check(out[FrameStats.P99] == 99.0D, "p99 nearest-rank");
		check(out[FrameStats.MIN] == 1.0D && out[FrameStats.MAX] == 100.0D, "min/max");

		// Differential vs brute force on random data (incl. wrap).
		Random rng = new Random(42L);
		FrameStats.Ring r = new FrameStats.Ring(600);
		long[] all = new long[5000];
		for (int i = 0; i < all.length; ++i) {
			all[i] = rng.nextInt(40000000);
			r.push(all[i]);
		}
		long[] window = Arrays.copyOfRange(all, all.length - 600, all.length);
		Arrays.sort(window);
		long[] bigScratch = new long[600];
		FrameStats.summarize(r, bigScratch, out);
		check(out[FrameStats.P95] == window[(int) Math.ceil(0.95 * 600) - 1], "p95 differential");
		check(out[FrameStats.MEDIAN] == window[(int) Math.ceil(0.5 * 600) - 1], "median differential");
		double mean = 0;
		for (long v : window) mean += v;
		mean /= 600;
		check(Math.abs(out[FrameStats.MEAN] - mean) < 0.001D, "mean differential");

		// Empty summary is zeroed, not NaN.
		FrameStats.Ring empty = new FrameStats.Ring(8);
		check(FrameStats.summarize(empty, scratch, out) == 0 && out[FrameStats.MEAN] == 0.0D,
				"empty summarize");

		// Bucket mapping for the sections already wired in the client.
		check(ProfilerOverlay.bucketFor("frame.simulation_ticks") == ProfilerOverlay.BUCKET_TICK, "bucket tick");
		check(ProfilerOverlay.bucketFor("world.chunk_mesh_rebuild_and_upload") == ProfilerOverlay.BUCKET_MESHING, "bucket meshing");
		check(ProfilerOverlay.bucketFor("world.opaque_and_cutout_block_layers") == ProfilerOverlay.BUCKET_TERRAIN, "bucket terrain opaque");
		check(ProfilerOverlay.bucketFor("world.translucent_block_layer") == ProfilerOverlay.BUCKET_TERRAIN, "bucket terrain translucent");
		check(ProfilerOverlay.bucketFor("world.entity_and_tile_entity_rendering") == ProfilerOverlay.BUCKET_ENTITIES, "bucket entities");
		check(ProfilerOverlay.bucketFor("render.entity_renderer_and_hud") == ProfilerOverlay.BUCKET_RENDER, "bucket render");
		check(ProfilerOverlay.bucketFor("profiler.root.render.gameRenderer.gui") == ProfilerOverlay.BUCKET_GUI, "bucket gui path");
		check(ProfilerOverlay.bucketFor("profiler.root.tick") == -1, "bucket miss");
		check(ProfilerOverlay.bucketFor(null) == -1, "bucket null");

		// Overlay frame flow: refresh cadence, draw counters, text, snapshot.
		ProfilerOverlay.reset();
		ProfilerOverlay.setVisible(true);
		check(ProfilerOverlay.countingDraws, "countingDraws follows visible");
		int refreshes = 0;
		for (int frame = 0; frame < 90; ++frame) {
			ProfilerOverlay.onSection("frame.simulation_ticks", 2000000L);
			ProfilerOverlay.onSection("world.chunk_mesh_rebuild_and_upload", 1000000L);
			ProfilerOverlay.onDrawArrays(300);
			ProfilerOverlay.onDrawElements(600);
			ProfilerOverlay.onDrawArraysInstanced(6, 100);
			if (ProfilerOverlay.onFrame(16670000L, 8000000L)) ++refreshes;
		}
		check(refreshes == 3, "refresh every 30 frames, got " + refreshes);
		String[] topNames = { "frame.simulation_ticks", "world.chunk_mesh_rebuild_and_upload" };
		double[] topAvg = { 2.0D, 1.0D };
		ProfilerOverlay.refresh(topNames, topAvg, 2);
		check(ProfilerOverlay.lineCount() == 12, "line count, got " + ProfilerOverlay.lineCount());
		check(ProfilerOverlay.lines()[0].indexOf("60 fps") >= 0, "fps line: " + ProfilerOverlay.lines()[0]);
		check(ProfilerOverlay.lines()[2].startsWith("tick"), "tick line");
		String json = ProfilerOverlay.snapshotJson(2, topNames, topAvg, 2);
		check(json.indexOf("\"level\":2") >= 0, "snapshot level");
		check(json.indexOf("\"results\":[{\"label\":\"frame-interval\"") >= 0, "snapshot results shape");
		check(json.indexOf("\"drawArrays\":1") >= 0, "snapshot draw breakdown");
		check(json.indexOf("\"vertices\":900") >= 0, "snapshot vertices 300+6*100");
		check(json.indexOf("\"indices\":600") >= 0, "snapshot indices");
		check(json.indexOf("\"tick\":{\"n\":90") >= 0, "snapshot tick samples");
		ProfilerOverlay.setVisible(false);
		check(!ProfilerOverlay.countingDraws, "countingDraws off when hidden");

		// Full FramePerformanceDebug path at level 2 via the stub property.
		System.setProperty("kuack.profiler.level", "2");
		for (int frame = 0; frame < 65; ++frame) {
			FramePerformanceDebug.beginFrame();
			FramePerformanceDebug.beginSection("frame.simulation_ticks");
			FramePerformanceDebug.endSection();
			FramePerformanceDebug.beginProfilerSection("root.render.gameRenderer.gui");
			FramePerformanceDebug.endSection();
			if (ProfilerOverlay.countingDraws) ProfilerOverlay.onDrawArrays(120);
			FramePerformanceDebug.endFrame();
		}
		check(FramePerformanceDebug.getLevel() == 2, "FPD level 2");
		check(ProfilerOverlay.isVisible(), "overlay visible at level 2");
		check(ProfilerOverlay.lineCount() > 0, "overlay text built by FPD refresh");
		System.setProperty("kuack.profiler.level", "1");
		FramePerformanceDebug.beginFrame();
		FramePerformanceDebug.endFrame();
		check(!ProfilerOverlay.isVisible() && !ProfilerOverlay.countingDraws, "level 1 hides overlay");
		System.setProperty("kuack.profiler.level", "0");
		FramePerformanceDebug.beginFrame();
		FramePerformanceDebug.endFrame();
		check(!FramePerformanceDebug.isEnabled(), "level 0 disables profiler");
	}

	// -------------------------------------------------------------- bench

	private interface Body {
		long run(int iterations);
	}

	/** Median ns/op over 7 trials after warmup. */
	private static double medianNsPerOp(int warmupIters, int trialIters, Body body) {
		checksum ^= body.run(warmupIters);
		double[] ns = new double[7];
		for (int t = 0; t < ns.length; ++t) {
			long t0 = System.nanoTime();
			checksum ^= body.run(trialIters);
			ns[t] = (double) (System.nanoTime() - t0) / (double) trialIters;
		}
		Arrays.sort(ns);
		return ns[ns.length / 2];
	}

	private static final String[] GENERIC_SECTIONS = {
		"root.generic0", "root.generic1", "root.generic2", "root.generic3", "root.generic4"
	};
	private static final String[] FRAME_SECTIONS = {
		"frame.timer_and_pause_state", "frame.simulation_ticks",
		"frame.network_and_local_server_poll", "render.entity_renderer_and_hud",
		"world.chunk_mesh_rebuild_and_upload", "world.opaque_and_cutout_block_layers",
		"world.entity_and_tile_entity_rendering", "world.translucent_block_layer",
		"profiler.root.render.gameRenderer.gui"
	};

	/** One synthetic frame of profiler calls; no game work. */
	private static long syntheticFrames(int frames) {
		long acc = 0;
		for (int f = 0; f < frames; ++f) {
			FramePerformanceDebug.beginFrame();
			for (int i = 0; i < FRAME_SECTIONS.length; ++i) {
				FramePerformanceDebug.beginSection(FRAME_SECTIONS[i]);
				FramePerformanceDebug.endSection();
			}
			for (int i = 0; i < 20; ++i) {
				FramePerformanceDebug.beginProfilerSection(GENERIC_SECTIONS[i % 5]);
				FramePerformanceDebug.endSection();
			}
			for (int d = 0; d < 500; ++d) {
				if (ProfilerOverlay.countingDraws) ProfilerOverlay.onDrawElements(36);
			}
			FramePerformanceDebug.endFrame();
			acc += ProfilerOverlay.drawElements + FramePerformanceDebug.getLevel()
					+ ProfilerOverlay.lineCount() + ProfilerOverlay.framesCollected();
		}
		return acc;
	}

	private static String bench() {
		StringBuilder sb = new StringBuilder();
		sb.append("{\n  \"label\": \"profiler-overlay overhead\",\n");
		sb.append("  \"method\": \"Temurin 17 JVM, median of 7 trials after warmup (10000 frames/trial for frame overhead); synthetic frame = ");
		sb.append("9 bucketed sections + 20 generic profiler sections + 500 draw calls, no game work; ");
		sb.append("level 1/2 include console report build every 60 frames (stub report interval) and, ");
		sb.append("at level 2, text refresh every 30 frames (snapshot JSON is on demand, measured separately). Browser @JSBody level poll ");
		sb.append("not measured (one call/frame, pre-existing at level 1).\",\n");
		sb.append("  \"results\": [");
		boolean first = true;

		// Whole-frame overhead per level.
		String[] levelLabels = { "frame overhead OFF (level 0)", "frame overhead level 1 (console)",
				"frame overhead level 2 (overlay)" };
		for (int level = 0; level <= 2; ++level) {
			System.setProperty("kuack.profiler.level", String.valueOf(level));
			// One frame to apply the level transition before timing.
			syntheticFrames(1);
			double ns = medianNsPerOp(10000, 10000, new Body() {
				public long run(int iterations) { return syntheticFrames(iterations); }
			});
			first = appendResult(sb, first, levelLabels[level], "frame", ns);
		}
		System.setProperty("kuack.profiler.level", "0");
		syntheticFrames(1);

		// Kernel operations.
		final FrameStats.Ring ring = new FrameStats.Ring(600);
		for (int i = 0; i < 600; ++i) ring.push(1000000L + (i * 2654435761L % 20000000L));
		first = appendResult(sb, first, "ring push (600 cap)", "kernel",
				medianNsPerOp(200000, 200000, new Body() {
					public long run(int iterations) {
						for (int i = 0; i < iterations; ++i) ring.push(i);
						return ring.sum();
					}
				}));
		final long[] scratch = new long[600];
		final double[] out = new double[FrameStats.SUMMARY_SIZE];
		first = appendResult(sb, first, "summarize 600 (mean/median/p95/p99)", "kernel",
				medianNsPerOp(20000, 20000, new Body() {
					public long run(int iterations) {
						long acc = 0;
						for (int i = 0; i < iterations; ++i) {
							FrameStats.summarize(ring, scratch, out);
							acc += (long) out[FrameStats.P95];
						}
						return acc;
					}
				}));
		final FrameStats.Ring bucket = new FrameStats.Ring(240);
		for (int i = 0; i < 240; ++i) bucket.push(500000L + (i * 2654435761L % 5000000L));
		first = appendResult(sb, first, "summarize 240 (bucket)", "kernel",
				medianNsPerOp(20000, 20000, new Body() {
					public long run(int iterations) {
						long acc = 0;
						for (int i = 0; i < iterations; ++i) {
							FrameStats.summarize(bucket, scratch, out);
							acc += (long) out[FrameStats.P95];
						}
						return acc;
					}
				}));
		first = appendResult(sb, first, "bucketFor hit (tick)", "kernel",
				medianNsPerOp(200000, 200000, new Body() {
					public long run(int iterations) {
						long acc = 0;
						for (int i = 0; i < iterations; ++i) {
							acc += ProfilerOverlay.bucketFor("frame.simulation_ticks") + 1;
						}
						return acc;
					}
				}));
		first = appendResult(sb, first, "bucketFor miss (generic profiler path)", "kernel",
				medianNsPerOp(200000, 200000, new Body() {
					public long run(int iterations) {
						long acc = 0;
						for (int i = 0; i < iterations; ++i) {
							acc += ProfilerOverlay.bucketFor("profiler.root.render.level.entities") + 2;
						}
						return acc;
					}
				}));
		// Draw-hook branch, OFF vs ON (the PlatformOpenGL inline check).
		ProfilerOverlay.setVisible(false);
		first = appendResult(sb, first, "draw hook branch OFF", "draw",
				medianNsPerOp(1000000, 1000000, new Body() {
					public long run(int iterations) {
						long acc = 0;
						for (int i = 0; i < iterations; ++i) {
							if (ProfilerOverlay.countingDraws) ProfilerOverlay.onDrawElements(36);
							acc += ProfilerOverlay.drawElements + FramePerformanceDebug.getLevel()
					+ ProfilerOverlay.lineCount() + ProfilerOverlay.framesCollected();
						}
						return acc;
					}
				}));
		ProfilerOverlay.setVisible(true);
		first = appendResult(sb, first, "draw hook count ON", "draw",
				medianNsPerOp(1000000, 1000000, new Body() {
					public long run(int iterations) {
						long acc = 0;
						for (int i = 0; i < iterations; ++i) {
							if (ProfilerOverlay.countingDraws) ProfilerOverlay.onDrawElements(36);
							acc += ProfilerOverlay.drawElements + FramePerformanceDebug.getLevel()
					+ ProfilerOverlay.lineCount() + ProfilerOverlay.framesCollected();
						}
						return acc;
					}
				}));
		ProfilerOverlay.setVisible(false);

		// Text refresh + snapshot, and their per-frame amortized cost.
		ProfilerOverlay.reset();
		ProfilerOverlay.setVisible(true);
		for (int frame = 0; frame < 600; ++frame) {
			ProfilerOverlay.onSection("frame.simulation_ticks", 2000000L);
			ProfilerOverlay.onDrawElements(36);
			ProfilerOverlay.onFrame(16670000L, 8000000L);
		}
		final String[] topNames = { "frame.simulation_ticks", "world.opaque_and_cutout_block_layers",
				"render.entity_renderer_and_hud", "profiler.root.render.level",
				"world.chunk_mesh_rebuild_and_upload" };
		final double[] topAvg = { 2.0D, 1.5D, 4.0D, 3.0D, 1.0D };
		double refreshNs = medianNsPerOp(2000, 2000, new Body() {
			public long run(int iterations) {
				long acc = 0;
				for (int i = 0; i < iterations; ++i) {
					ProfilerOverlay.refresh(topNames, topAvg, 5);
					acc += ProfilerOverlay.lineCount();
				}
				return acc;
			}
		});
		first = appendResult(sb, first, "text refresh (15 lines)", "refresh", refreshNs);
		first = appendResult(sb, first, "text refresh amortized /frame (every 30)", "refresh",
				refreshNs / ProfilerOverlay.REFRESH_EVERY_FRAMES);
		double snapshotNs = medianNsPerOp(2000, 2000, new Body() {
			public long run(int iterations) {
				long acc = 0;
				for (int i = 0; i < iterations; ++i) {
					acc += ProfilerOverlay.snapshotJson(2, topNames, topAvg, 5).length();
				}
				return acc;
			}
		});
		first = appendResult(sb, first, "snapshot JSON (600 samples)", "refresh", snapshotNs);
		first = appendResult(sb, first, "snapshot amortized /frame if requested every 30", "refresh",
				snapshotNs / ProfilerOverlay.REFRESH_EVERY_FRAMES);
		ProfilerOverlay.setVisible(false);

		sb.append("\n  ],\n  \"checksum\": ").append(checksum).append("\n}");
		return sb.toString();
	}

	private static boolean appendResult(StringBuilder sb, boolean first, String label, String group,
			double nsPerOp) {
		if (!first) sb.append(',');
		sb.append("\n    {\"label\": \"").append(label).append("\", \"group\": \"").append(group)
				.append("\", \"nsPerOp\": ");
		FrameStats.appendFixed2(sb, nsPerOp);
		sb.append('}');
		System.out.printf("  %-52s %,12.2f ns/op%n", label, nsPerOp);
		return false;
	}
}
