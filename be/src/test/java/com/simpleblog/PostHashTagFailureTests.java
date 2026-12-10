package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import com.simpleblog.component.HashTagWriter;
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

/** A failure while the tags of a post are recorded or removed is logged and goes no further: the save and the delete are what they were. */
@SpringBootTest
@AutoConfigureMockMvc
class PostHashTagFailureTests {

	@MockitoBean
	private HashTagWriter writer;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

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

	private void createPost() throws Exception {
		this.mockMvc.perform(post("/public/api/v1/post").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"New\", \"slug\": \"new\", \"content\": \"Hello\", \"hashTags\": \"a b\"}"))
			.andExpect(status().isCreated());
	}

	@Test
	void keepsTheSaveAndTheOtherProcessingWhenTheTagsAreNotRecorded() throws Exception {
		doThrow(new IllegalStateException("db down")).when(this.writer).change(anyLong(), any(), any());
		createPost();
		verify(this.writer, timeout(5000)).change(anyLong(), any(), any());
		await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.jdbcTemplate
			.queryForObject("select POST_SUMMARY from tb_post where SLUG = 'new'", String.class)).isEqualTo("Hello"));
	}

	@Test
	void keepsTheDeleteWhenTheTagsAreNotRemoved() throws Exception {
		doThrow(new IllegalStateException("db down")).when(this.writer).detachAll(anyLong());
		createPost();
		this.mockMvc.perform(delete("/public/api/v1/post/new").with(TestUsers.signedIn()).with(csrf())).andExpect(status().isNoContent());
		verify(this.writer, timeout(5000)).detachAll(anyLong());
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_post", Integer.class)).isZero();
	}

}
