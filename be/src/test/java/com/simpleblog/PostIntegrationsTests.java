package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import com.simpleblog.component.PostIntegrations;
import com.simpleblog.entity.IntegrationType;
import com.simpleblog.exception.InvalidPostException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * The rules of {@link PostIntegrations} against H2: a save adds and removes only the difference, a copy connects the integrations of the
 * source only, and a null list changes nothing. The posts are made of ids only; TB_POST_INTEGRATION has no foreign key.
 */
@SpringBootTest
@Transactional
class PostIntegrationsTests {

	private static final LocalDateTime FIRST = LocalDateTime.of(2026, 12, 1, 10, 0);

	private static final LocalDateTime LATER = LocalDateTime.of(2026, 12, 2, 10, 0);

	@Autowired
	private PostIntegrations integrations;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void aNewIntegrationGetsARowAtTheSaveTime() {
		this.integrations.keep(5001, List.of(IntegrationType.ARCHITECTURE), FIRST);
		assertThat(this.integrations.listOf(5001)).containsExactly(IntegrationType.ARCHITECTURE);
		assertThat(connectedAt(5001)).isEqualTo(FIRST);
	}

	@Test
	void aKeptIntegrationKeepsItsRowAndItsTime() {
		this.integrations.keep(5001, List.of(IntegrationType.ARCHITECTURE), FIRST);
		this.integrations.keep(5001, List.of(IntegrationType.ARCHITECTURE), LATER);
		assertThat(connectedAt(5001)).isEqualTo(FIRST);
	}

	@Test
	void aNullListChangesNothing() {
		this.integrations.keep(5001, List.of(IntegrationType.ARCHITECTURE), FIRST);
		this.integrations.keep(5001, null, LATER);
		assertThat(this.integrations.listOf(5001)).containsExactly(IntegrationType.ARCHITECTURE);
	}

	@Test
	void aRepeatedValueCountsOnce() {
		this.integrations.keep(5001, List.of(IntegrationType.ARCHITECTURE, IntegrationType.ARCHITECTURE), FIRST);
		assertThat(this.integrations.listOf(5001)).hasSize(1);
	}

	@Test
	void anEmptyListRemovesEveryRow() {
		this.integrations.keep(5001, List.of(IntegrationType.ARCHITECTURE), FIRST);
		this.integrations.keep(5001, List.of(), LATER);
		assertThat(this.integrations.listOf(5001)).isEmpty();
	}

	@Test
	void aCopyConnectsTheSourceIntegrationsOnly() {
		this.integrations.keep(5001, List.of(IntegrationType.ARCHITECTURE), FIRST);
		this.integrations.copy(5001, 5002, LATER);
		assertThat(this.integrations.listOf(5002)).containsExactly(IntegrationType.ARCHITECTURE);
		assertThat(connectedAt(5002)).isEqualTo(LATER);
		assertThat(this.integrations.mapOf(List.of(5001L, 5002L, 5003L))).containsOnlyKeys(5001L, 5002L);
	}

	@Test
	void removeDeletesOnlyTheRowsOfThePost() {
		this.integrations.keep(5001, List.of(IntegrationType.ARCHITECTURE), FIRST);
		this.integrations.keep(5004, List.of(IntegrationType.ARCHITECTURE), FIRST);
		this.integrations.remove(5001);
		assertThat(this.integrations.listOf(5001)).isEmpty();
		assertThat(this.integrations.listOf(5004)).containsExactly(IntegrationType.ARCHITECTURE);
	}

	@Test
	void aNullValueInTheListIsRefused() {
		assertThatThrownBy(() -> PostIntegrations.requireKnown(Arrays.asList(IntegrationType.ARCHITECTURE, null)))
			.isInstanceOf(InvalidPostException.class);
	}

	private LocalDateTime connectedAt(long postId) {
		return this.jdbcTemplate.queryForObject("select created_datetime from tb_post_integration where post_id = ?", LocalDateTime.class,
				postId);
	}

}
