package com.example.Hospital.Repository;


import com.example.Hospital.model.PatientStory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientStoryRepository extends JpaRepository<PatientStory, Long> {

    // Public lists: a story is shown only when it is active AND the patient gave consent.
    Page<PatientStory> findByActiveTrueAndConsentGivenTrue(Pageable pageable);

    Page<PatientStory> findByActiveTrueAndConsentGivenTrueAndDepartment_Id(Long departmentId, Pageable pageable);

    // Admin lists: everything.
    Page<PatientStory> findByDepartment_Id(Long departmentId, Pageable pageable);
}