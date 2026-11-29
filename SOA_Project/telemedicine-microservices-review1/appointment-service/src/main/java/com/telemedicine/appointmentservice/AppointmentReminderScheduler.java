package com.telemedicine.appointmentservice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AppointmentReminderScheduler {
    private static final Logger log = LoggerFactory.getLogger(AppointmentReminderScheduler.class);
    private final AppointmentService appointments;
    private final NotificationDeliveryClient notifications;

    public AppointmentReminderScheduler(AppointmentService appointments, NotificationDeliveryClient notifications) {
        this.appointments = appointments; this.notifications = notifications;
    }

    @Scheduled(fixedDelayString = "${appointment.reminders.delay-ms:60000}")
    public void deliverUpcomingReminders() {
        for (Appointment appointment : appointments.reminderCandidates()) {
            try {
                notifications.sendAppointmentReminder(appointment.getPatientEmail(), "Upcoming telemedicine appointment",
                        "Reminder: you have a telemedicine appointment scheduled for " + appointment.getAppointmentDate()
                                + " at " + appointment.getAppointmentTime() + ". Sign in to Carewell to review your visit details.");
                appointments.markReminderSent(appointment.getId());
                log.info("Appointment reminder accepted by Notification Service for appointmentId={}", appointment.getId());
            } catch (RuntimeException exception) {
                log.warn("Appointment reminder delivery failed for appointmentId={} exceptionType={}",
                        appointment.getId(), exception.getClass().getSimpleName());
            }
        }
    }
}
