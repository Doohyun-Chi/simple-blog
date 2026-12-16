package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.LocalDate;

import com.simpleblog.component.PostFieldRules;
import com.simpleblog.component.TemplatePattern;
import com.simpleblog.config.ClockConfig;
import com.simpleblog.exception.InvalidPostException;
import org.junit.jupiter.api.Test;

/** The placeholders of the title, slug and hash tag patterns, on fixed days. */
class TemplatePatternTests {

	private static TemplatePattern patternsOn(LocalDate day) {
		Clock clock = Clock.fixed(day.atTime(12, 0).atZone(ClockConfig.SITE_ZONE).toInstant(), ClockConfig.SITE_ZONE);
		return new TemplatePattern(new PostFieldRules(130, 200), clock);
	}

	private final TemplatePattern december = patternsOn(LocalDate.of(2026, 12, 16));

	@Test
	void fillsTheDatePlaceholdersWithTheIsoWeek() {
		assertThat(this.december.titleOf("기록: {yyyy}-{mm}-{dd} W{ww}", "Tony")).isEqualTo("기록: 2026-12-16 W51");
		assertThat(this.december.slugOf("log-{yyyy}-{mm}-{dd}")).isEqualTo("log-2026-12-16");
		assertThat(this.december.hashTagsOf("{yyyy}-{mm}, 기록", "Tony")).isEqualTo("2026-12, 기록");
	}

	@Test
	void takesTheIsoWeekAcrossTheYearBoundary() {
		TemplatePattern newYear = patternsOn(LocalDate.of(2027, 1, 1));
		assertThat(newYear.slugOf("{yyyy}-w{ww}")).isEqualTo("2027-w53");
		assertThat(patternsOn(LocalDate.of(2027, 1, 4)).slugOf("{yyyy}-w{ww}")).isEqualTo("2027-w01");
		assertThat(patternsOn(LocalDate.of(2024, 12, 30)).slugOf("{yyyy}-w{ww}")).isEqualTo("2024-w01");
	}

	@Test
	void fillsTheAuthorIntoTitleAndTagsAndStripsTheTitleWithoutANick() {
		assertThat(this.december.titleOf("{author} 일지", "Tony")).isEqualTo("Tony 일지");
		assertThat(this.december.titleOf("{author} 일지", null)).isEqualTo("일지");
		assertThat(this.december.titleOf("일지 {author}", "")).isEqualTo("일지");
		assertThat(this.december.hashTagsOf("log, {author}", null)).isEqualTo("log, ");
	}

	@Test
	void keepsTheNickAsOneTagByRemovingItsWhitespaceAndCommas() {
		assertThat(this.december.hashTagsOf("{author}, log", "Tony Kim, Jr")).isEqualTo("TonyKimJr, log");
		assertThat(this.december.titleOf("{author}", "Tony Kim, Jr")).isEqualTo("Tony Kim, Jr");
	}

	@Test
	void leavesUnknownBracesAsWrittenAndFillsOnlyOnce() {
		assertThat(this.december.titleOf("{foo} {YYYY} {dd}", "Tony")).isEqualTo("{foo} {YYYY} 16");
		assertThat(this.december.titleOf("{author} {dd}", "{dd}")).isEqualTo("{dd} 16");
		assertThat(this.december.titleOf("{author}", "a$1\\b")).isEqualTo("a$1\\b");
	}

	@Test
	void answersNullForNoPatternAndDropsABlankOne() {
		assertThat(this.december.titleOf(null, "Tony")).isNull();
		assertThat(this.december.slugOf(null)).isNull();
		assertThat(this.december.hashTagsOf(null, "Tony")).isNull();
		assertThat(TemplatePattern.normalized("  ")).isNull();
		assertThat(TemplatePattern.normalized(null)).isNull();
		assertThat(TemplatePattern.normalized("log-{dd}")).isEqualTo("log-{dd}");
	}

	@Test
	void acceptsPatternsThatFillToAValidSlug() {
		this.december.requireValid("기록: {yyyy}", "log-{yyyy}-{mm}-{dd}-w{ww}");
		this.december.requireValid(null, null);
		this.december.requireValid("x".repeat(130), "x".repeat(200));
	}

	@Test
	void refusesAnAuthorInTheSlugAndASlugThatFillsBadly() {
		assertThatThrownBy(() -> this.december.requireValid(null, "log-{author}")).isInstanceOf(InvalidPostException.class);
		assertThatThrownBy(() -> this.december.requireValid(null, "log {dd}")).isInstanceOf(InvalidPostException.class);
		assertThatThrownBy(() -> this.december.requireValid(null, "log-{foo}")).isInstanceOf(InvalidPostException.class);
	}

	@Test
	void refusesPatternsLongerThanTheirColumns() {
		assertThatThrownBy(() -> this.december.requireValid("x".repeat(131), null)).isInstanceOf(InvalidPostException.class);
		assertThatThrownBy(() -> this.december.requireValid(null, "x".repeat(201))).isInstanceOf(InvalidPostException.class);
	}

}
