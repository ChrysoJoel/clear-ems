package com.clearems;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import java.time.LocalDate;
import java.util.Map;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Test void unauthenticatedCannotRead() throws Exception {
        mvc.perform(get("/api/employees")).andExpect(status().isUnauthorized());
    }
    @Test void demoCanReadButCannotWrite() throws Exception {
        mvc.perform(get("/api/employees").with(httpBasic("demo", "demo-view"))).andExpect(status().isOk());
        mvc.perform(post("/api/departments").with(httpBasic("demo", "demo-view"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Forbidden\"}")).andExpect(status().isForbidden());
    }
    @Test void employeeLifecycleAndLeaveWorkflow() throws Exception {
        var admin = httpBasic("admin", "test-admin");
        String department = mvc.perform(post("/api/departments").with(admin).contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Integration Engineering\"}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long departmentId = json.readTree(department).get("id").asLong();
        String body = json.writeValueAsString(Map.of("firstName", "Test", "lastName", "Person", "email", "integration@example.test",
            "jobTitle", "Engineer", "salary", 45000, "joiningDate", LocalDate.now().toString(), "departmentId", departmentId, "active", true));
        String employee = mvc.perform(post("/api/employees").with(admin).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.employeeCode").exists()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(employee).get("id").asLong();
        mvc.perform(post("/api/employees").with(admin).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        mvc.perform(get("/api/employees").param("search", "integration@example.test").with(admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        String leave = json.writeValueAsString(Map.of("employeeId", id, "startDate", "2027-01-10", "endDate", "2027-01-12", "reason", "Test"));
        String created = mvc.perform(post("/api/leaves").with(admin).contentType(MediaType.APPLICATION_JSON).content(leave))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long leaveId = json.readTree(created).get("id").asLong();
        mvc.perform(post("/api/leaves").with(admin).contentType(MediaType.APPLICATION_JSON).content(leave)).andExpect(status().isConflict());
        mvc.perform(patch("/api/leaves/"+leaveId+"/decision").with(admin).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(delete("/api/employees/"+id).with(httpBasic("hr", "test-hr"))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/employees/"+id).with(admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/employees/"+id).with(admin)).andExpect(jsonPath("$.active").value(false));
    }
}
