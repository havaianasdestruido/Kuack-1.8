package net.lax1dude.eaglercraft.v1_8;

import java.util.Arrays;

/**
 * Pure statistics kernel for the profiler overlay: fixed-capacity ring buffer
 * plus nearest-rank summaries, mirroring perfbench/js/frametime_collector.js
 * (RingBuffer / summarize / percentile). Percentile definition is identical
 * on purpose: index ceil(q * n) - 1 over the sorted samples, the same
 * definition perfbench/ab_harness.py uses. Do not change one without the
 * others.
 *
 * No Minecraft, platform or allocation-heavy dependencies: a Ring allocates
 * once at construction, push is O(1), and summarize writes into caller-owned
 * scratch/output arrays. TeaVM-compatible (Java 8 source level).
 */
public final class FrameStats {

	/** Indexes into the double[] filled by {@link #summarize}. */
	public static final int MEAN = 0;
	public static final int MEDIAN = 1;
	public static final int P95 = 2;
	public static final int P99 = 3;
	public static final int MIN = 4;
	public static final int MAX = 5;
	public static final int STDEV = 6;
	public static final int SUMMARY_SIZE = 7;

	private FrameStats() {
	}

	/**
	 * Fixed-capacity ring of long samples (nanoseconds in the overlay).
	 * Push is O(1) and allocation-free after construction; when full, the
	 * oldest sample is overwritten. A running sum keeps the mean O(1).
	 */
	public static final class Ring {
		private final long[] data;
		private int head; // next write index
		private int count; // valid samples, <= capacity
		private long sum;

		public Ring(int capacity) {
			if (capacity <= 0) throw new IllegalArgumentException("capacity <= 0");
			this.data = new long[capacity];
		}

		public void push(long value) {
			if (count == data.length) {
				sum -= data[head];
			} else {
				++count;
			}
			data[head] = value;
			sum += value;
			head = head + 1 == data.length ? 0 : head + 1;
		}

		public void clear() {
			head = 0;
			count = 0;
			sum = 0L;
		}

		public int count() {
			return count;
		}

		public int capacity() {
			return data.length;
		}

		public long sum() {
			return sum;
		}

		/** Mean of the valid samples, or 0 when empty. */
		public double mean() {
			return count == 0 ? 0.0D : (double) sum / (double) count;
		}

		/**
		 * Copies the valid samples oldest-first into dst (length >= count)
		 * and returns count. Chronological order, like the JS toArray().
		 */
		public int copyTo(long[] dst) {
			int start = head - count;
			if (start < 0) start += data.length;
			for (int i = 0; i < count; ++i) {
				int idx = start + i;
				if (idx >= data.length) idx -= data.length;
				dst[i] = data[idx];
			}
			return count;
		}
	}

	/**
	 * Nearest-rank percentile over already-sorted samples:
	 * index ceil(q * n) - 1, clamped. Same definition as the JS collector.
	 */
	public static long percentileNearestRank(long[] sorted, int count, double q) {
		if (count <= 0) return 0L;
		int idx = (int) Math.ceil(q * (double) count) - 1;
		if (idx < 0) idx = 0;
		if (idx > count - 1) idx = count - 1;
		return sorted[idx];
	}

	/**
	 * Summarizes a ring into out[SUMMARY_SIZE] in the samples' own unit.
	 * scratch (length >= ring.count()) receives the sorted copy; neither
	 * array is allocated here. Returns the sample count; when 0, out is
	 * zeroed.
	 */
	public static int summarize(Ring ring, long[] scratch, double[] out) {
		int n = ring.copyTo(scratch);
		if (n == 0) {
			for (int i = 0; i < SUMMARY_SIZE; ++i) out[i] = 0.0D;
			return 0;
		}
		Arrays.sort(scratch, 0, n);
		double mean = (double) ring.sum() / (double) n;
		double variance = 0.0D;
		for (int i = 0; i < n; ++i) {
			double d = (double) scratch[i] - mean;
			variance += d * d;
		}
		variance /= (double) n;
		out[MEAN] = mean;
		out[MEDIAN] = (double) percentileNearestRank(scratch, n, 0.5D);
		out[P95] = (double) percentileNearestRank(scratch, n, 0.95D);
		out[P99] = (double) percentileNearestRank(scratch, n, 0.99D);
		out[MIN] = (double) scratch[0];
		out[MAX] = (double) scratch[n - 1];
		out[STDEV] = Math.sqrt(variance);
		return n;
	}

	/** Appends value with exactly two decimals, e.g. 16.7 -> "16.70". */
	public static void appendFixed2(StringBuilder sb, double value) {
		long hundredths = Math.round(value * 100.0D);
		if (hundredths < 0L) {
			sb.append('-');
			hundredths = -hundredths;
		}
		long fractional = hundredths % 100L;
		sb.append(hundredths / 100L).append('.');
		if (fractional < 10L) sb.append('0');
		sb.append(fractional);
	}

	/** Appends a nanosecond duration as milliseconds with two decimals. */
	public static void appendMs(StringBuilder sb, double nanos) {
		appendFixed2(sb, nanos / 1000000.0D);
	}
}
