package com.mshiraz.contacts_backend.auth;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

/**
 * Reads the Bearer token and, if it is valid, puts the user id in the security context as the principal
 * and the content of the token as the credentials.
 * A bad token is not rejected here: the request just stays anonymous and protected endpoints answer 401.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
	private static final String BEARER_PREFIX = "Bearer ";

	private final AuthService authService;

	public JwtAuthenticationFilter(AuthService authService) {
		this.authService = authService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String header = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (header != null && header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
			authenticate(header.substring(BEARER_PREFIX.length()), request);
		}
		filterChain.doFilter(request, response);
	}

	private void authenticate(String token, HttpServletRequest request) {
		try {
			Claims claims = authService.authenticate(token);
			Long userId = Long.valueOf(claims.getSubject());
			// no roles in this app, so the authorities list is just empty
			SecurityContext context = SecurityContextHolder.createEmptyContext();
			context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(userId, claims, List.of()));
			SecurityContextHolder.setContext(context);
		} catch (JwtException | BadCredentialsException | IllegalArgumentException ex) {
			// only the type, the message can contain parts of the token
			log.warn("Rejected token on {}: {}", request.getRequestURI(), ex.getClass().getSimpleName());
		}
	}
}
