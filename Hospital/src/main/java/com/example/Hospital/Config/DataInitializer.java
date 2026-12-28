package com.example.Hospital.Config;

import com.example.Hospital.Repository.DepartmentRepository;
import com.example.Hospital.Repository.MedicalPackageRepository;
import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.Department;
import com.example.Hospital.model.MedicalPackage;
import com.example.Hospital.model.User;

import com.example.Hospital.model.enums.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    public CommandLineRunner initDefaultUsersAndPackages(UserRepository userRepository,
                                                         MedicalPackageRepository medicalPackageRepository,
                                                         DepartmentRepository departmentRepository,
                                                         JdbcTemplate jdbcTemplate) {
        return args -> {
            // Ensure departments table name column length is varchar(60) if table already exists
            try {
                jdbcTemplate.execute("ALTER TABLE IF EXISTS departments ALTER COLUMN name TYPE varchar(60)");
                log.info("Successfully executed: ALTER TABLE IF EXISTS departments ALTER COLUMN name TYPE varchar(60)");
            } catch (Exception e) {
                log.debug("Note on departments column update: {}", e.getMessage());
            }

            // Appointment statuses now include PENDING and REJECTED. Older databases may have a check on
            // the status column that only knows the old values, so any such check is removed here.
            // The application already validates the status values.
            try {
                jdbcTemplate.execute("""
                        DO $$
                        DECLARE r record;
                        BEGIN
                            FOR r IN SELECT conname FROM pg_constraint
                                     WHERE conrelid = 'appointments'::regclass
                                       AND contype = 'c'
                                       AND pg_get_constraintdef(oid) ILIKE '%status%'
                            LOOP
                                EXECUTE format('ALTER TABLE appointments DROP CONSTRAINT %I', r.conname);
                            END LOOP;
                        END $$;
                        """);
                log.info("Appointment status check constraint is up to date");
            } catch (Exception e) {
                log.debug("Note on appointment status constraint update: {}", e.getMessage());
            }
            // Department names are now free text. Older databases may have a check that only
            // allows the old fixed names, so any such check on the name column is removed here.
            try {
                jdbcTemplate.execute("""
                        DO $$
                        DECLARE r record;
                        BEGIN
                            FOR r IN SELECT conname FROM pg_constraint
                                     WHERE conrelid = 'departments'::regclass
                                       AND contype = 'c'
                                       AND pg_get_constraintdef(oid) ILIKE '%name%'
                            LOOP
                                EXECUTE format('ALTER TABLE departments DROP CONSTRAINT %I', r.conname);
                            END LOOP;
                        END $$;
                        """);
                log.info("Department name check constraint is up to date");
            } catch (Exception e) {
                log.debug("Note on department name constraint update: {}", e.getMessage());
            }

            // SUB_ADMIN is a valid UserRole in the app. Older databases may still have
            // users_role_check that only allows ADMIN, DOCTOR, RECEPTION, PATIENT.
            try {
                jdbcTemplate.execute("""
                        DO $$
                        DECLARE r record;
                        BEGIN
                            FOR r IN SELECT conname FROM pg_constraint
                                     WHERE conrelid = 'users'::regclass
                                       AND contype = 'c'
                                       AND pg_get_constraintdef(oid) ILIKE '%role%'
                            LOOP
                                EXECUTE format('ALTER TABLE users DROP CONSTRAINT %I', r.conname);
                            END LOOP;
                        END $$;
                        """);
                log.info("Users role check constraint is up to date");
            } catch (Exception e) {
                log.debug("Note on users role constraint update: {}", e.getMessage());
            }

            // Seed initial departments only on a brand new, empty table
            if (departmentRepository.count() == 0) {
                List<String> defaultDepartments = List.of(
                        "OBSTETRICS_AND_GYNAECOLOGY",
                        "FETAL_MEDICINE",
                        "PAEDIATRICS",
                        "DERMATOLOGY_AND_COSMETOLOGY",
                        "ORTHOPAEDICS",
                        "UROLOGY",
                        "PLASTIC_SURGERY",
                        "RESPIRATORY_DISEASES_AND_PULMONOLOGY",
                        "GENERAL_MEDICINE_AND_GENERAL_PHYSICIAN_SERVICES",
                        "GASTROENTEROLOGY",
                        "LAPAROSCOPIC_AND_MINIMAL_ACCESS_SURGERY",
                        "EMERGENCY_AND_TRAUMA_CARE");
                for (String name : defaultDepartments) {
                    Department department = new Department();
                    department.setName(name);
                    department.setActive(true);
                    departmentRepository.save(department);
                }
            }
            log.info("Department initialization completed. Total departments: {}",
                    departmentRepository.count());

            // Seed Admin
            boolean adminExists = userRepository.findAll().stream()
                    .anyMatch(u -> u.getRole() == UserRole.ADMIN);

            if (!adminExists) {
                User admin = new User();
                admin.setName("Super Admin");
                admin.setPhone("+919999999999");
                admin.setEmail("admin@hospital.com");
                admin.setRole(UserRole.ADMIN);
                admin.setActive(true);
                admin.setProfileCompleted(true);

                userRepository.save(admin);
                log.info("Default ADMIN user initialized successfully: phone=+919999999999, email=admin@hospital.com");
            }

            // Seed Receptionist
            boolean receptionExists = userRepository.findAll().stream()
                    .anyMatch(u -> u.getRole() == UserRole.RECEPTION);

            if (!receptionExists) {
                User reception = new User();
                reception.setName("Reception Desk");
                reception.setPhone("+918888888888");
                reception.setEmail("reception@hospital.com");
                reception.setRole(UserRole.RECEPTION);
                reception.setActive(true);
                reception.setProfileCompleted(true);

                userRepository.save(reception);
                log.info("Default RECEPTION user initialized successfully: phone=+918888888888, email=reception@hospital.com");
            }

            // Seed Initial Health Packages if none exist
            if (medicalPackageRepository.count() == 0) {
                List<MedicalPackage> initialPackages = List.of(
                        createPackage("Comprehensive Full Body Checkup",
                                "Includes Complete Blood Count (CBC), Lipid Profile, Liver Function Test (LFT), Kidney Function Test (KFT), ECG, and Physician Consultation.",
                                new BigDecimal("2499.00")),
                        createPackage("Executive Health Checkup",
                                "Comprehensive health assessment including cardiac evaluation (Echo/TMT), ultrasound abdomen, HbA1c, thyroid panel, and specialist consultation.",
                                new BigDecimal("4999.00")),
                        createPackage("Cardiac Wellness Package",
                                "Targeted cardiology package including ECG, Lipid Profile, Troponin, 2D Echocardiogram, and consultation with a Senior Cardiologist.",
                                new BigDecimal("3499.00")),
                        createPackage("Women's Wellness Package",
                                "Tailored health screening for women including Pap smear, pelvic ultrasound, bone density test (DEXA), mammogram, and Gynecologist consultation.",
                                new BigDecimal("3999.00")),
                        createPackage("Senior Citizen Care Package",
                                "Care package designed for elderly individuals covering arthritis profile, blood glucose, kidney/liver screening, eye checkup, and Geriatric consultation.",
                                new BigDecimal("2999.00"))
                );

                medicalPackageRepository.saveAll(initialPackages);
                log.info("Seeded {} initial medical packages successfully", initialPackages.size());
            }
        };
    }

    private MedicalPackage createPackage(String name, String description, BigDecimal price) {
        MedicalPackage pkg = new MedicalPackage();
        pkg.setName(name);
        pkg.setDescription(description);
        pkg.setPrice(price);
        pkg.setActive(true);
        return pkg;
    }
}