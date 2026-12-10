package com.simpleblog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Only the server itself reaches /internal/**: a request from the loopback address without X-Real-IP, which every request through
 * nginx has. The others are answered with 404, a call from the server needs no sign-in and no CSRF token.
 */
@SpringBootTest
@AutoConfigureMockMvc
class InternalAccessTests {

	private static final String INTERNAL = "/internal/api/v1/hashtags";

	@Autowired
	private MockMvc mockMvc;

	private RequestPostProcessor from(String address) {
		return (request) -> {
			request.setRemoteAddr(address);
			return request;
		};
	}

	@ParameterizedTest
	@ValueSource(strings = { "127.0.0.1", "::1", "0:0:0:0:0:0:0:1" })
	void servesACallFromTheLoopbackWithoutSignInAndWithoutCsrfToken(String address) throws Exception {
		this.mockMvc.perform(put(INTERNAL).with(from(address))).andExpect(status().isOk());
	}

	@Test
	void refusesARequestThroughTheProxyEvenFromTheLoopback() throws Exception {
		this.mockMvc.perform(put(INTERNAL).header("X-Real-IP", "203.0.113.9").with(from("127.0.0.1"))).andExpect(status().isNotFound());
		this.mockMvc.perform(put(INTERNAL).header("X-Real-IP", "127.0.0.1").with(from("127.0.0.1"))).andExpect(status().isNotFound());
	}

	@ParameterizedTest
	@ValueSource(strings = { "203.0.113.9", "10.0.0.5", "192.168.0.2", "2001:db8::1" })
	void refusesARequestFromAnyOtherAddress(String address) throws Exception {
		this.mockMvc.perform(put(INTERNAL).with(from(address))).andExpect(status().isNotFound());
	}

	@Test
	void refusesEveryMethodAndEveryPathUnderInternal() throws Exception {
		this.mockMvc.perform(get(INTERNAL).with(from("203.0.113.9"))).andExpect(status().isNotFound());
		this.mockMvc.perform(get("/internal/anything").with(from("203.0.113.9"))).andExpect(status().isNotFound());
	}

	@Test
	void leavesThePublicApiAlone() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/hashtags").header("X-Real-IP", "203.0.113.9").with(from("203.0.113.9")))
			.andExpect(status().isOk());
	}

}
