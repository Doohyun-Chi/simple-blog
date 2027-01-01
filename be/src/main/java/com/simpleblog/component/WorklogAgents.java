package com.simpleblog.component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.simpleblog.dto.WorklogAgentView;
import com.simpleblog.dto.WorklogUsageView;
import com.simpleblog.entity.WorklogEntry;
import com.simpleblog.entity.WorklogEntryKind;
import com.simpleblog.entity.WorklogUsage;

/** The per-agent sums of a worklog's AGENT entries and the per-model sums of their usage. Plain data, no database access. */
public final class WorklogAgents {

	private WorklogAgents() {
	}

	/** One item per agent of the AGENT entries, by agent name; the usage is summed over the entries of that agent. */
	public static List<WorklogAgentView> agentsOf(List<WorklogEntry> entries, List<WorklogUsage> usage) {
		Map<String, List<WorklogEntry>> byAgent = new TreeMap<>();
		entries.stream()
			.filter((entry) -> entry.kind() == WorklogEntryKind.AGENT)
			.forEach((entry) -> byAgent.computeIfAbsent(entry.agentName(), (name) -> new ArrayList<>()).add(entry));
		List<WorklogAgentView> agents = new ArrayList<>();
		byAgent.forEach((name, agentEntries) -> agents.add(agentOf(name, agentEntries, usage)));
		return agents;
	}

	private static WorklogAgentView agentOf(String name, List<WorklogEntry> entries, List<WorklogUsage> usage) {
		Set<Long> entryIds = entries.stream().map(WorklogEntry::id).collect(Collectors.toSet());
		List<WorklogUsage> rows = usage.stream().filter((row) -> entryIds.contains(row.id().entryId())).toList();
		long duration = entries.stream().mapToLong((entry) -> spanOf(entry).seconds()).sum();
		long active = entries.stream().mapToLong((entry) -> entry.activeSeconds() == null ? 0 : entry.activeSeconds()).sum();
		return new WorklogAgentView(name, duration, active, usageOf(rows));
	}

	/** The span of an entry, from its start to its end. */
	public static WorklogSpan spanOf(WorklogEntry entry) {
		return new WorklogSpan(entry.startedDatetime(), entry.endedDatetime());
	}

	/** The usage summed per model, by model name. */
	public static List<WorklogUsageView> usageOf(Collection<WorklogUsage> rows) {
		Map<String, long[]> sums = new TreeMap<>();
		for (WorklogUsage row : rows) {
			sums.computeIfAbsent(row.id().model(), (model) -> new long[5]);
			add(sums.get(row.id().model()), row);
		}
		return sums.entrySet().stream()
			.sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
			.map((sum) -> viewOf(sum.getKey(), sum.getValue()))
			.toList();
	}

	private static void add(long[] sum, WorklogUsage row) {
		sum[0] += row.callCount();
		sum[1] += row.outputTokens();
		sum[2] += row.cacheReadTokens();
		sum[3] += row.cacheWriteTokens();
		sum[4] += row.uncachedInputTokens();
	}

	private static WorklogUsageView viewOf(String model, long[] sum) {
		return new WorklogUsageView(model, sum[0], sum[1], sum[2], sum[3], sum[4]);
	}

}
