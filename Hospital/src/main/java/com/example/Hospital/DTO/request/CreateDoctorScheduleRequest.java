
package com.example.Hospital.DTO.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record CreateDoctorScheduleRequest(

        @NotNull(message = "Doctor ID is required")
        @Positive(message = "Doctor ID must be positive")
        Long doctorId,

        Boolean onCall,

        DayOfWeek dayOfWeek,

        LocalTime startTime,

        LocalTime endTime,

        LocalDate validFrom,

        LocalDate validUntil,

        Set<LocalDate> blockedDates,

        Set<LocalDate> leaveDates

) {

    @AssertTrue(message = "Day of week, start time, and end time are required when onCall is false")
    public boolean isScheduleFieldsPresent() {
        if (Boolean.TRUE.equals(onCall)) {
            return true;
        }
        return dayOfWeek != null && startTime != null && endTime != null;
    }

    @AssertTrue(message = "End time must be after start time")
    public boolean isTimeRangeValid() {
        if (Boolean.TRUE.equals(onCall) || startTime == null || endTime == null) {
            return true;
        }
        return endTime.isAfter(startTime);
    }

    @AssertTrue(
            message = "Valid-until date must be on or after valid-from date"
    )
    public boolean isDateRangeValid() {
        if (validFrom == null || validUntil == null) {
            return true;
        }
        return !validUntil.isBefore(validFrom);
    }
}
