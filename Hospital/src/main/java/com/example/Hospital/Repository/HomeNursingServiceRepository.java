package com.example.Hospital.Repository;

import com.example.Hospital.model.HomeNursingService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HomeNursingServiceRepository extends JpaRepository<HomeNursingService, Long> {

    List<HomeNursingService> findByActiveTrueOrderByIdAsc();

    List<HomeNursingService> findAllByOrderByIdAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
