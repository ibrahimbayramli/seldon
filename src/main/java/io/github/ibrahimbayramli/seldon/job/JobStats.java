package io.github.ibrahimbayramli.seldon.job;

import java.util.List;

/**
 * Aggregated last-run and history counts for the dashboard charts.
 */
public record JobStats(
		int total,
		int succeeded,
		int failed,
		int running,
		int never,
		int paused,
		int scheduled,
		int quartz,
		int batch,
		List<JobView> runningJobs,
		List<HistoryBar> history) {

	public int succeededPercent() {
		return percent(this.succeeded);
	}

	public int failedPercent() {
		return percent(this.failed);
	}

	public int runningPercent() {
		return percent(this.running);
	}

	public int neverPercent() {
		return percent(this.never);
	}

	public int scheduledPercent() {
		return percent(this.scheduled);
	}

	public int quartzPercent() {
		return percent(this.quartz);
	}

	public int batchPercent() {
		return percent(this.batch);
	}

	public int pausedPercent() {
		return percent(this.paused);
	}

	public boolean hasHistory() {
		return this.history != null && !this.history.isEmpty();
	}

	public int historyScale() {
		int max = 1;
		if (this.history != null) {
			for (HistoryBar bar : this.history) {
				max = Math.max(max, bar.runs());
			}
		}
		return max;
	}

	private int percent(int value) {
		return this.total == 0 ? 0 : (int) Math.round(value * 100.0 / this.total);
	}

	public record HistoryBar(String id, String name, int succeeded, int failed, boolean lastFromUi, JobKind kind) {

		public int runs() {
			return this.succeeded + this.failed;
		}

		public int succeededWidth(int scale) {
			return width(this.succeeded, scale);
		}

		public int failedWidth(int scale) {
			return width(this.failed, scale);
		}

		public String originKey() {
			return this.lastFromUi ? "ui" : "auto";
		}

		public String kindKey() {
			return this.kind == null ? "" : this.kind.name().toLowerCase();
		}

		private static int width(int value, int scale) {
			if (scale <= 0 || value <= 0) {
				return 0;
			}
			return Math.max(1, (int) Math.round(value * 100.0 / scale));
		}

	}

}
