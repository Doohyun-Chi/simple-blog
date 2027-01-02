package com.simpleblog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * One probe per path group of {@code SecurityConfig}: what an anonymous visitor, a signed-in one, and a request without the CSRF token
 * get. The answers are the status codes the chain gives today; they pin the order of the filters and rules, not the bodies.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityPathGroupsTests {

	private static final String POST = "/public/api/v1/post";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void publicReadsAreOpenToAnonymousVisitors() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/hashtags")).andExpect(status().isOk());
	}

	@Test
	void signedInReadsAnswerAnonymousVisitorsWith401() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/me")).andExpect(status().isUnauthorized());
		this.mockMvc.perform(get("/public/api/v1/me").with(TestUsers.signedIn())).andExpect(status().isOk());
	}

	@Test
	void anonymousWriteWithTheTokenIsRefusedWith401() throws Exception {
		this.mockMvc.perform(post(POST).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void writeWithoutTheCsrfTokenIsRefusedWith403EvenWhenSignedIn() throws Exception {
		this.mockMvc.perform(post(POST).contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isForbidden());
		this.mockMvc.perform(post(POST).with(TestUsers.signedIn()).contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isForbidden());
	}

	@Test
	void signedInWriteWithTheTokenPassesTheChain() throws Exception {
		this.mockMvc.perform(post(POST).with(TestUsers.signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void internalPathsAnswer404WhenTheRequestCarriesTheProxyAddress() throws Exception {
		this.mockMvc.perform(get("/internal/api/v1/anything").header("X-Real-IP", "203.0.113.7"))
			.andExpect(status().isNotFound());
	}

	@Test
	void mcpRequestsWithoutAKeyAreRefusedWith401() throws Exception {
		this.mockMvc.perform(post("/mcp/v1").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isUnauthorized());
	}

}
