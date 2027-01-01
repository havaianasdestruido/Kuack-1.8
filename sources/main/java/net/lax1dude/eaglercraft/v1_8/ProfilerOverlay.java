package net.lax1dude.eaglercraft.v1_8;

/**
 * In-game profiler overlay state (level 2 of the opt-in frame profiler,
 * ?profiler=2 / window.kuackProfiler.setLevel(2)). Default OFF and
 * independent of the Bare Metal toggle: this is a diagnostic tool, not a
 * performance preset.
 *
 * FramePerformanceDebug feeds this class: section spans are bucketed into
 * tick / meshing / terrain / entities / GUI / render, frame interval and
 * frame work go into 600-sample rings, and the display text is rebuilt only
 * every {@link #REFRESH_EVERY_FRAMES} frames so the overlay does not become
 * the hotspot it is measuring. GuiIngame draws {@link #lines()} with the
 * HUD font; this class itself has no Minecraft or platform dependencies, so
 * the statistics kernel stays unit-testable and benchmarkable on a plain JVM
 * (perfbench/src/perfbench/ProfilerOverlayBench.java).
 *
 * Draw calls are counted in the common layer: both PlatformOpenGL variants
 * (TeaVM and LWJGL) funnel every draw through _wglDrawArrays /
 * _wglDrawElements (+Instanced) and increment the counters below behind a
 * single static boolean check, so the OFF cost per draw call is one boolean
 * load and branch. Counters are int on purpose: TeaVM emulates long, and
 * vertices/indices per frame stay far below 2^31.
 *
 * Timings are CPU-side submission times. WebGL GPU execution is
 * asynchronous and is not measured here (see perfbench/FRAME_DIAGNOSTICS.md).
 */
public final class ProfilerOverlay {

	/** Rebuild the display text (and snapshot) at most this often. */
	public static final int REFRESH_EVERY_FRAMES = 30;
	/** Frame interval/work history: 600 frames (10 s at 60 fps). */
	public static final int FRAME_RING_CAPACITY = 600;
	/** Per-bucket history: 240 frames (4 s at 60 fps). */
	public static final int BUCKET_RING_CAPACITY = 240;
	public static final int MAX_LINES = 16;
	public static final int TOP_SECTIONS = 5;

	public static final int BUCKET_TICK = 0;
	public static final int BUCKET_MESHING = 1;
	public static final int BUCKET_TERRAIN = 2;
	public static final int BUCKET_ENTITIES = 3;
	public static final int BUCKET_GUI = 4;
	public static final int BUCKET_RENDER = 5;
	public static final int BUCKET_COUNT = 6;

	private static final String[] BUCKET_LABELS = {
		"tick", "meshing", "terrain", "entities", "gui", "render"
	};
	private static final String[] BUCKET_KEYS = {
		"tick", "meshing", "terrain", "entities", "gui", "render"
	};

	/** True while the overlay panel should be drawn (profiler level >= 2). */
	private static boolean visible;
	/**
	 * Checked by both PlatformOpenGL variants on every draw call. Keep this
	 * a plain static boolean: it is the entire OFF cost of draw counting.
	 */
	public static boolean countingDraws;

	// Draw-call counters for the frame currently being rendered.
	public static int drawArrays;
	public static int drawElements;
	public static int drawArraysInstanced;
	public static int drawElementsInstanced;
	public static int drawVertices;
	public static int drawIndices;
	// Last completed frame, for the snapshot breakdown.
	private static int lastDrawArrays;
	private static int lastDrawElements;
	private static int lastDrawArraysInstanced;
	private static int lastDrawElementsInstanced;
	private static int lastDrawVertices;
	private static int lastDrawIndices;

	private static final FrameStats.Ring frameIntervalRing = new FrameStats.Ring(FRAME_RING_CAPACITY);
	private static final FrameStats.Ring frameWorkRing = new FrameStats.Ring(FRAME_RING_CAPACITY);
	private static final FrameStats.Ring[] bucketRings = new FrameStats.Ring[BUCKET_COUNT];
	private static final long[] bucketCurrent = new long[BUCKET_COUNT];
	private static final FrameStats.Ring drawTotalRing = new FrameStats.Ring(BUCKET_RING_CAPACITY);
	private static final FrameStats.Ring drawVerticesRing = new FrameStats.Ring(BUCKET_RING_CAPACITY);

	private static final long[] scratch = new long[FRAME_RING_CAPACITY];
	private static final double[] summary = new double[FrameStats.SUMMARY_SIZE];
	private static final StringBuilder textBuilder = new StringBuilder(512);
	private static final String[] lines = new String[MAX_LINES];
	private static int lineCount;
	private static int textVersion;
	private static int framesSinceRefresh;
	private static long framesCollected;

	static {
		for (int i = 0; i < BUCKET_COUNT; ++i) {
			bucketRings[i] = new FrameStats.Ring(BUCKET_RING_CAPACITY);
		}
	}

	private ProfilerOverlay() {
	}

	public static boolean isVisible() {
		return visible;
	}

	/** Shows/hides the panel and starts/stops draw-call counting with it. */
	public static void setVisible(boolean show) {
		visible = show;
		countingDraws = show;
		if (!show) {
			resetDrawCounters();
		}
	}

	/** Clears all history. Called when the profiler is (re-)enabled. */
	public static void reset() {
		frameIntervalRing.clear();
		frameWorkRing.clear();
		for (int i = 0; i < BUCKET_COUNT; ++i) {
			bucketRings[i].clear();
			bucketCurrent[i] = 0L;
		}
		drawTotalRing.clear();
		drawVerticesRing.clear();
		resetDrawCounters();
		lastDrawArrays = lastDrawElements = lastDrawArraysInstanced = lastDrawElementsInstanced = 0;
		lastDrawVertices = lastDrawIndices = 0;
		framesSinceRefresh = 0;
		framesCollected = 0L;
		lineCount = 0;
		++textVersion;
	}

	private static void resetDrawCounters() {
		drawArrays = drawElements = drawArraysInstanced = drawElementsInstanced = 0;
		drawVertices = drawIndices = 0;
	}

	// --- draw-call hooks, called from PlatformOpenGL only while counting ---

	public static void onDrawArrays(int count) {
		++drawArrays;
		drawVertices += count;
	}

	public static void onDrawArraysInstanced(int count, int instances) {
		++drawArraysInstanced;
		drawVertices += count * instances;
	}

	public static void onDrawElements(int count) {
		++drawElements;
		drawIndices += count;
	}

	public static void onDrawElementsInstanced(int count, int instances) {
		++drawElementsInstanced;
		drawIndices += count * instances;
	}

	/**
	 * Maps an existing FramePerformanceDebug section name to a display
	 * bucket, or -1. Bucketed sections are the literal spans already wired
	 * in Minecraft/EntityRenderer plus the vanilla Profiler GUI path; no new
	 * spans were added to those files for this overlay. Sections are
	 * inclusive and nest (render contains terrain/entities/gui), so bucket
	 * times must not be summed.
	 */
	public static int bucketFor(String name) {
		if (name == null || name.length() == 0) return -1;
		// First-char dispatch keeps the common miss (generic profiler paths)
		// to a single suffix check. Literal call sites intern these strings,
		// so identity usually hits; equals keeps constructed names correct.
		switch (name.charAt(0)) {
		case 'f':
			if (name == "frame.simulation_ticks" || name.equals("frame.simulation_ticks")) return BUCKET_TICK;
			return -1;
		case 'w':
			if (name == "world.chunk_mesh_rebuild_and_upload" || name.equals("world.chunk_mesh_rebuild_and_upload")) return BUCKET_MESHING;
			if (name == "world.opaque_and_cutout_block_layers" || name.equals("world.opaque_and_cutout_block_layers")) return BUCKET_TERRAIN;
			if (name == "world.translucent_block_layer" || name.equals("world.translucent_block_layer")) return BUCKET_TERRAIN;
			if (name == "world.entity_and_tile_entity_rendering" || name.equals("world.entity_and_tile_entity_rendering")) return BUCKET_ENTITIES;
			return -1;
		case 'r':
			if (name == "render.entity_renderer_and_hud" || name.equals("render.entity_renderer_and_hud")) return BUCKET_RENDER;
			return -1;
		case 'p':
			// Vanilla Profiler path for EntityRenderer's gui section, forwarded
			// by FramePerformanceDebug.beginProfilerSection as "profiler." + path.
			if (name.endsWith(".gameRenderer.gui")) return BUCKET_GUI;
			return -1;
		default:
			return -1;
		}
	}


	/** Feeds one finished section span. Only called while visible. */
	public static void onSection(String name, long elapsedNanos) {
		int bucket = bucketFor(name);
		if (bucket >= 0) bucketCurrent[bucket] += elapsedNanos;
	}

	/**
	 * Ends one frame: pushes interval/work/bucket/draw samples into the
	 * rings (a bucket that did not run this frame counts zero, matching the
	 * console report). Returns true every REFRESH_EVERY_FRAMES frames, when
	 * the caller should rebuild the text and publish a snapshot.
	 */
	public static boolean onFrame(long intervalNanos, long workNanos) {
		if (intervalNanos > 0L) frameIntervalRing.push(intervalNanos);
		frameWorkRing.push(workNanos);
		for (int i = 0; i < BUCKET_COUNT; ++i) {
			bucketRings[i].push(bucketCurrent[i]);
			bucketCurrent[i] = 0L;
		}
		lastDrawArrays = drawArrays;
		lastDrawElements = drawElements;
		lastDrawArraysInstanced = drawArraysInstanced;
		lastDrawElementsInstanced = drawElementsInstanced;
		lastDrawVertices = drawVertices;
		lastDrawIndices = drawIndices;
		drawTotalRing.push(drawArrays + drawElements + drawArraysInstanced + drawElementsInstanced);
		drawVerticesRing.push(drawVertices + drawIndices);
		resetDrawCounters();
		++framesCollected;
		if (++framesSinceRefresh >= REFRESH_EVERY_FRAMES) {
			framesSinceRefresh = 0;
			return true;
		}
		return false;
	}

	public static String[] lines() {
		return lines;
	}

	public static int lineCount() {
		return lineCount;
	}

	/** Increments on every text rebuild; lets the HUD cache text width. */
	public static int textVersion() {
		return textVersion;
	}

	public static long framesCollected() {
		return framesCollected;
	}

	/**
	 * Rebuilds the display lines from the rings. topNames/topAvgMs (length
	 * >= topCount, avg ms per frame, slowest first) come from
	 * FramePerformanceDebug's full section table. Allocation here is bounded
	 * to one String per line and happens at most every 30 frames.
	 */
	public static void refresh(String[] topNames, double[] topAvgMs, int topCount) {
		int n = 0;
		StringBuilder sb = textBuilder;

		int intervalSamples = FrameStats.summarize(frameIntervalRing, scratch, summary);
		sb.setLength(0);
		sb.append("Kuack profiler  frame ");
		if (intervalSamples > 0) {
			FrameStats.appendMs(sb, summary[FrameStats.MEAN]);
			sb.append('/');
			FrameStats.appendMs(sb, summary[FrameStats.P95]);
			sb.append(" ms  ");
			if (summary[FrameStats.MEAN] > 0.0D) {
				sb.append(Math.round(1000000000.0D / summary[FrameStats.MEAN]));
			} else {
				sb.append('-');
			}
			sb.append(" fps");
		} else {
			sb.append("collecting...");
		}
		lines[n++] = sb.toString();

		FrameStats.summarize(frameWorkRing, scratch, summary);
		sb.setLength(0);
		sb.append("work avg/p95   ");
		FrameStats.appendMs(sb, summary[FrameStats.MEAN]);
		sb.append('/');
		FrameStats.appendMs(sb, summary[FrameStats.P95]);
		sb.append(" ms");
		lines[n++] = sb.toString();

		for (int i = 0; i < BUCKET_COUNT; ++i) {
			FrameStats.summarize(bucketRings[i], scratch, summary);
			sb.setLength(0);
			sb.append(BUCKET_LABELS[i]);
			for (int pad = BUCKET_LABELS[i].length(); pad < 9; ++pad) sb.append(' ');
			FrameStats.appendMs(sb, summary[FrameStats.MEAN]);
			sb.append('/');
			FrameStats.appendMs(sb, summary[FrameStats.P95]);
			sb.append(" ms");
			lines[n++] = sb.toString();
		}

		sb.setLength(0);
		sb.append("draws ");
		sb.append(Math.round(drawTotalRing.mean()));
		sb.append("/frame  verts ");
		sb.append(Math.round(drawVerticesRing.mean()));
		lines[n++] = sb.toString();

		lines[n++] = "top sections avg ms/frame:";
		int shown = Math.min(topCount, TOP_SECTIONS);
		for (int i = 0; i < shown && n < MAX_LINES; ++i) {
			sb.setLength(0);
			sb.append("  ");
			String name = topNames[i];
			if (name.length() > 34) name = name.substring(0, 34);
			sb.append(name);
			sb.append(' ');
			FrameStats.appendFixed2(sb, topAvgMs[i]);
			lines[n++] = sb.toString();
		}

		lineCount = n;
		++textVersion;
	}

	/**
	 * Snapshot JSON in the shape perfbench already consumes:
	 * results[].samples (frame interval ms, chronological) for
	 * ab_harness.py, plus section/draw-call summaries. Published to
	 * window.kuackProfiler.snapshot() by FramePerformanceDebug on demand
	 * (snapshot() requests a fresh one for the next frame) and once per
	 * report window; at level 1 only frame rings and top sections are
	 * populated, bucket/draw sections stay zero.
	 */
	public static String snapshotJson(int level, String[] topNames, double[] topAvgMs, int topCount) {
		StringBuilder sb = new StringBuilder(4096);
		sb.append("{\"label\":\"kuack-profiler-overlay\",\"unit\":\"ms\",");
		sb.append("\"kind\":\"frame_cpu_sections\",\"level\":").append(level);
		sb.append(",\"frames\":").append(framesCollected);
		appendSummaryJson(sb, ",\"frameIntervalMs\":", frameIntervalRing);
		appendSummaryJson(sb, ",\"frameWorkMs\":", frameWorkRing);
		sb.append(",\"sections\":{");
		for (int i = 0; i < BUCKET_COUNT; ++i) {
			if (i > 0) sb.append(',');
			sb.append('"').append(BUCKET_KEYS[i]).append("\":");
			appendSummaryJson(sb, "", bucketRings[i]);
		}
		sb.append('}');
		sb.append(",\"drawCalls\":{\"perFrame\":");
		FrameStats.appendFixed2(sb, drawTotalRing.mean());
		sb.append(",\"verticesPerFrame\":");
		FrameStats.appendFixed2(sb, drawVerticesRing.mean());
		sb.append(",\"lastFrame\":{\"drawArrays\":").append(lastDrawArrays);
		sb.append(",\"drawElements\":").append(lastDrawElements);
		sb.append(",\"drawArraysInstanced\":").append(lastDrawArraysInstanced);
		sb.append(",\"drawElementsInstanced\":").append(lastDrawElementsInstanced);
		sb.append(",\"vertices\":").append(lastDrawVertices);
		sb.append(",\"indices\":").append(lastDrawIndices);
		sb.append("}}");
		sb.append(",\"topSections\":[");
		int shown = Math.min(topCount, TOP_SECTIONS);
		for (int i = 0; i < shown; ++i) {
			if (i > 0) sb.append(',');
			sb.append("{\"name\":");
			appendJsonString(sb, topNames[i]);
			sb.append(",\"meanMsPerFrame\":");
			FrameStats.appendFixed2(sb, topAvgMs[i]);
			sb.append('}');
		}
		sb.append(']');
		// ab_harness.py input shape: results[].samples in ms.
		sb.append(",\"results\":[{\"label\":\"frame-interval\",\"unit\":\"ms\",\"samples\":[");
		int n = frameIntervalRing.copyTo(scratch);
		for (int i = 0; i < n; ++i) {
			if (i > 0) sb.append(',');
			FrameStats.appendMs(sb, (double) scratch[i]);
		}
		sb.append("]}]}");
		return sb.toString();
	}

	private static void appendSummaryJson(StringBuilder sb, String prefix, FrameStats.Ring ring) {
		int n = FrameStats.summarize(ring, scratch, summary);
		sb.append(prefix).append("{\"n\":").append(n);
		appendMsField(sb, ",\"mean\":", summary[FrameStats.MEAN]);
		appendMsField(sb, ",\"median\":", summary[FrameStats.MEDIAN]);
		appendMsField(sb, ",\"p95\":", summary[FrameStats.P95]);
		appendMsField(sb, ",\"p99\":", summary[FrameStats.P99]);
		appendMsField(sb, ",\"min\":", summary[FrameStats.MIN]);
		appendMsField(sb, ",\"max\":", summary[FrameStats.MAX]);
		sb.append('}');
	}

	private static void appendMsField(StringBuilder sb, String field, double nanos) {
		sb.append(field);
		FrameStats.appendMs(sb, nanos);
	}

	private static void appendJsonString(StringBuilder sb, String value) {
		sb.append('"');
		for (int i = 0; i < value.length(); ++i) {
			char c = value.charAt(i);
			if (c == '"' || c == '\\') sb.append('\\');
			if (c < 0x20) {
				sb.append(' ');
			} else {
				sb.append(c);
			}
		}
		sb.append('"');
	}
}
