package com.simpleblog.component;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

/**
 * Adds {@code prompt=select_account} to the Google authorization request when the sign-in start asks for it, so that Google shows its
 * account chooser instead of signing the current account in again. Any other value is ignored, and so is a missing request.
 */
public final class AccountChooser implements OAuth2AuthorizationRequestResolver {

	private static final String PARAMETER = "prompt";

	private static final String VALUE = "select_account";

	private final OAuth2AuthorizationRequestResolver delegate;

	public AccountChooser(OAuth2AuthorizationRequestResolver delegate) {
		this.delegate = delegate;
	}

	@Override
	public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
		return withChooser(this.delegate.resolve(request), request);
	}

	@Override
	public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String registrationId) {
		return withChooser(this.delegate.resolve(request, registrationId), request);
	}

	static OAuth2AuthorizationRequest withChooser(OAuth2AuthorizationRequest authorization, HttpServletRequest request) {
		if (authorization == null || !VALUE.equals(request.getParameter(PARAMETER))) {
			return authorization;
		}
		return OAuth2AuthorizationRequest.from(authorization)
			.additionalParameters((parameters) -> parameters.put(PARAMETER, VALUE))
			.build();
	}

}
