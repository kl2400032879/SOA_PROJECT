package com.telemedicine.appointment.service;

import com.telemedicine.appointment.dto.AppointmentResponse;
import org.springframework.stereotype.Service;

@Service
public class AppointmentNotificationService {
    private final RemoteValidationClient profiles;
    private final NotificationClient notifications;
    public AppointmentNotificationService(RemoteValidationClient profiles, NotificationClient notifications) {
        this.profiles = profiles; this.notifications = notifications;
    }
    public void booked(AppointmentResponse appointment, String authorization) {
        sendBoth(appointment, authorization, "APPOINTMENT_BOOKED", "Appointment Booking Confirmation", details(appointment, authorization, "BOOKED"));
    }
    public void rescheduled(AppointmentResponse appointment, String authorization) {
        sendBoth(appointment, authorization, "APPOINTMENT_UPDATED", "Appointment updated", "An appointment was updated. Sign in to view details.");
    }
    public void status(AppointmentResponse appointment, String status, String authorization) {
        String type = "CANCELLED".equals(status) ? "APPOINTMENT_CANCELLED" : "CONFIRMED".equals(status) ? "APPOINTMENT_CONFIRMED" : "CONSULTATION_UPDATED";
        String title = "CANCELLED".equals(status) ? "Appointment Cancellation Notification" : "CONFIRMED".equals(status) ? "Your Appointment Has Been Confirmed" : "Consultation updated";
        String message = details(appointment, authorization, status);
        String patient = profiles.profileEmail("patient-service", appointment.patientId(), authorization);
        notifications.send(appointment.patientId(), patient, title, message, type);
        if ("CANCELLED".equals(status)) {
            String practitioner = profiles.profileEmail("practitioner-service", appointment.practitionerId(), authorization);
            notifications.send(appointment.practitionerId(), practitioner, title, message, type);
        }
    }
    private void sendBoth(AppointmentResponse a, String authorization, String type, String title, String message) {
        notifications.send(a.patientId(), profiles.profileEmail("patient-service", a.patientId(), authorization), title, message, type);
        notifications.send(a.practitionerId(), profiles.profileEmail("practitioner-service", a.practitionerId(), authorization), title, message, type);
    }
    private String details(AppointmentResponse a, String authorization, String status) {
        String patient = profiles.profileName("patient-service", a.patientId(), authorization);
        String practitioner = profiles.profileName("practitioner-service", a.practitionerId(), authorization);
        return "Patient: " + (patient == null ? "Patient" : patient) + "\nPractitioner: "
                + (practitioner == null ? "Practitioner" : practitioner) + "\nAppointment date: " + a.appointmentDate()
                + "\nAppointment time: " + a.startTime() + "\nAppointment ID: " + a.id()
                + "\nBooking status: " + status + "\nSign in to your account to view or manage your appointment.";
    }
}
