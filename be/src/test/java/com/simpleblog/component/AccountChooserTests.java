package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

/** The Google authorization request gets {@code prompt=select_account} only when the sign-in start asks for it with that value. */
class AccountChooserTests {

	private static final OAuth2AuthorizationRequest REQUEST = OAuth2AuthorizationRequest.authorizationCode()
		.clientId("client")
		.authorizationUri("https://accounts.example/auth")
		.redirectUri("https://blog.example/public/auth/google/callback")
		.state("state")
		.build();

	private static AccountChooser chooserReturning(OAuth2AuthorizationRequest request) {
		OAuth2AuthorizationRequestResolver delegate = mock(OAuth2AuthorizationRequestResolver.class);
		when(delegate.resolve(any(), anyString())).thenReturn(request);
		return new AccountChooser(delegate);
	}

	@Test
	void selectAccountAddsThePromptToTheRequest() {
		MockHttpServletRequest http = new MockHttpServletRequest("GET", "/public/auth/google");
		http.setParameter("prompt", "select_account");
		OAuth2AuthorizationRequest resolved = chooserReturning(REQUEST).resolve(http, "google");
		assertThat(resolved.getAdditionalParameters()).containsEntry("prompt", "select_account");
	}

	@Test
	void withoutThePromptTheRequestIsLeftAsItIs() {
		OAuth2AuthorizationRequest resolved = chooserReturning(REQUEST)
			.resolve(new MockHttpServletRequest("GET", "/public/auth/google"), "google");
		assertThat(resolved).isSameAs(REQUEST);
	}

	@Test
	void anyOtherPromptValueIsIgnored() {
		MockHttpServletRequest http = new MockHttpServletRequest("GET", "/public/auth/google");
		http.setParameter("prompt", "consent");
		OAuth2AuthorizationRequest resolved = chooserReturning(REQUEST).resolve(http, "google");
		assertThat(resolved).isSameAs(REQUEST);
	}

	@Test
	void aMissingRequestStaysMissing() {
		MockHttpServletRequest http = new MockHttpServletRequest("GET", "/public/auth/google");
		http.setParameter("prompt", "select_account");
		assertThat(chooserReturning(null).resolve(http, "google")).isNull();
	}

}
