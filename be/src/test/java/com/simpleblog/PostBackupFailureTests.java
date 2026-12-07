package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;

import com.simpleblog.component.PostHistoryStore;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.BackupProcessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** A backup that fails is logged and goes no further: the save, and the thumbnail and the summary of the post, are what they were. */
@SpringBootTest
@AutoConfigureMockMvc
class PostBackupFailureTests {

	@MockitoBean
	private PostHistoryStore store;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PostRepository postRepository;

	@BeforeEach
	void addTheOwner() {
		this.jdbcTemplate.update("delete from tb_post");
		this.jdbcTemplate.update("delete from tb_user");
		this.jdbcTemplate.update("insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values (1, 'owner@example.com', 'google', now())");
	}

	@AfterEach
	void removeCommittedRows() {
		this.jdbcTemplate.update("delete from tb_post");
		this.jdbcTemplate.update("delete from tb_user");
	}

	@Test
	void stillProcessesTheThumbnailAndTheSummaryWhenTheBackupFails() throws Exception {
		when(this.store.saveIfAbsent(anyLong(), any())).thenThrow(new UncheckedIOException("disk full", new IOException("full")));
		this.mockMvc.perform(post("/public/api/v1/post").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"New\", \"slug\": \"new\", \"content\": \"Hello ![p](/public/api/v1/media/pic) end\"}"))
			.andExpect(status().isCreated());
		await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.jdbcTemplate
			.queryForObject("select POST_SUMMARY from tb_post where SLUG = 'new'", String.class)).isEqualTo("Hello end"));
		verify(this.store).saveIfAbsent(anyLong(), any());
	}

	@Test
	void logsAFailureOfTheStoreAndGoesOn() {
		this.jdbcTemplate.update("""
				insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, VERSION) values
				(1, 'T', 'c', 't', 'post', 'draft', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11', 2)""");
		when(this.store.saveIfAbsent(anyLong(), any())).thenThrow(new IllegalStateException("store down"));
		assertThatCode(() -> new BackupProcessor(this.postRepository, this.store).backUp(new PostSaved(1L))).doesNotThrowAnyException();
		verify(this.store).saveIfAbsent(anyLong(), any());
	}

}
