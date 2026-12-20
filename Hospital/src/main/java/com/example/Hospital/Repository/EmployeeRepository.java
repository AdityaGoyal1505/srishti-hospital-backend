package com.example.Hospital.Repository;

import com.example.Hospital.model.Employee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    boolean existsByUser_Id(Long userId);

    @EntityGraph(attributePaths = {"user"})
    Optional<Employee> findByUser_Id(Long userId);

    @Override
    @EntityGraph(attributePaths = {"user"})
    Optional<Employee> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"user"})
    List<Employee> findAll();
}
