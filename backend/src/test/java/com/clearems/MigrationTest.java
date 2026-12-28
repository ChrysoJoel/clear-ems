package com.clearems;

import static org.junit.jupiter.api.Assertions.*;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class MigrationTest {

  @Test
  void preservesLegacyEmployeeAndBackfillsAccount() {
    var ds = new DriverManagerDataSource("jdbc:h2:mem:upgrade;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
    var sql = new JdbcTemplate(ds);
    Flyway.configure().dataSource(ds).target("1").load().migrate();
    sql.update("insert into departments(id,name) values(100,'Legacy')");
    sql.update(
      "insert into employees(id,first_name,last_name,email,job_title,salary,joining_date,active,department_id) values(12,'A','R','a@example.test','Engineer',25,current_date,true,100)"
    );
    sql.execute("DROP TABLE \"flyway_schema_history\"");
    var migration = Flyway.configure().dataSource(ds).baselineOnMigrate(true).baselineVersion("0").load();
    migration.migrate();
    assertEquals(0, migration.migrate().migrationsExecuted);
    assertEquals(
      100,
      sql.queryForObject(
        "select department_id from employees e join accounts a on a.employee_id=e.id where a.login='a@example.test' and digest is null",
        Integer.class
      )
    );
  }
}
