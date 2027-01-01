package com.simpleblog.component;

import java.time.Duration;
import java.time.LocalDateTime;

/** A stretch of time of a worklog, from {@code start} to {@code end}. Two spans overlap only when they share some time; touching ends do not. */
public record WorklogSpan(LocalDateTime start, LocalDateTime end) {

	public long seconds() {
		return Duration.between(this.start, this.end).getSeconds();
	}

	public boolean overlaps(WorklogSpan other) {
		return this.start.isBefore(other.end) && other.start.isBefore(this.end);
	}

}
