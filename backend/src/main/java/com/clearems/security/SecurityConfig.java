package com.clearems.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.NullRequestCache;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public UserDetailsService users(PasswordEncoder encoder,
        @Value("${app.demo-only}") boolean demoOnly,
        @Value("${app.admin-password}") String adminPassword,
        @Value("${app.hr-password}") String hrPassword) {
        // Public deployment has ONLY a read-only demo account. Local admin/HR are not registered there.
        UserDetails demo = User.withUsername("demo").password(encoder.encode("demo-view")).roles("DEMO").build();
        if (demoOnly) return new InMemoryUserDetailsManager(demo);
        return new InMemoryUserDetailsManager(demo,
            User.withUsername("admin").password(encoder.encode(adminPassword)).roles("ADMIN").build(),
            User.withUsername("hr").password(encoder.encode(hrPassword)).roles("HR").build());
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable()) // Stateless API, explicit Authorization header; no cookies or browser login challenge.
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(c -> c.requestCache(new NullRequestCache()))
            .httpBasic(b -> b.authenticationEntryPoint((req, res, ex) -> writeError(res, 401, "Invalid credentials or not logged in.")))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> writeError(res, 401, "Login required."))
                .accessDeniedHandler((req, res, ex) -> writeError(res, 403, "You do not have permission.")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/assets/**", "/favicon.svg", "/actuator/health", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/me", "/api/employees", "/api/employees/*", "/api/departments", "/api/leaves", "/api/dashboard").hasAnyRole("ADMIN", "HR", "DEMO")
                .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/employees", "/api/departments", "/api/leaves").hasAnyRole("ADMIN", "HR")
                .requestMatchers(HttpMethod.PUT, "/api/employees/*", "/api/departments/*").hasAnyRole("ADMIN", "HR")
                .requestMatchers(HttpMethod.PATCH, "/api/leaves/*/decision").hasAnyRole("ADMIN", "HR")
                .anyRequest().denyAll());
        return http.build();
    }
    private static void writeError(jakarta.servlet.http.HttpServletResponse response, int status, String detail)
        throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"status\":" + status + ",\"detail\":\"" + detail + "\"}");
    }
}
