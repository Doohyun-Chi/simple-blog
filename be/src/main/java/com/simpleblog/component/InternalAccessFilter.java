package com.simpleblog.component;

import java.io.IOException;
import java.net.InetAddress;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Lets only the server itself into {@code /internal/**}: the remote address must be the loopback address and the request must have no
 * {@code X-Real-IP} header. nginx sends every request from 127.0.0.1, so the address alone cannot tell a visitor from the administrator on
 * the server, but nginx always adds {@code X-Real-IP}, and a call from the server's shell has none. Any other request is answered with
 * 404, as if the path did not exist.
 * <p>
 * Not a bean on purpose, like {@link McpAccessFilter}: SecurityConfig adds it to its chain.
 */
public class InternalAccessFilter extends OncePerRequestFilter {

	static final String PATH = "/internal/";

	static final String REAL_IP = "X-Real-IP";

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !request.getRequestURI().startsWith(PATH);
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		if (request.getHeader(REAL_IP) != null || !isLoopback(request.getRemoteAddr())) {
			response.sendError(HttpStatus.NOT_FOUND.value());
			return;
		}
		chain.doFilter(request, response);
	}

	/** Whether the address, which a servlet container gives as an IP literal, is the loopback one, IPv4 or IPv6. */
	private boolean isLoopback(String address) {
		return InetAddress.ofLiteral(address).isLoopbackAddress();
	}

}
