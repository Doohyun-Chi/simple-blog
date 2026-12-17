package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.Map;

import com.simpleblog.config.ClockConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** The title, slug and hash tag patterns of templates. User 101 is me with the nick Tony, 202 someone else. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = """
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, HASH_TAGS, CREATED_DATETIME, MODIFIED_DATETIME) values
		(9001, 'Daily', 'log', 'template-daily', 'template', 'draft', 101, '{yyyy}-{mm}, {author}, log', '2026-11-01 00:00:00',
		  '2026-11-01 00:00:00'),
		(9002, 'Plain', 'plain', 'template-plain', 'template', 'draft', 101, 'Book, {foo}', '2026-11-02 00:00:00', '2026-11-02 00:00:00'),
		(9003, 'Theirs', 'theirs', 'template-theirs', 'template', 'publish', 202, null, '2026-11-03 00:00:00', '2026-11-03 00:00:00');
		insert into tb_post_template (POST_ID, SLUG, STATUS, AUTHOR_ID, TEMPLATE_NAME, PURPOSE, TITLE_PATTERN, SLUG_PATTERN,
		  MODIFIED_DATETIME) values
		(9001, 'template-daily', 'draft', 101, 'Daily', null, '기록: {yyyy}-{mm}-{dd} W{ww}', 'log-{yyyy}-{mm}-{dd}', '2026-11-01 00:00:00'),
		(9002, 'template-plain', 'draft', 101, 'Plain', null, null, null, '2026-11-02 00:00:00'),
		(9003, 'template-theirs', 'publish', 202, 'Theirs', null, '{author} 일지', null, '2026-11-03 00:00:00');
		insert into tb_user_setting (USER_ID, NICK, MAIN_THEME, SUB_THEME, ABOUT_NAME, ABOUT_SLUG, WORKING_NAME, WORKING_SLUG,
		  MODIFIED_DATE) values
		(101, 'Tony', 'm', 's', 'a', 'about', 'w', 'working', '2026-11-01 00:00:00'),
		(202, 'Writer', 'm', 's', 'a', 'about', 'w', 'working', '2026-11-01 00:00:00');
		""")
class TemplatePatternControllerTests {

	private static final String TEMPLATES = "/public/api/v1/templates";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	private static OidcLoginRequestPostProcessor me() {
		return TestUsers.signedInWithId("me@example.com", 101);
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.with(me()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private static String today(String format) {
		return LocalDate.now(ClockConfig.SITE_ZONE).format(DateTimeFormatter.ofPattern(format));
	}

	@Test
	void listsThePatternsAndTheTitleAndSlugAPostStartedTodayWouldGet() throws Exception {
		String week = weekOfToday();
		this.mockMvc.perform(get(TEMPLATES).with(me()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.templates[0].slug").value("template-plain"))
			.andExpect(jsonPath("$.templates[0].titlePattern").isEmpty())
			.andExpect(jsonPath("$.templates[0].slugPattern").isEmpty())
			.andExpect(jsonPath("$.templates[0].startTitle").isEmpty())
			.andExpect(jsonPath("$.templates[0].startSlug").isEmpty())
			.andExpect(jsonPath("$.templates[1].slug").value("template-daily"))
			.andExpect(jsonPath("$.templates[1].titlePattern").value("기록: {yyyy}-{mm}-{dd} W{ww}"))
			.andExpect(jsonPath("$.templates[1].slugPattern").value("log-{yyyy}-{mm}-{dd}"))
			.andExpect(jsonPath("$.templates[1].startTitle").value("기록: " + today("yyyy-MM-dd") + " W" + week))
			.andExpect(jsonPath("$.templates[1].startSlug").value("log-" + today("yyyy-MM-dd")));
	}

	@Test
	void fillsTheAuthorWithTheRequesterAndNotWithTheTemplatesOwner() throws Exception {
		this.mockMvc.perform(get(TEMPLATES).with(me()))
			.andExpect(jsonPath("$.templates[2].slug").value("template-theirs"))
			.andExpect(jsonPath("$.templates[2].author").value("Writer"))
			.andExpect(jsonPath("$.templates[2].titlePattern").value("{author} 일지"))
			.andExpect(jsonPath("$.templates[2].startTitle").value("Tony 일지"));
		this.jdbcTemplate.update("update tb_user_setting set NICK = null where USER_ID = 101");
		this.entityManager.clear();
		this.mockMvc.perform(get(TEMPLATES).with(me())).andExpect(jsonPath("$.templates[2].startTitle").value("일지"));
	}

	@Test
	void keepsThePatternsWhenCreatingAndDropsBlankOnes() throws Exception {
		this.mockMvc.perform(json(post(TEMPLATES), """
				{"name": "Weekly", "slug": "template-weekly", "titlePattern": "주간 {yyyy}-W{ww}", "slugPattern": "  "}"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.titlePattern").value("주간 {yyyy}-W{ww}"))
			.andExpect(jsonPath("$.slugPattern").isEmpty())
			.andExpect(jsonPath("$.startTitle").value("주간 " + today("yyyy") + "-W" + weekOfToday()))
			.andExpect(jsonPath("$.startSlug").isEmpty());
		this.entityManager.flush();
		Map<String, Object> row = this.jdbcTemplate.queryForMap(
				"select TITLE_PATTERN, SLUG_PATTERN from tb_post_template where SLUG = 'template-weekly'");
		assertThat(row).containsEntry("TITLE_PATTERN", "주간 {yyyy}-W{ww}").containsEntry("SLUG_PATTERN", null);
	}

	private static String weekOfToday() {
		return "%02d".formatted(LocalDate.now(ClockConfig.SITE_ZONE).get(WeekFields.ISO.weekOfWeekBasedYear()));
	}

	@Test
	void replacesThePatternsAsAWholeWhenUpdating() throws Exception {
		this.mockMvc.perform(json(put(TEMPLATES + "/template-daily"), """
				{"name": "Daily", "slugPattern": "day-{dd}"}"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.titlePattern").isEmpty())
			.andExpect(jsonPath("$.slugPattern").value("day-{dd}"))
			.andExpect(jsonPath("$.startSlug").value("day-" + today("dd")));
		this.entityManager.flush();
		assertThat(this.jdbcTemplate.queryForObject("select TITLE_PATTERN from tb_post_template where POST_ID = 9001", String.class))
			.isNull();
	}

	@Test
	void refusesAnAuthorInTheSlugPatternASlugThatFillsBadlyAndTooLongPatterns() throws Exception {
		String[] bodies = {
			"{\"name\": \"T\", \"slug\": \"template-t\", \"slugPattern\": \"log-{author}\"}",
			"{\"name\": \"T\", \"slug\": \"template-t\", \"slugPattern\": \"log {dd}\"}",
			"{\"name\": \"T\", \"slug\": \"template-t\", \"slugPattern\": \"log-{foo}\"}",
			"{\"name\": \"T\", \"slug\": \"template-t\", \"titlePattern\": \"" + "x".repeat(131) + "\"}",
			"{\"name\": \"T\", \"slug\": \"template-t\", \"slugPattern\": \"" + "x".repeat(201) + "\"}" };
		for (String body : bodies) {
			this.mockMvc.perform(json(post(TEMPLATES), body)).andExpect(status().isBadRequest());
			this.mockMvc.perform(json(put(TEMPLATES + "/template-daily"), body.replace(", \"slug\": \"template-t\"", "")))
				.andExpect(status().isBadRequest());
		}
	}

	@Test
	void fillsThePlaceholdersOfTheHashTagsWhenStartingAPost() throws Exception {
		this.mockMvc.perform(json(post(TEMPLATES + "/template-daily/post"), """
				{"title": "기록", "slug": "log-today"}"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.hashTags").value(today("yyyy-MM") + ", Tony, log"));
	}

	@Test
	void keepsTheNickAsOneTagAndLeavesNoTokenWithoutANick() throws Exception {
		this.jdbcTemplate.update("update tb_user_setting set NICK = 'Tony Kim, Jr' where USER_ID = 101");
		this.entityManager.clear();
		this.mockMvc.perform(json(post(TEMPLATES + "/template-daily/post"), """
				{"title": "기록", "slug": "log-today"}"""))
			.andExpect(jsonPath("$.hashTags").value(today("yyyy-MM") + ", TonyKimJr, log"));
		this.jdbcTemplate.update("update tb_user_setting set NICK = null where USER_ID = 101");
		this.entityManager.clear();
		this.mockMvc.perform(json(post(TEMPLATES + "/template-daily/post"), """
				{"title": "기록", "slug": "log-today"}"""))
			.andExpect(jsonPath("$.hashTags").value(today("yyyy-MM") + ", , log"));
	}

	@Test
	void leavesTheHashTagsOfATemplateWithoutPlaceholdersAsStored() throws Exception {
		this.mockMvc.perform(json(post(TEMPLATES + "/template-plain/post"), """
				{"title": "Plain", "slug": "plain-post"}"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.hashTags").value("Book, {foo}"));
	}

}
