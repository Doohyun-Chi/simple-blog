package com.simpleblog.entity;

import java.time.LocalDateTime;

/** What an entry records when it is made: its stage and summary, the agent, and the interval it covers. Null fields are those of a STALLED row. */
public record WorkedInterval(WorklogStage stage, String summary, String agentName, LocalDateTime start, LocalDateTime end) {
}
