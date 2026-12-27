package com.example.Hospital.Repository;

import com.example.Hospital.model.PatientFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PatientFeedbackRepository extends JpaRepository<PatientFeedback, Long> {

    List<PatientFeedback> findByPatient_IdInOrderByCreatedAtDesc(Collection<Long> patientIds);

    boolean existsByAppointment_IdAndPatient_Id(Long appointmentId, Long patientId);

    Optional<PatientFeedback> findByAppointment_IdAndPatient_Id(Long appointmentId, Long patientId);
}