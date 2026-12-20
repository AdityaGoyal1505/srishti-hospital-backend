package com.example.Hospital.Service;

import com.example.Hospital.Config.CurrentUser;
import com.example.Hospital.DTO.request.CreateEmployeeRequest;
import com.example.Hospital.DTO.request.UpdateEmployeeRequest;
import com.example.Hospital.DTO.response.EmployeeResponse;
import com.example.Hospital.Repository.EmployeeRepository;
import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.Employee;
import com.example.Hospital.model.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;

    public EmployeeService(EmployeeRepository employeeRepository, UserRepository userRepository) {
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (employeeRepository.existsByUser_Id(user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An employee profile already exists for this user");
        }

        Employee employee = new Employee();
        employee.setUser(user);
        employee.setDepartment(request.department().trim());
        employee.setDesignation(request.designation().trim());
        employee.setEmploymentType(request.employmentType());
        employee.setShift(request.shift());
        employee.setJoiningDate(request.joiningDate());
        employee.setPhotoUrl(clean(request.photoUrl()));
        employee.setDescription(clean(request.description()));
        employee.setActive(true);

        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getMyProfile() {
        Long userId = CurrentUser.id();
        Employee employee = employeeRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee profile not found"));
        return EmployeeResponse.from(employee);
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAllEmployees(String department, Boolean activeOnly) {
        String cleanDept = clean(department);
        return employeeRepository.findAll().stream()
                .filter(e -> cleanDept == null || e.getDepartment().equalsIgnoreCase(cleanDept))
                .filter(e -> activeOnly == null || e.isActive() == activeOnly)
                .sorted(Comparator.comparing(Employee::getId))
                .map(EmployeeResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        return EmployeeResponse.from(findEmployee(id));
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request) {
        Employee employee = findEmployee(id);
        employee.setDepartment(request.department().trim());
        employee.setDesignation(request.designation().trim());
        employee.setEmploymentType(request.employmentType());
        employee.setShift(request.shift());
        employee.setJoiningDate(request.joiningDate());
        employee.setPhotoUrl(clean(request.photoUrl()));
        employee.setDescription(clean(request.description()));

        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Transactional
    public EmployeeResponse updateEmployeeStatus(Long id, boolean active) {
        Employee employee = findEmployee(id);
        employee.setActive(active);
        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Transactional
    public void deleteEmployee(Long id) {
        Employee employee = findEmployee(id);
        employeeRepository.delete(employee);
    }

    private Employee findEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
