package com.clearems.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {

  // Session requests must not share the mutable context cleared by LogoutFilter.
  static final class RequestContext extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws IOException, ServletException {
      var local = SecurityContextHolder.createEmptyContext();
      local.setAuthentication(SecurityContextHolder.getContext().getAuthentication());
      SecurityContextHolder.setContext(local);
      chain.doFilter(request, response);
    }
  }

  @Bean
  PasswordEncoder encoder() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  SecurityFilterChain chain(HttpSecurity http, Accounts accounts) throws Exception {
    http
      .headers(h ->
        h.contentSecurityPolicy(c ->
          c.policyDirectives(
            "default-src 'self'; style-src 'self' 'unsafe-inline'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'"
          )
        )
      )
      .requestCache(c -> c.requestCache(new NullRequestCache()))
      .addFilterBefore(new RequestContext(), LogoutFilter.class)
      .logout(c -> c.logoutUrl("/api/logout").logoutSuccessHandler((r, s, a) -> s.setStatus(204)))
      .exceptionHandling(c ->
        c
          .authenticationEntryPoint((r, s, e) -> s.setStatus(401))
          .accessDeniedHandler((r, s, e) -> s.setStatus(403))
      )
      .addFilterBefore(
        new OncePerRequestFilter() {
          protected void doFilterInternal(HttpServletRequest r, HttpServletResponse s, FilterChain chain)
            throws IOException, ServletException
          {
            if (accounts.stale()) {
              var session = r.getSession(false);
              if (session != null) {
                try { session.invalidate(); }
                catch (IllegalStateException alreadyInvalidated) { /* Concurrent sign-out. */ }
              }
              s.setStatus(401);
              return;
            }
            chain.doFilter(r, s);
          }
        },
        AuthorizationFilter.class
      )
      .authorizeHttpRequests(a ->
        a
          .requestMatchers("/", "/index.html", "/assets/**", "/favicon.svg", "/actuator/health", "/error")
          .permitAll()
          .requestMatchers(HttpMethod.GET, "/api/auth/session", "/api/auth/csrf")
          .permitAll()
          .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/forgot", "/api/auth/reset")
          .permitAll()
          .requestMatchers("/api/admin/**")
          .hasRole("ADMIN")
          .requestMatchers(HttpMethod.DELETE, "/api/**")
          .hasRole("ADMIN")
          .requestMatchers("/api/self/**", "/api/auth/me")
          .authenticated()
          .requestMatchers("/api/**")
          .hasAnyRole("ADMIN", "HR")
          .anyRequest()
          .denyAll()
      );
    return http.build();
  }
}
