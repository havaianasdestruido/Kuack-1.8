package net.lax1dude.eaglercraft.v1_8;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.internal.PlatformRuntime;

/**
 * Opt-in frame profiler for investigating production-only performance issues.
 *
 * Disabled by default. When enabled it gathers bounded, per-frame samples and reports only
 * once per configured window so the profiler does not flood the console or allocate on every
 * frame. Timings are CPU-side JavaScript/main-thread timings; WebGL GPU execution is asynchronous
 * and cannot be reliably measured from this Java code.
 */
public final class FramePerformanceDebug {
	private static boolean ENABLED;
	private static final int REPORT_EVERY = clamp(PlatformRuntime.getFramePerformanceDebugReportInterval(), 30, 600);
	private static final int MAX_NESTING = 24;
	private static final int MAX_REPORTED_SECTIONS = 512;
	private static long[] frameSamples;
	private static long[] intervalSamples;
	private static long[] summaryScratch;
	private static Map<String, SectionStats> sections;
	private static String[] sectionStack;
	private static long[] sectionStartedAt;
	private static int stackSize;
	private static int overflowNesting;
	private static boolean sectionLimitReached;
	private static boolean nestingLimitReached;
	private static int frameCount;
	private static int samplesWritten;
	private static int sampleCursor;
	private static long frameStartedAt;
	private static long lastFrameStartedAt;
	private static long currentFrameInterval;
	private static long currentFrameWork;
	private static long intervalElapsed;
	private static long intervalWork;

	private FramePerformanceDebug() {
	}

	/** True for the current frame when browser diagnostics are enabled. */
	public static boolean isEnabled() {
		return ENABLED;
	}

	private static int clamp(int value, int min, int max) {
		return value < min ? min : (value > max ? max : value);
	}

	/** Begin timing this game-loop iteration. No-op in normal production use. */
	public static void beginFrame() {
		boolean enabled = PlatformRuntime.isFramePerformanceDebugEnabled();
		if (enabled != ENABLED) {
			ENABLED = enabled;
			if (enabled) {
				// Allocate only on activation, and start a fresh window after every re-enable.
				frameSamples = new long[REPORT_EVERY];
				intervalSamples = new long[REPORT_EVERY];
				summaryScratch = new long[REPORT_EVERY];
				sections = new LinkedHashMap<String, SectionStats>();
				sectionStack = new String[MAX_NESTING];
				sectionStartedAt = new long[MAX_NESTING];
				frameCount = samplesWritten = sampleCursor = 0;
				lastFrameStartedAt = intervalElapsed = intervalWork = 0L;
				sectionLimitReached = nestingLimitReached = false;
			}
		}
		if (!ENABLED) return;
		long now = System.nanoTime();
		frameStartedAt = now;
		currentFrameInterval = lastFrameStartedAt == 0L ? 0L : Math.max(0L, now - lastFrameStartedAt);
		lastFrameStartedAt = now;
		currentFrameWork = 0L;
		stackSize = 0;
		overflowNesting = 0;
		for (SectionStats s : sections.values()) s.frameNanos = 0L;
	}

	/** Hook for Minecraft's built-in profiler; records every existing named profiler scope. */
	public static void beginProfilerSection(String path) {
		if (ENABLED) beginSection("profiler." + path);
	}

	/** Start an inclusive named span. Spans may nest; their times therefore overlap. */
	public static void beginSection(String name) {
		if (!ENABLED) return;
		if (stackSize >= MAX_NESTING) {
			nestingLimitReached = true;
			++overflowNesting;
			return;
		}
		sectionStack[stackSize] = name;
		sectionStartedAt[stackSize] = System.nanoTime();
		++stackSize;
	}

	/** End the most recently started span. An unmatched end is safely ignored. */
	public static void endSection() {
		if (!ENABLED) return;
		if (overflowNesting > 0) {
			--overflowNesting;
			return;
		}
		if (stackSize <= 0) return;
		long elapsed = Math.max(0L, System.nanoTime() - sectionStartedAt[--stackSize]);
		String name = sectionStack[stackSize];
		sectionStack[stackSize] = null;
		SectionStats stats = sections.get(name);
		if (stats == null) {
			if (sections.size() < MAX_REPORTED_SECTIONS) {
				stats = new SectionStats(REPORT_EVERY);
				sections.put(name, stats);
			} else {
				sectionLimitReached = true;
			}
		}
		if (stats != null) stats.frameNanos += elapsed;
	}

	/** Finish the game-loop iteration and print a bounded rolling diagnostic report. */
	public static void endFrame() {
		if (!ENABLED) return;
		while (stackSize > 0) endSection();
		long work = Math.max(0L, System.nanoTime() - frameStartedAt);
		currentFrameWork = work;
		frameSamples[sampleCursor] = work;
		intervalSamples[sampleCursor] = currentFrameInterval;
		for (SectionStats s : sections.values()) s.addSample(s.frameNanos);
		sampleCursor = (sampleCursor + 1) % REPORT_EVERY;
		samplesWritten = Math.min(samplesWritten + 1, REPORT_EVERY);
		++frameCount;
		intervalElapsed += currentFrameInterval;
		intervalWork += currentFrameWork;
		if (frameCount >= REPORT_EVERY) report();
	}

	private static void report() {
		StringBuilder out = new StringBuilder(2048);
		out.append("Frame window: ").append(frameCount).append(" frames; ")
			.append("frame work ").append(summary(frameSamples, samplesWritten)).append("; ")
			.append("callback interval ").append(summary(intervalSamples, samplesWritten)).append('\n');
		if (intervalElapsed > 0L) {
			double busy = (double) intervalWork * 100.0D / (double) intervalElapsed;
			out.append("Estimated main-thread loop occupancy: ").append(format(busy)).append("% ")
				.append("(elapsed game-loop work / observed frame interval; NOT whole-device CPU usage)\n");
		} else {
			out.append("Estimated main-thread loop occupancy: unavailable (waiting for frame interval samples)\n");
		}
		out.append("CPU-side stage spans, average / p95 / max ms per frame; nested spans overlap and must NOT be summed:\n");
		List<Map.Entry<String, SectionStats>> ordered = new ArrayList<Map.Entry<String, SectionStats>>(sections.entrySet());
		Collections.sort(ordered, new Comparator<Map.Entry<String, SectionStats>>() {
			@Override public int compare(Map.Entry<String, SectionStats> a, Map.Entry<String, SectionStats> b) {
				return Long.compare(b.getValue().windowTotal, a.getValue().windowTotal);
			}
		});
		for (Map.Entry<String, SectionStats> e : ordered) {
			SectionStats s = e.getValue();
			out.append("  ").append(e.getKey()).append(": ").append(summary(s.samples, samplesWritten)).append('\n');
			s.clearWindow();
		}
		out.append("Frame/sample definitions: frame work is synchronous loop time; callback interval is time between loop starts. ")
			.append("Browser memory, CPU-core hints, and unsupported measurements are included by the browser adapter. ")
			.append("Console output itself and DevTools can perturb measurements.");
		if (sectionLimitReached) out.append("\nWARNING: section cap reached; some distinct profiler scopes were omitted.");
		if (nestingLimitReached) out.append("\nWARNING: nesting cap reached; deeply nested spans were omitted.");
		PlatformRuntime.logFramePerformanceDebug(out.toString());
		frameCount = 0;
		intervalElapsed = 0L;
		intervalWork = 0L;
	}

	private static String summary(long[] values, int count) {
		if (count <= 0) return "n/a";
		long total = 0L;
		long max = 0L;
		for (int i = 0; i < count; ++i) {
			long value = values[i];
			summaryScratch[i] = value;
			total += value;
			if (value > max) max = value;
		}
		java.util.Arrays.sort(summaryScratch, 0, count);
		long p95 = summaryScratch[Math.min(count - 1, (int) Math.ceil(count * 0.95D) - 1)];
		return format(total / (double) count / 1000000.0D) + " / "
			+ format(p95 / 1000000.0D) + " / " + format(max / 1000000.0D);
	}

	private static String format(double v) {
		long hundredths = Math.round(v * 100.0D);
		long fractional = hundredths % 100L;
		return String.valueOf(hundredths / 100L) + "." + (fractional < 10L ? "0" : "") + fractional;
	}

	private static final class SectionStats {
		final long[] samples;
		long frameNanos;
		long windowTotal;
		SectionStats(int size) { samples = new long[size]; }
		void addSample(long value) {
			samples[sampleCursor] = value;
			windowTotal += value;
		}
		void clearWindow() {
			java.util.Arrays.fill(samples, 0L);
			windowTotal = 0L;
		}
	}
}
