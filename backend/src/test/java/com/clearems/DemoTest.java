package com.clearems;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = { "app.demo-only=true", "spring.datasource.url=jdbc:h2:mem:demo;MODE=MySQL" })
@AutoConfigureMockMvc
class DemoTest {

  @Autowired
  MockMvc mvc;

  @Test
  void lockedDemo() throws Exception {
    mvc
      .perform(
        post("/api/auth/login")
          .with(csrf())
          .contentType("application/json")
          .content("{\"username\":\"admin\",\"password\":\"test-admin-only\"}")
      )
      .andExpect(status().isUnauthorized());
    mvc.perform(get("/api/employees")).andExpect(status().isUnauthorized());
    mvc.perform(post("/api/employees").with(csrf())).andExpect(status().isUnauthorized());
  }
}
