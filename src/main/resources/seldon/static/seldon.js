(function () {
	var body = document.body;
	var base = body.getAttribute("data-base") || "";
	var page = body.getAttribute("data-page") || "";
	var copy = document.getElementById("seldon-copy");
	var notice = document.getElementById("seldon-notice");
	var alertBox = document.getElementById("seldon-alert");
	var live = document.getElementById("seldon-live");
	var liveJobs = document.getElementById("seldon-live-jobs");
	var noneLabel = label("none") || "—";
	var triggered = {};
	var inflight = {};
	var pollTimer = null;

	function label(name) {
		return copy ? copy.getAttribute("data-" + name) || "" : "";
	}

	function format(template, value) {
		return (template || "").replace("{0}", value);
	}

	function pad(value) {
		return value < 10 ? "0" + value : String(value);
	}

	function formatInstant(value) {
		if (!value) {
			return noneLabel;
		}
		var date = new Date(value);
		if (isNaN(date.getTime())) {
			return noneLabel;
		}
		return date.getFullYear() + "-" + pad(date.getMonth() + 1) + "-" + pad(date.getDate())
			+ " " + pad(date.getHours()) + ":" + pad(date.getMinutes()) + ":" + pad(date.getSeconds());
	}

	function formatDuration(ms) {
		if (ms == null || ms === "") {
			return "";
		}
		var value = Math.max(0, Number(ms));
		if (value < 1000) {
			return value + "ms";
		}
		if (value < 60000) {
			var seconds = value / 1000;
			return (seconds % 1 === 0 ? String(seconds) : seconds.toFixed(1)) + "s";
		}
		var minutes = Math.floor(value / 60000);
		var rest = Math.floor((value % 60000) / 1000);
		if (minutes < 60) {
			return rest === 0 ? minutes + "m" : minutes + "m " + rest + "s";
		}
		var hours = Math.floor(minutes / 60);
		var remain = minutes % 60;
		return remain === 0 ? hours + "h" : hours + "h " + remain + "m";
	}

	function showBanner(el, text) {
		if (!el) {
			return;
		}
		if (text) {
			el.textContent = text;
			el.hidden = false;
		}
		else {
			el.textContent = "";
			el.hidden = true;
		}
	}

	function csrfHeaders(form) {
		var headers = { Accept: "application/json" };
		var input = form ? form.querySelector("input[name='_csrf']") : null;
		if (!input) {
			input = document.querySelector("input[name='_csrf']");
		}
		if (input) {
			headers["X-CSRF-TOKEN"] = input.value;
		}
		var meta = document.querySelector('meta[name="_csrf"]');
		var headerMeta = document.querySelector('meta[name="_csrf_header"]');
		if (meta && headerMeta) {
			headers[headerMeta.getAttribute("content")] = meta.getAttribute("content");
		}
		return headers;
	}

	function apiUrl(path) {
		return base + "/api" + path;
	}

	function outcomeClass(outcome) {
		return "outcome outcome-" + String(outcome || "none").toLowerCase();
	}

	function outcomeText(outcome) {
		var key = String(outcome || "none").toLowerCase();
		return label(key) || noneLabel;
	}

	function setFlex(id, value) {
		var el = document.getElementById(id);
		if (el) {
			el.style.flexGrow = String(value || 0);
		}
	}

	function setCount(id, value) {
		var el = document.getElementById(id);
		if (el) {
			el.textContent = String(value);
		}
	}

	function setWidth(id, pct) {
		var el = document.getElementById(id);
		if (el) {
			el.style.width = (pct || 0) + "%";
		}
	}

	function percent(value, total) {
		return total ? Math.round((value * 100) / total) : 0;
	}

	function jobUrl(id) {
		return base + "/jobs/" + encodeURIComponent(id);
	}

	function cssEscape(value) {
		if (window.CSS && window.CSS.escape) {
			return window.CSS.escape(value);
		}
		return String(value).replace(/"/g, '\\"');
	}

	function applyLive(jobs, extraNames) {
		if (!live) {
			return;
		}
		var running = (jobs || []).slice();
		var known = {};
		for (var i = 0; i < running.length; i++) {
			known[running[i].name] = true;
		}
		var extras = extraNames || [];
		for (var n = 0; n < extras.length; n++) {
			if (!known[extras[n]]) {
				running.push({ id: "", name: extras[n] });
			}
		}
		if (!running.length) {
			live.hidden = true;
			if (liveJobs) {
				liveJobs.textContent = "";
			}
			return;
		}
		live.hidden = false;
		if (!liveJobs) {
			return;
		}
		liveJobs.textContent = "";
		for (var j = 0; j < running.length; j++) {
			if (j > 0) {
				liveJobs.appendChild(document.createTextNode(", "));
			}
			if (running[j].id) {
				var link = document.createElement("a");
				link.href = jobUrl(running[j].id);
				link.textContent = running[j].name;
				liveJobs.appendChild(link);
			}
			else {
				liveJobs.appendChild(document.createTextNode(running[j].name));
			}
		}
	}

	function applyStats(stats) {
		if (!stats) {
			return;
		}
		var total = stats.total || 0;
		setCount("kpi-total", total);
		setCount("kpi-ok", stats.succeeded || 0);
		setCount("kpi-fail", stats.failed || 0);
		setCount("kpi-run", stats.running || 0);
		var runKpi = document.querySelector(".kpi-running");
		if (runKpi) {
			runKpi.classList.toggle("is-hot", (stats.running || 0) > 0);
		}
		var okPct = percent(stats.succeeded, total);
		var failPct = percent(stats.failed, total);
		var runPct = percent(stats.running, total);
		var neverPct = percent(stats.never, total);
		setFlex("ratio-ok", stats.succeeded);
		setFlex("ratio-fail", stats.failed);
		setFlex("ratio-run", stats.running);
		setFlex("ratio-never", stats.never);
		setCount("count-ok", stats.succeeded || 0);
		setCount("count-fail", stats.failed || 0);
		setCount("count-run", stats.running || 0);
		setCount("count-never", stats.never || 0);
		setCount("count-paused", stats.paused || 0);
		setCount("count-scheduled", stats.scheduled || 0);
		setCount("count-quartz", stats.quartz || 0);
		setCount("count-batch", stats.batch || 0);
		setWidth("meter-ok", okPct);
		setWidth("meter-fail", failPct);
		setWidth("meter-run", runPct);
		setWidth("meter-never", neverPct);
		setWidth("meter-paused", percent(stats.paused, total));
		setWidth("meter-scheduled", percent(stats.scheduled, total));
		setWidth("meter-quartz", percent(stats.quartz, total));
		setWidth("meter-batch", percent(stats.batch, total));
		renderHistory(stats.history || []);
		var extra = [];
		for (var id in triggered) {
			if (Object.prototype.hasOwnProperty.call(triggered, id)) {
				extra.push(triggered[id]);
			}
		}
		applyLive(stats.runningJobs || [], extra);
	}

	function renderHistory(bars) {
		var empty = document.getElementById("history-empty");
		var none = document.getElementById("history-filter-empty");
		var table = document.getElementById("history-chart");
		var tbody = document.getElementById("history-bars");
		var filter = document.getElementById("history-filter");
		if (!tbody) {
			return;
		}
		if (!bars.length) {
			tbody.innerHTML = "";
			if (table) {
				table.hidden = true;
			}
			if (filter) {
				filter.hidden = true;
			}
			if (empty) {
				empty.hidden = false;
			}
			if (none) {
				none.hidden = true;
			}
			return;
		}
		if (table) {
			table.hidden = false;
		}
		if (filter) {
			filter.hidden = false;
		}
		if (empty) {
			empty.hidden = true;
		}
		var scale = 1;
		for (var i = 0; i < bars.length; i++) {
			scale = Math.max(scale, (bars[i].succeeded || 0) + (bars[i].failed || 0));
		}
		var html = "";
		for (var b = 0; b < bars.length; b++) {
			var bar = bars[b];
			var ok = bar.succeeded || 0;
			var fail = bar.failed || 0;
			var okW = ok ? Math.max(1, Math.round((ok * 100) / scale)) : 0;
			var failW = fail ? Math.max(1, Math.round((fail * 100) / scale)) : 0;
			var kind = String(bar.kindKey || bar.kind || "").toLowerCase();
			var origin = bar.lastFromUi || bar.originKey === "ui" ? "ui" : "auto";
			html += "<tr data-name=\"" + escapeHtml(bar.name) + "\" data-kind=\"" + escapeHtml(kind)
				+ "\" data-origin=\"" + origin + "\" data-ok=\"" + ok + "\" data-fail=\"" + fail + "\">"
				+ "<td class=\"job-cell\"><a href=\"" + jobUrl(bar.id) + "\">" + escapeHtml(bar.name) + "</a>"
				+ "<span class=\"stack\"><span class=\"ok\" style=\"width:" + okW + "%\"></span>"
				+ "<span class=\"fail\" style=\"width:" + failW + "%\"></span></span></td>"
				+ "<td class=\"origin\">" + escapeHtml(originText(bar)) + "</td>"
				+ "<td class=\"num\">" + ok + "</td><td class=\"num\">" + fail + "</td>"
				+ "<td class=\"num\">" + (ok + fail) + "</td></tr>";
		}
		tbody.innerHTML = html;
		applyHistoryFilter();
	}

	function originText(bar) {
		if (bar.lastFromUi || bar.originKey === "ui") {
			return label("origin-ui") || "UI";
		}
		return label("origin-auto") || "Scheduled";
	}

	function escapeHtml(value) {
		return String(value)
			.replace(/&/g, "&amp;")
			.replace(/</g, "&lt;")
			.replace(/>/g, "&gt;")
			.replace(/"/g, "&quot;");
	}

	function ensureFlag(cell, className, text) {
		var flag = cell.querySelector("." + className);
		if (!text) {
			if (flag) {
				flag.remove();
			}
			return;
		}
		if (!flag) {
			flag = document.createElement("span");
			flag.className = className;
			cell.appendChild(flag);
		}
		flag.textContent = text;
	}

	function isRunning(job) {
		if (!job) {
			return false;
		}
		return String(job.outcome).toUpperCase() === "RUNNING" || !!inflight[job.id] || !!triggered[job.id];
	}

	function applyRow(row, job) {
		var running = isRunning(job);
		var failed = String(job.outcome).toUpperCase() === "FAILED" && !running;
		row.classList.toggle("is-running", running);
		row.classList.toggle("is-failed", failed);
		row.classList.toggle("is-paused", !!job.paused && !running);
		row.classList.toggle("is-triggered", !!triggered[job.id]);
		var nameCell = row.querySelector(".job-name");
		if (nameCell) {
			var flagText = "";
			if (running) {
				flagText = triggered[job.id] ? label("triggered") : label("running");
			}
			ensureFlag(nameCell, "live-flag", flagText);
			ensureFlag(nameCell, "paused-flag", job.paused ? label("paused") : "");
		}
		var last = row.querySelector(".last-run");
		if (last) {
			var stamp = last.querySelector(".stamp");
			if (stamp) {
				stamp.textContent = job.lastRunDisplay || formatInstant(job.lastRunAt);
			}
		}
		var durationCell = row.querySelector(".duration-cell");
		if (durationCell) {
			var durationText = job.durationDisplay || formatDuration(job.lastDurationMillis);
			durationCell.textContent = durationText && !running ? durationText : noneLabel;
		}
		var next = row.querySelector(".next-run");
		if (next) {
			if (job.paused) {
				next.textContent = noneLabel;
			}
			else {
				next.textContent = job.nextRunDisplay || formatInstant(job.nextRunAt);
				if (!job.nextRunDisplay && !job.nextRunAt) {
					next.textContent = noneLabel;
				}
			}
		}
		var result = row.querySelector(".result");
		if (result) {
			var outcomeEl = result.querySelector(".outcome");
			if (outcomeEl) {
				outcomeEl.className = outcomeClass(running ? "running" : job.outcome);
				outcomeEl.textContent = outcomeText(running ? "running" : job.outcome);
			}
			var error = result.querySelector(".error");
			if (error) {
				error.remove();
			}
		}
		var runBtn = row.querySelector(".run-now");
		if (runBtn) {
			runBtn.disabled = running;
			runBtn.textContent = running ? label("action-running") : label("action-run");
		}
		row.setAttribute("data-search", (job.name + " " + (job.kind || "") + " " + (job.schedule || "") + " "
			+ (running ? "running" : "") + " " + (failed ? "failed" : "")).toLowerCase());
	}

	function markRunningLocal(id, name) {
		triggered[id] = name;
		inflight[id] = true;
		if (page === "detail") {
			body.classList.add("is-running");
			applyLive([{ id: id, name: name }], [name]);
			var outcome = document.getElementById("detail-outcome");
			if (outcome) {
				outcome.className = outcomeClass("running");
				outcome.textContent = outcomeText("running");
			}
			var flag = document.getElementById("detail-running-flag");
			if (!flag && outcome && outcome.parentNode) {
				flag = document.createElement("span");
				flag.id = "detail-running-flag";
				flag.className = "live-flag";
				outcome.parentNode.appendChild(flag);
			}
			if (flag) {
				flag.textContent = label("triggered") || label("running");
			}
			var btn = document.querySelector(".run-now");
			if (btn) {
				btn.disabled = true;
				btn.textContent = label("action-running");
			}
			showBanner(notice, format(label("started"), name));
			showBanner(alertBox, "");
			return;
		}
		var row = document.querySelector('tr[data-job-id="' + cssEscape(id) + '"]');
		if (row) {
			applyRow(row, { id: id, name: name, outcome: "RUNNING", paused: false });
		}
		applyLive(runningFromDom(), [name]);
		showBanner(notice, format(label("started"), name));
		showBanner(alertBox, "");
	}

	function runningFromDom() {
		var rows = document.querySelectorAll("tr.is-running");
		var list = [];
		for (var i = 0; i < rows.length; i++) {
			list.push({
				id: rows[i].getAttribute("data-job-id"),
				name: rows[i].getAttribute("data-job-name")
			});
		}
		return list;
	}

	function applyJobs(jobs) {
		if (!jobs) {
			return;
		}
		for (var i = 0; i < jobs.length; i++) {
			var job = jobs[i];
			if (String(job.outcome).toUpperCase() !== "RUNNING" && !inflight[job.id]) {
				delete triggered[job.id];
			}
			var row = document.querySelector('tr[data-job-id="' + cssEscape(job.id) + '"]');
			if (row) {
				applyRow(row, job);
			}
		}
	}

	function applyDetail(job, history) {
		if (!job) {
			return;
		}
		var running = isRunning(job);
		if (!running && !inflight[job.id]) {
			delete triggered[job.id];
		}
		body.classList.toggle("is-running", running);
		applyLive(running ? [{ id: job.id, name: job.name }] : [], running ? [job.name] : []);
		var outcome = document.getElementById("detail-outcome");
		if (outcome) {
			outcome.className = outcomeClass(running ? "running" : job.outcome);
			outcome.textContent = outcomeText(running ? "running" : job.outcome);
		}
		var flag = document.getElementById("detail-running-flag");
		if (running) {
			if (!flag && outcome && outcome.parentNode) {
				flag = document.createElement("span");
				flag.id = "detail-running-flag";
				flag.className = "live-flag";
				outcome.parentNode.appendChild(flag);
			}
			if (flag) {
				flag.textContent = triggered[job.id] ? label("triggered") : label("running");
			}
		}
		else if (flag) {
			flag.remove();
		}
		var detailError = document.getElementById("detail-error");
		if (job.errorSummary && !running) {
			if (!detailError && outcome && outcome.parentNode) {
				detailError = document.createElement("span");
				detailError.id = "detail-error";
				detailError.className = "error";
				outcome.parentNode.appendChild(detailError);
			}
			if (detailError) {
				detailError.textContent = job.errorSummary;
			}
		}
		else if (detailError) {
			detailError.remove();
		}
		var last = document.getElementById("detail-last-run");
		if (last) {
			last.textContent = job.lastRunDisplay || formatInstant(job.lastRunAt);
		}
		var duration = document.getElementById("detail-duration");
		if (duration) {
			var durationText = job.durationDisplay || formatDuration(job.lastDurationMillis);
			duration.textContent = durationText && !running ? durationText : noneLabel;
		}
		var next = document.getElementById("detail-next-run");
		if (next) {
			if (job.paused) {
				next.textContent = noneLabel;
			}
			else {
				next.textContent = job.nextRunDisplay || formatInstant(job.nextRunAt);
				if (!job.nextRunDisplay && !job.nextRunAt) {
					next.textContent = noneLabel;
				}
			}
		}
		var btn = document.querySelector(".run-now");
		if (btn) {
			btn.disabled = running;
			btn.textContent = running ? label("action-running") : label("action-run");
		}
		if (history) {
			var ok = 0;
			var fail = 0;
			for (var i = 0; i < history.length; i++) {
				var out = String(history[i].outcome || "").toUpperCase();
				if (out === "SUCCESS") {
					ok++;
				}
				else if (out === "FAILED") {
					fail++;
				}
			}
			var recorded = ok + fail;
			setCount("job-ok-count", ok);
			setCount("job-fail-count", fail);
			setWidth("job-ok-bar", recorded ? Math.round((ok * 100) / recorded) : 0);
			setWidth("job-fail-bar", recorded ? Math.round((fail * 100) / recorded) : 0);
		}
	}

	function poll() {
		if (document.hidden) {
			return;
		}
		if (page === "detail") {
			var id = body.getAttribute("data-job-id");
			if (!id) {
				return;
			}
			fetch(apiUrl("/jobs/" + encodeURIComponent(id)), { headers: { Accept: "application/json" } })
				.then(function (res) { return res.json(); })
				.then(function (data) {
					applyDetail(data.job, data.history);
				})
				.catch(function () { /* keep the last painted state */ });
			return;
		}
		var query = document.getElementById("q");
		var url = apiUrl("/jobs");
		var params = [];
		if (query && query.value.trim()) {
			params.push("q=" + encodeURIComponent(query.value.trim()));
		}
		if (page === "groups") {
			var status = body.getAttribute("data-status");
			var kind = body.getAttribute("data-kind");
			if (status) {
				params.push("status=" + encodeURIComponent(status));
			}
			if (kind) {
				params.push("kind=" + encodeURIComponent(kind));
			}
		}
		if (params.length) {
			url += "?" + params.join("&");
		}
		fetch(url, { headers: { Accept: "application/json" } })
			.then(function (res) { return res.json(); })
			.then(function (data) {
				applyJobs(data.jobs);
				applyStats(data.stats);
			})
			.catch(function () { /* keep the last painted state */ });
	}

	function startPolling() {
		if (pollTimer) {
			clearInterval(pollTimer);
		}
		pollTimer = setInterval(poll, Object.keys(inflight).length || Object.keys(triggered).length ? 700 : 2000);
	}

	function bindSearch() {
		var input = document.getElementById("q");
		if (!input) {
			return;
		}
		input.addEventListener("input", function () {
			var needle = input.value.trim().toLowerCase();
			var rows = document.querySelectorAll("#jobs-table tbody tr[data-search]");
			for (var i = 0; i < rows.length; i++) {
				var haystack = rows[i].getAttribute("data-search") || "";
				rows[i].hidden = needle !== "" && haystack.indexOf(needle) === -1;
			}
		});
	}

	function applyHistoryFilter() {
		var tbody = document.getElementById("history-bars");
		if (!tbody) {
			return;
		}
		var rows = tbody.querySelectorAll("tr");
		if (!rows.length) {
			return;
		}
		var qEl = document.getElementById("history-q");
		var statusEl = document.getElementById("history-status");
		var kindEl = document.getElementById("history-kind");
		var originEl = document.getElementById("history-origin");
		var q = qEl ? qEl.value.trim().toLowerCase() : "";
		var status = statusEl ? statusEl.value : "";
		var kind = kindEl ? kindEl.value : "";
		var origin = originEl ? originEl.value : "";
		var shown = 0;
		for (var i = 0; i < rows.length; i++) {
			var row = rows[i];
			var name = (row.getAttribute("data-name") || "").toLowerCase();
			var rowKind = row.getAttribute("data-kind") || "";
			var rowOrigin = row.getAttribute("data-origin") || "";
			var fail = Number(row.getAttribute("data-fail") || 0);
			var ok = Number(row.getAttribute("data-ok") || 0);
			var match = true;
			if (q && name.indexOf(q) === -1) {
				match = false;
			}
			if (kind && rowKind !== kind) {
				match = false;
			}
			if (origin && rowOrigin !== origin) {
				match = false;
			}
			if (status === "failed" && fail <= 0) {
				match = false;
			}
			if (status === "success" && ok <= 0) {
				match = false;
			}
			row.hidden = !match;
			if (match) {
				shown++;
			}
		}
		var table = document.getElementById("history-chart");
		var none = document.getElementById("history-filter-empty");
		if (table) {
			table.hidden = shown === 0;
		}
		if (none) {
			none.hidden = shown !== 0;
		}
	}

	function bindHistoryFilter() {
		var form = document.getElementById("history-filter");
		if (!form) {
			return;
		}
		form.addEventListener("submit", function (event) {
			event.preventDefault();
		});
		var controls = form.querySelectorAll("input, select");
		for (var i = 0; i < controls.length; i++) {
			controls[i].addEventListener("input", applyHistoryFilter);
			controls[i].addEventListener("change", applyHistoryFilter);
		}
	}

	function bindActions() {
		document.addEventListener("submit", function (event) {
			var form = event.target;
			if (!form.classList || !form.classList.contains("js-job-action")) {
				return;
			}
			var action = form.getAttribute("data-action");
			var id = form.getAttribute("data-job-id");
			var name = form.getAttribute("data-job-name") || id;
			if (!action || !id) {
				return;
			}
			event.preventDefault();
			if (action === "run") {
				markRunningLocal(id, name);
				startPolling();
			}
			fetch(apiUrl("/jobs/" + encodeURIComponent(id) + "/" + action), {
				method: "POST",
				headers: csrfHeaders(form),
				credentials: "same-origin"
			})
				.then(function (res) {
					return res.json().then(function (data) {
						return { ok: res.ok, status: res.status, data: data };
					});
				})
				.then(function (result) {
					delete inflight[id];
					if (!result.ok) {
						delete triggered[id];
						showBanner(notice, "");
						showBanner(alertBox, (result.data && result.data.error) || name);
						poll();
						startPolling();
						return;
					}
					if (action === "run") {
						var job = result.data && result.data.job;
						if (job && String(job.outcome).toUpperCase() !== "RUNNING") {
							delete triggered[id];
							showBanner(notice, format(label("done"), name));
							if (page === "detail") {
								window.location.reload();
								return;
							}
						}
					}
					if (action === "pause" || action === "resume") {
						window.location.reload();
						return;
					}
					poll();
					startPolling();
				})
				.catch(function (error) {
					delete inflight[id];
					delete triggered[id];
					showBanner(notice, "");
					showBanner(alertBox, error.message || name);
					poll();
					startPolling();
				});
		});
	}

	bindSearch();
	bindHistoryFilter();
	bindActions();
	startPolling();
	document.addEventListener("visibilitychange", function () {
		if (!document.hidden) {
			poll();
		}
	});
})();
