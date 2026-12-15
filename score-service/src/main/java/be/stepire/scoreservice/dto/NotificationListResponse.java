package be.stepire.scoreservice.dto;

import java.util.List;

/**
 * De meldingen van een speler, nieuwste eerst.
 *
 * @param unreadCount aantal ongelezen
 * @param items hoogstens 50 meldingen
 */
public record NotificationListResponse(long unreadCount, List<NotificationResponse> items) {}
