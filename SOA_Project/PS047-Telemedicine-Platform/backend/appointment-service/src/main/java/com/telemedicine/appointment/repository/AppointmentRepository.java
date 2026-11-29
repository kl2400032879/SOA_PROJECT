package com.telemedicine.appointment.repository;
import com.telemedicine.appointment.entity.Appointment; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import java.time.*; import java.util.*;
public interface AppointmentRepository extends JpaRepository<Appointment,Long> {
 List<Appointment> findByPatientIdOrderByAppointmentDateDescStartTimeDesc(Long patientId);
 List<Appointment> findByPractitionerIdOrderByAppointmentDateDescStartTimeDesc(Long practitionerId);
 @Query("select count(a)>0 from Appointment a where a.practitionerId=:practitionerId and a.appointmentDate=:date and a.status not in ('CANCELLED','REJECTED') and a.startTime < :end and a.endTime > :start")
 boolean hasActiveBooking(@Param("practitionerId") Long practitionerId,@Param("date") LocalDate date,@Param("start") LocalTime start,@Param("end") LocalTime end);
}
