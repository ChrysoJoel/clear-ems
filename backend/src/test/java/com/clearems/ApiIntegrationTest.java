package com.clearems;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  ObjectMapper json;

  @Test
  void unauthenticatedCannotRead() throws Exception {
    mvc.perform(get("/api/employees")).andExpect(status().isUnauthorized());
  }

  org.springframework.test.web.servlet.request.RequestPostProcessor login(
    String name,
    String password
  ) throws Exception {
    var session = (org.springframework.mock.web.MockHttpSession) mvc
      .perform(
        post("/api/auth/login")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(json.writeValueAsString(Map.of("username", name, "password", password)))
      )
      .andExpect(status().isOk())
      .andReturn()
      .getRequest()
      .getSession();
    return r -> {
      r.setSession(session);
      return csrf().postProcessRequest(r);
    };
  }

  @Test
  void demoHasNoStaffSession() throws Exception {
    mvc
      .perform(
        post("/api/auth/login")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"username\":\"demo\",\"password\":\"demo-view\"}")
      )
      .andExpect(status().isUnauthorized());
    mvc.perform(post("/api/departments").with(csrf())).andExpect(status().isUnauthorized());
  }

  @Test
  void employeeLifecycleAndLeaveWorkflow() throws Exception {
    var admin = login("admin", "test-admin-only");
    String department = mvc
      .perform(
        post("/api/departments")
          .with(admin)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"name\":\"Integration Engineering\"}")
      )
      .andExpect(status().isCreated())
      .andReturn()
      .getResponse()
      .getContentAsString();
    long departmentId = json.readTree(department).get("id").asLong();
    String body = json.writeValueAsString(
      Map.of(
        "firstName",
        "Test",
        "lastName",
        "Person",
        "email",
        "integration@example.test",
        "jobTitle",
        "Engineer",
        "salary",
        45000,
        "joiningDate",
        LocalDate.now().toString(),
        "departmentId",
        departmentId,
        "active",
        true
      )
    );
    String employee = mvc
      .perform(post("/api/employees").with(admin).contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isCreated())
      .andExpect(jsonPath("$.employeeCode").exists())
      .andReturn()
      .getResponse()
      .getContentAsString();
    long id = json.readTree(employee).get("id").asLong();
    mvc
      .perform(post("/api/employees").with(admin).contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isConflict());
    mvc
      .perform(get("/api/employees").param("search", "integration@example.test").with(admin))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.totalElements").value(1));
    String leave = json.writeValueAsString(
      Map.of("employeeId", id, "startDate", "2027-01-10", "endDate", "2027-01-12", "reason", "Test")
    );
    String created = mvc
      .perform(post("/api/leaves").with(admin).contentType(MediaType.APPLICATION_JSON).content(leave))
      .andExpect(status().isCreated())
      .andReturn()
      .getResponse()
      .getContentAsString();
    long leaveId = json.readTree(created).get("id").asLong();
    mvc
      .perform(post("/api/leaves").with(admin).contentType(MediaType.APPLICATION_JSON).content(leave))
      .andExpect(status().isConflict());
    mvc
      .perform(
        patch("/api/leaves/" + leaveId + "/decision")
          .with(admin)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"status\":\"APPROVED\"}")
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.status").value("APPROVED"));
    mvc
      .perform(delete("/api/employees/" + id).with(login("hr", "test-hr-only")))
      .andExpect(status().isForbidden());
    mvc.perform(delete("/api/employees/" + id).with(admin)).andExpect(status().isNoContent());
    mvc.perform(get("/api/employees/" + id).with(admin)).andExpect(jsonPath("$.active").value(false));
  }

  @Autowired
  org.springframework.jdbc.core.JdbcTemplate db;

  @Autowired
  com.clearems.security.Accounts accounts;

  @Test
  void csrfAndReset() throws Exception {
    mvc.perform(post("/api/auth/login")).andExpect(status().isForbidden());
    String raw = java.util.UUID.randomUUID().toString().replace("-", "").repeat(2);
    db.update(
      "insert into accounts(login,authority,enabled,ticket,expires) values('reset@example.test','HR',true,?,?)",
      accounts.digest(raw),
      0
    );
    var body = json.writeValueAsString(
      Map.of("token", raw, "password", java.util.UUID.randomUUID().toString())
    );
    mvc
      .perform(post("/api/auth/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isConflict());
    db.update(
      "update accounts set expires=? where login='reset@example.test'",
      System.currentTimeMillis() + 60000
    );
    mvc
      .perform(post("/api/auth/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isNoContent());
    mvc
      .perform(post("/api/auth/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isConflict());
  }

  @Test
  void ownershipAttendanceLeaveAndRevocation() throws Exception {
    var admin = login("admin", "test-admin-only");
    var hr = login("hr", "test-hr-only");
    db.update("insert into departments(name) values('QA')");
    Long dept = db.queryForObject("select id from departments where name='QA'", Long.class);
    String email = "qa@example.test";
    var employee = json.writeValueAsString(
      Map.of(
        "firstName",
        "QA",
        "lastName",
        "Worker",
        "salary",
        100,
        "joiningDate",
        "2024-01-01",
        "departmentId",
        dept,
        "active",
        true,
        "email",
        email,
        "jobTitle",
        "Tester"
      )
    );
    mvc
      .perform(post("/api/employees").with(hr).contentType(MediaType.APPLICATION_JSON).content(employee))
      .andExpect(status().isCreated());
    Long id = db.queryForObject("select employee_id from accounts where login=?", Long.class, email);
    String password = java.util.UUID.randomUUID().toString();
    db.update("update accounts set digest=? where login=?", accounts.hash(password), email);
    var self = login(email, password);
    mvc.perform(post("/api/employees/import").with(self)).andExpect(status().isForbidden());
    mvc.perform(get("/api/employees/import/history").with(self)).andExpect(status().isForbidden());
    mvc.perform(get("/api/self/profile").with(self)).andExpect(jsonPath("$.id").value(id));
    for (String path : java.util.List.of(
      "/api/employees",
      "/api/employees/" + (id + 1),
      "/api/leaves",
      "/api/attendance",
      "/api/admin/accounts"
    ))
      mvc.perform(get(path).with(self)).andExpect(status().isForbidden());
    mvc.perform(get("/api/admin/accounts").with(hr)).andExpect(status().isForbidden());
    mvc.perform(delete("/api/departments/" + dept).with(admin)).andExpect(status().isConflict());
    mvc.perform(post("/api/self/punch/out").with(self)).andExpect(status().isConflict());
    mvc.perform(post("/api/self/punch/in").with(self)).andExpect(status().isOk());
    mvc.perform(post("/api/self/punch/in").with(self)).andExpect(status().isConflict());
    mvc.perform(post("/api/self/punch/out").with(self)).andExpect(status().isOk());
    mvc.perform(post("/api/self/punch/out").with(self)).andExpect(status().isConflict());
    mvc
      .perform(
        put("/api/attendance/" + id)
          .with(hr)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"day\":\"2025-01-01\",\"start\":\"10:00\",\"finish\":\"18:00\"}")
      )
      .andExpect(status().isOk());
    org.junit.jupiter.api.Assertions.assertEquals(
      28800000L,
      db.queryForObject(
        "select departed-arrived from punches where employee_id=? and late=true and work_day='2025-01-01'",
        Long.class,
        id
      )
    );
    String request =
      "{\"employeeId\":" +
      id +
      ",\"startDate\":\"2032-03-04\",\"endDate\":\"2032-03-05\",\"reason\":\"Family\"}";
    mvc
      .perform(
        post("/api/self/leaves")
          .with(self)
          .contentType(MediaType.APPLICATION_JSON)
          .content(request.replace(":" + id + ",", ":" + (id + 1) + ","))
      )
      .andExpect(status().isForbidden());
    mvc
      .perform(post("/api/self/leaves").with(self).contentType(MediaType.APPLICATION_JSON).content(request))
      .andExpect(status().isOk());
    Long leave = db.queryForObject("select id from leave_requests where employee_id=?", Long.class, id);
    mvc
      .perform(
        patch("/api/leaves/" + leave + "/decision")
          .with(hr)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"status\":\"REJECTED\",\"feedback\":\"Coverage\"}")
      )
      .andExpect(jsonPath("$.status").value("REJECTED"));
    mvc
      .perform(
        put("/api/admin/accounts/" + id)
          .with(admin)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"role\":\"EMPLOYEE\",\"enabled\":false}")
      )
      .andExpect(status().isOk());
    mvc.perform(get("/api/self/profile").with(self)).andExpect(status().isUnauthorized());
  }

  @Test
  void safeDeletionAndUpdates() throws Exception {
    var admin = login("admin", "test-admin-only");
    var dept = mvc
      .perform(
        post("/api/departments")
          .with(admin)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"name\":\"Archive\"}")
      )
      .andExpect(status().isCreated())
      .andReturn();
    var key = json.readTree(dept.getResponse().getContentAsString()).get("id").asLong();
    mvc
      .perform(
        put("/api/departments/" + key)
          .with(admin)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"name\":\"Archives\"}")
      )
      .andExpect(status().isOk());
    var body = json.writeValueAsString(
      Map.of(
        "firstName",
        "Case",
        "lastName",
        "Example",
        "salary",
        200,
        "joiningDate",
        "2025-01-01",
        "departmentId",
        key,
        "active",
        true,
        "email",
        "case@example.test",
        "jobTitle",
        "Analyst"
      )
    );
    var saved = mvc
      .perform(post("/api/employees").with(admin).contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isCreated())
      .andReturn();
    long id = json.readTree(saved.getResponse().getContentAsString()).get("id").asLong();
    mvc
      .perform(
        put("/api/employees/" + id)
          .with(admin)
          .contentType(MediaType.APPLICATION_JSON)
          .content(body.replace("Analyst", "Manager"))
      )
      .andExpect(jsonPath("$.jobTitle").value("Manager"));
    mvc.perform(delete("/api/admin/erase/" + id).with(admin)).andExpect(status().isConflict());
    mvc.perform(delete("/api/employees/" + id).with(admin)).andExpect(status().isNoContent());
    mvc.perform(delete("/api/admin/erase/" + id).with(admin)).andExpect(status().isOk());
    mvc.perform(delete("/api/departments/" + key).with(admin)).andExpect(status().isNoContent());
  }

  @Test
  void tenEmployeesAreAtomicAndNeverOverwriteRecords() throws Exception {
    var hr = login("hr", "test-hr-only");
    db.update("insert into departments(name) values('Import Team')");
    var rows = new java.util.ArrayList<Map<String, String>>();
    for (int i = 0; i < 10; i++) rows.add(
      new java.util.HashMap<>(
        Map.of(
          "firstName",
          "QA",
          "lastName",
          "User " + i,
          "email",
          "batch" + i + "@example.test",
          "department",
          "import team",
          "jobTitle",
          "Developer",
          "salary",
          "50200.50",
          "joiningDate",
          "2024-02-29",
          "status",
          i == 9 ? "Inactive" : "Active"
        )
      )
    );
    var path = "/api/employees/import";
    String good = json.writeValueAsString(Map.of("rows", rows));
    mvc
      .perform(
        post(path + "/preview")
          .with(hr)
          .contentType(MediaType.APPLICATION_JSON)
          .content(good)
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.created").value(0));
    rows.get(9).put("email", "BATCH0@example.test");
    rows.get(9).put("salary", "-5");
    rows.get(9).put("department", "missing");
    rows.get(9).put("joiningDate", "2023-02-29");
    mvc
      .perform(
        post(path)
          .with(hr)
          .contentType(MediaType.APPLICATION_JSON)
          .content(json.writeValueAsString(Map.of("rows", rows)))
      )
      .andExpect(jsonPath("$.created").value(0))
      .andExpect(jsonPath("$.errors[0][0]").exists())
      .andExpect(jsonPath("$.errors[9][3]").exists());
    org.junit.jupiter.api.Assertions.assertEquals(
      0,
      db.queryForObject("select count(*) from employees where email like 'batch%'", Integer.class)
    );
    mvc
      .perform(post(path).with(hr).contentType(MediaType.APPLICATION_JSON).content(good))
      .andExpect(jsonPath("$.created").value(10));
    mvc
      .perform(post(path).with(hr).contentType(MediaType.APPLICATION_JSON).content(good))
      .andExpect(jsonPath("$.created").value(0));
    org.junit.jupiter.api.Assertions.assertEquals(
      10,
      db.queryForObject(
        "select count(*) from accounts a join employees e on e.id=a.employee_id where a.login like 'batch%' and a.authority='EMPLOYEE' and a.digest is null and a.enabled=e.active",
        Integer.class
      )
    );
    mvc.perform(get(path + "/history").with(hr)).andExpect(jsonPath("$[0]").exists());
  }
}
