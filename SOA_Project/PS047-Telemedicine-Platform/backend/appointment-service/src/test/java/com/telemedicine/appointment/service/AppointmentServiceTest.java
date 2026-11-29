package com.telemedicine.appointment.service;

import com.telemedicine.appointment.dto.AppointmentRequest;
import com.telemedicine.appointment.entity.Appointment;
import com.telemedicine.appointment.entity.Appointment.ConsultationType;
import com.telemedicine.appointment.repository.AppointmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AppointmentServiceTest {
 @Test void booksValidatedFreeSlot() {
  AppointmentRepository repository=mock(AppointmentRepository.class); RemoteValidationClient remote=mock(RemoteValidationClient.class);
  when(remote.exists(anyString(),anyLong())).thenReturn(true);   when(repository.hasActiveBooking(anyLong(),any(),any(),any())).thenReturn(false);
  when(repository.saveAndFlush(any())).thenAnswer(i->{Appointment a=i.getArgument(0);a.setId(7L);return a;});
  AppointmentService service=new AppointmentService(repository,remote);
  var result=service.book(new AppointmentRequest(1L,2L,LocalDate.now().plusDays(1),LocalTime.of(9,0),LocalTime.of(9,30),ConsultationType.ONLINE,"Review","https://meet.example/test"));
  assertEquals(7L,result.id()); assertEquals(Appointment.AppointmentStatus.PENDING,result.status()); verify(repository).saveAndFlush(any());
 }

 @Test void rejectsAppointmentWhenEndTimeIsNotAfterStartTime() {
  AppointmentRepository repository=mock(AppointmentRepository.class); RemoteValidationClient remote=mock(RemoteValidationClient.class);
  when(remote.exists(anyString(),anyLong())).thenReturn(true);
  AppointmentService service=new AppointmentService(repository,remote);

  ResponseStatusException exception=assertThrows(ResponseStatusException.class, () -> service.book(
    new AppointmentRequest(1L,2L,LocalDate.now().plusDays(1),LocalTime.of(9,30),LocalTime.of(9,0),ConsultationType.ONLINE,"Review","https://meet.example/test")));

  assertEquals(HttpStatus.BAD_REQUEST,exception.getStatusCode());
  assertEquals("End time must be after start time",exception.getReason());
  verify(repository,never()).saveAndFlush(any());
 }

 @Test void rejectsBookingWhenPatientDoesNotExist() {
  AppointmentRepository repository=mock(AppointmentRepository.class); RemoteValidationClient remote=mock(RemoteValidationClient.class);
  when(remote.exists("patient-service",1L)).thenReturn(false);
  AppointmentService service=new AppointmentService(repository,remote);

  ResponseStatusException exception=assertThrows(ResponseStatusException.class, () -> service.book(request()));

  assertEquals(HttpStatus.BAD_REQUEST,exception.getStatusCode());
  assertEquals("Patient does not exist",exception.getReason());
  verify(repository,never()).saveAndFlush(any());
 }

 @Test void rejectsAnAlreadyBookedSlot() {
  AppointmentRepository repository=mock(AppointmentRepository.class); RemoteValidationClient remote=mock(RemoteValidationClient.class);
  when(remote.exists(anyString(),anyLong())).thenReturn(true);
  when(repository.hasActiveBooking(anyLong(),any(),any(),any())).thenReturn(true);
  AppointmentService service=new AppointmentService(repository,remote);

  ResponseStatusException exception=assertThrows(ResponseStatusException.class, () -> service.book(request()));

  assertEquals(HttpStatus.CONFLICT,exception.getStatusCode());
  verify(repository,never()).saveAndFlush(any());
 }

 @Test void reportsAppointmentNotFound() {
  AppointmentRepository repository=mock(AppointmentRepository.class); RemoteValidationClient remote=mock(RemoteValidationClient.class);
  when(repository.findById(99L)).thenReturn(Optional.empty());
  AppointmentService service=new AppointmentService(repository,remote);

  ResponseStatusException exception=assertThrows(ResponseStatusException.class, () -> service.one(99L));

  assertEquals(HttpStatus.NOT_FOUND,exception.getStatusCode());
  assertEquals("Appointment not found",exception.getReason());
 }

 @Test void requiresConsultationDetailsBeforeCompletingAppointment() {
  AppointmentRepository repository=mock(AppointmentRepository.class); RemoteValidationClient remote=mock(RemoteValidationClient.class);
  Appointment appointment=new Appointment();
  appointment.setId(4L);
  when(repository.findById(4L)).thenReturn(Optional.of(appointment));
  AppointmentService service=new AppointmentService(repository,remote);

  ResponseStatusException exception=assertThrows(ResponseStatusException.class,
          () -> service.status(4L,Appointment.AppointmentStatus.COMPLETED," "));

  assertEquals(HttpStatus.BAD_REQUEST,exception.getStatusCode());
 }

 @Test void rejectsAccessWhenAppointmentProfileDoesNotBelongToCaller() {
  AppointmentRepository repository=mock(AppointmentRepository.class); RemoteValidationClient remote=mock(RemoteValidationClient.class);
  when(remote.profileEmail("patient-service",1L,"Bearer token")).thenReturn("another@example.com");
  AppointmentService service=new AppointmentService(repository,remote);

  ResponseStatusException exception=assertThrows(ResponseStatusException.class,
          () -> service.requireProfileOwner("patient",1L,"alice@example.com","Bearer token"));

  assertEquals(HttpStatus.FORBIDDEN,exception.getStatusCode());
 }

 private AppointmentRequest request() {
  return new AppointmentRequest(1L,2L,LocalDate.now().plusDays(1),LocalTime.of(9,0),
          LocalTime.of(9,30),ConsultationType.ONLINE,"Review","https://meet.example/test");
 }
}
