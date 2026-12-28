package com.clearems.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.*;

class RequestContextTest {
  @Test void clearingAnotherRequestsSessionDoesNotEraseTheAuthorizedPrincipal() throws Exception {
    var shared = SecurityContextHolder.createEmptyContext();
    var user = new TestingAuthenticationToken("worker", null, "ROLE_EMPLOYEE");
    shared.setAuthentication(user);
    SecurityContextHolder.setContext(shared);
    try {
      new SecurityConfig.RequestContext().doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(),
        (request, response) -> {
          assertNotSame(shared, SecurityContextHolder.getContext());
          shared.setAuthentication(null);
          assertSame(user, SecurityContextHolder.getContext().getAuthentication());
        });
    } finally {
      SecurityContextHolder.clearContext();
    }
  }
}
