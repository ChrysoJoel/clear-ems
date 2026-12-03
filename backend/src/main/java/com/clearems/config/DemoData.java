package com.clearems.config;

import com.clearems.dto.*;
import com.clearems.repository.DepartmentRepository;
import com.clearems.service.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;

@Component
@ConditionalOnProperty(name = "app.seed-data", havingValue = "true")
public class DemoData implements CommandLineRunner {
    private final DepartmentRepository repository;
    private final DepartmentService departments;
    private final EmployeeService employees;
    private final LeaveService leaves;
    public DemoData(DepartmentRepository repository, DepartmentService departments, EmployeeService employees, LeaveService leaves) {
        this.repository = repository;
        this.departments = departments;
        this.employees = employees;
        this.leaves = leaves;
    }
    @Override @Transactional
    public void run(String... args) {
        if (repository.count() != 0) return;
        var engineering = departments.create(new DepartmentRequest("Engineering"));
        var finance = departments.create(new DepartmentRequest("Finance"));
        var hr = departments.create(new DepartmentRequest("Human Resources"));
        var design = departments.create(new DepartmentRequest("Design"));
        String[][] people = {{"Aarav","Shah","Backend Developer"},{"Maya","Rao","QA Engineer"},
            {"Ishaan","Mehta","DevOps Engineer"},{"Ananya","Das","Software Engineer"},
            {"Riya","Sen","Accountant"},{"Kabir","Jain","Finance Analyst"},
            {"Sara","Khan","HR Specialist"},{"Arjun","Nair","Recruiter"},
            {"Meera","Iyer","Product Designer"},{"Neel","Patel","UX Designer"}};
        Long[] ids = {engineering.id(), engineering.id(), engineering.id(), engineering.id(), finance.id(), finance.id(), hr.id(), hr.id(), design.id(), design.id()};
        for (int i = 0; i < people.length; i++) {
            var person = people[i];
            var employee = employees.create(new EmployeeRequest(person[0], person[1], "employee"+(i+1)+"@example.test",
                person[2], BigDecimal.valueOf(40000 + i * 3500L), LocalDate.now().minusMonths(i+2), ids[i], i != 9));
            if (i < 3) {
                var leave = leaves.create(new LeaveForm(employee.id(), LocalDate.now().plusDays(i+2), LocalDate.now().plusDays(i+3), "Sample leave request"));
                if (i == 1) leaves.decide(leave.id(), new LeaveDecision(com.clearems.entity.LeaveStatus.APPROVED));
            }
        }
    }
}
