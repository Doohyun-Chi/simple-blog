package com.simpleblog.component;

import org.springframework.security.authentication.AbstractAuthenticationToken;

/**
 * The authentication of a request that came with a valid MCP key: its principal is the user the key belongs to, and {@code keyTail}
 * is the last six characters of the key, recorded in the audit log.
 */
public final class McpAuthentication extends AbstractAuthenticationToken {

	private static final long serialVersionUID = 1L;

	private static final int TAIL_LENGTH = 6;

	private final BlogOidcUser principal;

	private final String keyTail;

	McpAuthentication(BlogOidcUser principal, String keyTail) {
		super(principal.getAuthorities());
		this.principal = principal;
		this.keyTail = keyTail;
		setAuthenticated(true);
	}

	/** The last six characters of the key, or the whole key when it is shorter. */
	static String tailOf(String key) {
		return key.substring(Math.max(0, key.length() - TAIL_LENGTH));
	}

	public String keyTail() {
		return this.keyTail;
	}

	@Override
	public Object getCredentials() {
		return "";
	}

	@Override
	public Object getPrincipal() {
		return this.principal;
	}

}
