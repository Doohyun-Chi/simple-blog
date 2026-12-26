package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import com.simpleblog.dto.McpPostDecisions;
import com.simpleblog.dto.McpPostDecisions.Row;
import com.simpleblog.exception.McpToolException;
import org.junit.jupiter.api.Test;

class DecisionLogTests {

	private static final String LOG = """
			# Notes

			## Decision Log

			| # | 날짜 | 질문 | 결정 | 근거 |
			| - | ---- | ---- | ---- | ---- |
			| 2 | 2026-12-02 | Q2 | D2 | R2 |
			| ~~3~~ | 2026-12-03 | Q3 | D3 | R3 \\| escaped |
			| 5 | 2026-12-05 | Q5 | D5 | R5 |

			| 9 | not in the first table | Q | D | R |
			""";

	@Test
	void readsTheRowsWithTheIdsAskedFor() {
		McpPostDecisions answer = DecisionLog.answer("notes", 4, LOG, List.of(3L, 4L), null);
		assertThat(answer.heading()).isEqualTo("## Decision Log");
		assertThat(answer.header()).isEqualTo("| # | 날짜 | 질문 | 결정 | 근거 |\n| - | ---- | ---- | ---- | ---- |");
		assertThat(answer.rows()).containsExactly(new Row(3, "| ~~3~~ | 2026-12-03 | Q3 | D3 | R3 \\| escaped |"));
		assertThat(answer.missing()).containsExactly(4L);
	}

	@Test
	void readsTheRowsFromAnIdOnInTheOrderOfTheTable() {
		McpPostDecisions answer = DecisionLog.answer("notes", 4, LOG, null, 3L);
		assertThat(answer.rows()).extracting(Row::id).containsExactly(3L, 5L);
		assertThat(answer.missing()).isEmpty();
	}

	@Test
	void keepsARowOnceWhenItsIdIsAskedTwice() {
		McpPostDecisions answer = DecisionLog.answer("notes", 4, LOG, List.of(5L, 5L), null);
		assertThat(answer.rows()).extracting(Row::id).containsExactly(5L);
		assertThat(answer.missing()).isEmpty();
	}

	@Test
	void readsTheLastDecisionLogWhenThereAreSeveral() {
		String content = "## Decision Log\n\n| # | x |\n| - | - |\n| 1 | first |\n\n### Decision Log\n\n| # | x |\n| - | - |\n| 1 | last |\n";
		McpPostDecisions answer = DecisionLog.answer("notes", 1, content, List.of(1L), null);
		assertThat(answer.heading()).isEqualTo("### Decision Log");
		assertThat(answer.rows()).extracting(Row::row).containsExactly("| 1 | last |");
	}

	@Test
	void refusesAPostWithoutADecisionLogOrWithoutATable() {
		assertThatThrownBy(() -> DecisionLog.answer("plain", 0, "## Other\n\ntext\n", List.of(1L), null))
			.isInstanceOf(McpToolException.class)
			.hasMessageContaining("Decision Log");
		assertThatThrownBy(() -> DecisionLog.answer("plain", 0, "## Decision Log\n\ntext\n", List.of(1L), null))
			.isInstanceOf(McpToolException.class)
			.hasMessageContaining("no table");
	}

}
