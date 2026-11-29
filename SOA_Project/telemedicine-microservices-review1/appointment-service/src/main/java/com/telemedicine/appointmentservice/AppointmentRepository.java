package com.telemedicine.appointmentservice;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface AppointmentRepository extends JpaRepository<Appointment,Long>{
 List<Appointment> findByPatientId(Long patientId);
 List<Appointment> findByPractitionerId(Long practitionerId);
 @Query("select case when count(a)>0 then true else false end from Appointment a where a.practitionerId=:practitionerId and a.appointmentDate=:date and a.appointmentTime=:time and a.status <> 'CANCELLED' and (:excludeId is null or a.id <> :excludeId)")
 boolean hasPractitionerConflict(@Param("practitionerId") Long practitionerId,@Param("date") String date,@Param("time") String time,@Param("excludeId") Long excludeId);
 @Query("select case when count(a)>0 then true else false end from Appointment a where a.patientId=:patientId and a.appointmentDate=:date and a.appointmentTime=:time and a.status <> 'CANCELLED' and (:excludeId is null or a.id <> :excludeId)")
 boolean hasPatientConflict(@Param("patientId") Long patientId,@Param("date") String date,@Param("time") String time,@Param("excludeId") Long excludeId);
}
