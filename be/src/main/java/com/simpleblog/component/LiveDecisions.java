package com.simpleblog.component;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import com.simpleblog.entity.DecisionStatus;

/**
 * The decision in force of an issue: the latest row that is not an opinion, when that row is live. A revoked decision leaves no live one,
 * so a new decision may follow it; an opinion never counts. The rows are given in id order and may be entities or views.
 */
public final class LiveDecisions {

	private LiveDecisions() {
	}

	public static <T> Optional<T> of(List<T> rowsInIdOrder, Function<T, DecisionStatus> statusOf) {
		for (int index = rowsInIdOrder.size() - 1; index >= 0; index--) {
			T row = rowsInIdOrder.get(index);
			DecisionStatus status = statusOf.apply(row);
			if (status != DecisionStatus.OPINION) {
				return status.isLive() ? Optional.of(row) : Optional.empty();
			}
		}
		return Optional.empty();
	}

}
