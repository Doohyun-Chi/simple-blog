package com.simpleblog.config;

import com.simpleblog.component.AccountChooser;
import com.simpleblog.component.AllowedOidcUserService;
import com.simpleblog.component.InternalAccessFilter;
import com.simpleblog.component.LoginReturn;
import com.simpleblog.component.McpAccessFilter;
import com.simpleblog.repository.UserRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.annotation.web.configurers.oauth2.client.OAuth2LoginConfigurer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;

/**
 * Web security. Everything is public except {@code /public/api/v1/me}, which needs a signed-in session. Signing in is
 * the OAuth 2.0 / OpenID Connect authorization code flow with Google, run entirely by Spring Security on the
 * server: {@code /public/auth/google} starts it and {@code /public/auth/google/callback} (the redirect URI
 * registered with Google) finishes it. The frontend only links to the start and reads {@code /me}.
 * <p>
 * Creating and updating posts and registering media need the signed-in session; reads stay public. Because the session cookie authorizes
 * those writes, CSRF protection is on: the token is published in the {@code XSRF-TOKEN} cookie on every response and the
 * frontend echoes it in the {@code X-XSRF-TOKEN} header. A write without it is answered with 403. {@code /internal/**} is for the server's own
 * shell and is guarded by the address instead (InternalAccessFilter), so it takes no CSRF token.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	static final String LOGIN_BASE_URI = "/public/auth";

	static final String LOGOUT_URI = "/public/auth/logout";

	static final String CALLBACK_URI = "/public/auth/google/callback";

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectProvider<ClientRegistrationRepository> clients,
			AllowedOidcUserService userService, UserSettingRepository settings, UserRepository users,
			@Value("${simpleblog.auth.frontend-url:}") String frontendUrl, @Value("${simpleblog.csrf.cookie-domain:}") String csrfCookieDomain,
			@Value("${simpleblog.cors.allowed-origin-patterns:}") String[] allowedOriginPatterns) throws Exception {
		corsCsrfAndFilters(http, csrfCookieDomain, allowedOriginPatterns, settings, users);
		http.authorizeHttpRequests((requests) -> {
			signedInAreas(requests);
			circleInvitations(requests);
			commentsAndWorklogs(requests);
			publicReads(requests);
			postsBooksAndMedia(requests);
			requests.anyRequest()
				.permitAll();
		});
		errorsAndLogout(http);
		googleLoginIfConfigured(http, clients, userService, settings, frontendUrl);
		return http.build();
	}

	/** CORS, the CSRF token and the three filters that sit around the CSRF filter, added in this order. */
	private void corsCsrfAndFilters(HttpSecurity http, String csrfCookieDomain, String[] allowedOriginPatterns,
			UserSettingRepository settings, UserRepository users) throws Exception {
		http.cors(Customizer.withDefaults())
			.csrf((csrf) -> csrf.csrfTokenRepository(csrfTokens(csrfCookieDomain))
				.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
				.ignoringRequestMatchers("/mcp/**", "/internal/**"))
			.addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
			.addFilterBefore(new InternalAccessFilter(), CsrfFilter.class)
			.addFilterBefore(new McpAccessFilter(settings, users, allowedOriginPatterns), UsernamePasswordAuthenticationFilter.class);
	}

	/** The account and library areas: the session is needed for each method. */
	private static void signedInAreas(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry requests) {
		requests.requestMatchers("/public/api/v1/me")
			.authenticated()
			.requestMatchers("/public/api/v1/medias")
			.authenticated()
			.requestMatchers("/public/api/v1/book-preview")
			.authenticated()
			.requestMatchers("/public/api/v1/user", "/public/api/v1/user/**")
			.authenticated()
			.requestMatchers("/public/api/v1/bookmarks", "/public/api/v1/bookmark", "/public/api/v1/bookmark/**")
			.authenticated()
			.requestMatchers("/public/api/v1/templates", "/public/api/v1/templates/**")
			.authenticated()
			.requestMatchers("/public/api/v1/circles", "/public/api/v1/circles/**")
			.authenticated()
			.requestMatchers("/public/api/v1/notifications", "/public/api/v1/notifications/**")
			.authenticated();
	}

	/** Circle invitations: a GET of one invitation is public, everything else under them needs the session. */
	private static void circleInvitations(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry requests) {
		requests.requestMatchers(HttpMethod.GET, "/public/api/v1/circle-invitations/*")
			.permitAll()
			.requestMatchers("/public/api/v1/circle-invitations/**")
			.authenticated();
	}

	/** Comments, and the decisions, integration activity and worklogs of a post: the session is needed for each of them. */
	private static void commentsAndWorklogs(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry requests) {
		requests.requestMatchers("/public/api/v1/post/*/comments", "/public/api/v1/post/*/comments/**", "/public/api/v1/comments/*")
			.authenticated()
			.requestMatchers(HttpMethod.GET, "/public/api/v1/post/*/decision-issues", "/public/api/v1/post/*/integration-activity",
				"/public/api/v1/post/*/worklogs", "/public/api/v1/post/*/worklogs/*")
			.authenticated();
	}

	/** Every other GET under the public API is public. It comes after the rules above, which keep their own GETs signed in. */
	private static void publicReads(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry requests) {
		requests.requestMatchers(HttpMethod.GET, "/public/api/**")
			.permitAll();
	}

	/** Writes to posts, books and media need the session. */
	private static void postsBooksAndMedia(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry requests) {
		requests.requestMatchers("/public/api/v1/post", "/public/api/v1/post/**", "/public/api/v1/book", "/public/api/v1/book/**",
				"/public/api/v1/media", "/public/api/v1/media/**")
			.authenticated();
	}

	/** A request that needs the session and has none gets 401 and no redirect; logout ends the session and answers 204. */
	private static void errorsAndLogout(HttpSecurity http) throws Exception {
		http.exceptionHandling((errors) -> errors.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
			.logout((logout) -> logout.logoutUrl(LOGOUT_URI)
				.deleteCookies("JSESSIONID")
				.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
			.requestCache((cache) -> cache.requestCache(new NullRequestCache()));
	}

	/** Adds the Google sign-in when a client registration is configured; without one the sign-in is not offered. */
	private void googleLoginIfConfigured(HttpSecurity http, ObjectProvider<ClientRegistrationRepository> clients,
			AllowedOidcUserService userService, UserSettingRepository settings, String frontendUrl) throws Exception {
		if (clients.getIfAvailable() != null) {
			ClientRegistrationRepository registrations = clients.getIfAvailable();
			http.addFilterBefore(LoginReturn.remembering(LOGIN_BASE_URI + "/google"), OAuth2AuthorizationRequestRedirectFilter.class)
				.oauth2Login((login) -> googleLogin(login, userService, settings, frontendUrl.replaceAll("/+$", ""), registrations));
		}
	}

	/**
	 * Publishes the token for the frontend's script to read. When the frontend is on another host (www.chidoo.me, with the
	 * backend on blog.chidoo.me) the cookie must be set for their shared parent domain, or the frontend cannot see it.
	 */
	private CookieCsrfTokenRepository csrfTokens(String cookieDomain) {
		CookieCsrfTokenRepository tokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
		if (!cookieDomain.isBlank()) {
			tokens.setCookieCustomizer((cookie) -> cookie.domain(cookieDomain.trim()));
		}
		return tokens;
	}

	/** The sign-in URLs, and where the browser goes afterwards: the personalization page for a new user, else the page the sign-in started from (else the frontend's home page), flagged on the home page when it failed. */
	private void googleLogin(OAuth2LoginConfigurer<HttpSecurity> login, AllowedOidcUserService userService, UserSettingRepository settings,
			String frontendUrl, ClientRegistrationRepository registrations) {
		DefaultOAuth2AuthorizationRequestResolver resolver = new DefaultOAuth2AuthorizationRequestResolver(registrations, LOGIN_BASE_URI);
		login.authorizationEndpoint((endpoint) -> endpoint.baseUri(LOGIN_BASE_URI)
				.authorizationRequestResolver(new AccountChooser(resolver)))
			.redirectionEndpoint((endpoint) -> endpoint.baseUri(CALLBACK_URI))
			.userInfoEndpoint((endpoint) -> endpoint.oidcUserService(userService))
			.successHandler(LoginReturn.redirecting(frontendUrl, (userId) -> settings.findById(userId).isEmpty()))
			.failureHandler(failureRedirect(frontendUrl));
	}

	/**
	 * Redirects a failed sign-in without creating a session, so forged callbacks cannot make the server keep any. A
	 * user who is not allowed gets {@code login=unauthorized}, every other failure {@code login=failed}.
	 */
	private AuthenticationFailureHandler failureRedirect(String frontendUrl) {
		SimpleUrlAuthenticationFailureHandler failed = redirectTo(frontendUrl + "/?login=failed");
		SimpleUrlAuthenticationFailureHandler unauthorized = redirectTo(frontendUrl + "/?login=unauthorized");
		return (request, response, exception) -> {
			boolean notAllowed = exception instanceof OAuth2AuthenticationException oauth
					&& AllowedOidcUserService.UNAUTHORIZED_USER.equals(oauth.getError().getErrorCode());
			(notAllowed ? unauthorized : failed).onAuthenticationFailure(request, response, exception);
		};
	}

	private SimpleUrlAuthenticationFailureHandler redirectTo(String url) {
		SimpleUrlAuthenticationFailureHandler handler = new SimpleUrlAuthenticationFailureHandler(url);
		handler.setAllowSessionCreation(false);
		return handler;
	}

}
