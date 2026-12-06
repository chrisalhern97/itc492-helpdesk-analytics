package edu.yourschool.helpdesk_analytics.ticket;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class TicketMetricsTests {

    private static final Instant NOW = Instant.parse("2026-01-10T12:00:00Z");

    @Test
    void calculatesCountsAverageSlaAndOverdueFromKnownTickets() {
        Ticket fastCritical = ticket(Ticket.Priority.CRITICAL, Ticket.Category.NETWORK, Duration.ofDays(2));
        resolveAfter(fastCritical, Duration.ofHours(2));

        Ticket slowCritical = ticket(Ticket.Priority.CRITICAL, Ticket.Category.HARDWARE, Duration.ofDays(2));
        resolveAfter(slowCritical, Duration.ofHours(6));
        slowCritical.changeStatus(Ticket.Status.CLOSED, slowCritical.getCreatedDate().plus(Duration.ofHours(30)));

        Ticket onTargetHigh = ticket(Ticket.Priority.HIGH, Ticket.Category.HARDWARE, Duration.ofDays(3));
        resolveAfter(onTargetHigh, Duration.ofHours(8));
        onTargetHigh.changeStatus(Ticket.Status.CLOSED, onTargetHigh.getCreatedDate().plus(Duration.ofHours(30)));

        Ticket recentLow = ticket(Ticket.Priority.LOW, Ticket.Category.HARDWARE, Duration.ofHours(10));

        Ticket overdueMedium = ticket(Ticket.Priority.MEDIUM, Ticket.Category.HARDWARE, Duration.ofHours(30));
        overdueMedium.changeStatus(Ticket.Status.IN_PROGRESS, overdueMedium.getCreatedDate().plus(Duration.ofHours(1)));

        Ticket closedUnresolved = ticket(Ticket.Priority.MEDIUM, Ticket.Category.HARDWARE, Duration.ofDays(5));
        closedUnresolved.changeStatus(Ticket.Status.CLOSED, closedUnresolved.getCreatedDate().plus(Duration.ofHours(2)));

        TicketMetrics.Summary summary = new TicketMetrics().calculate(List.of(
                fastCritical, slowCritical, onTargetHigh, recentLow, overdueMedium, closedUnresolved), NOW);

        assertThat(summary.byStatus())
                .containsEntry(Ticket.Status.OPEN, 1L).containsEntry(Ticket.Status.IN_PROGRESS, 1L)
                .containsEntry(Ticket.Status.RESOLVED, 1L).containsEntry(Ticket.Status.CLOSED, 3L);
        assertThat(summary.byPriority())
                .containsEntry(Ticket.Priority.CRITICAL, 2L).containsEntry(Ticket.Priority.HIGH, 1L)
                .containsEntry(Ticket.Priority.MEDIUM, 2L).containsEntry(Ticket.Priority.LOW, 1L);
        assertThat(summary.byCategory())
                .containsEntry(Ticket.Category.HARDWARE, 5L).containsEntry(Ticket.Category.NETWORK, 1L)
                .containsEntry(Ticket.Category.SOFTWARE, 0L);

        assertThat(summary.averageHoursToResolve()).isCloseTo(16.0 / 3, within(0.001));
        assertThat(summary.averageHoursToResolveByPriority())
                .containsEntry(Ticket.Priority.CRITICAL, 4.0).containsEntry(Ticket.Priority.HIGH, 8.0)
                .containsEntry(Ticket.Priority.MEDIUM, null).containsEntry(Ticket.Priority.LOW, null);

        assertThat(summary.slaCompliancePercent()).isCloseTo(200.0 / 3, within(0.001));
        assertThat(summary.unresolvedPastTarget()).isEqualTo(1);
        assertThat(summary.closedWithoutResolution()).isEqualTo(1);
    }

    private static Ticket ticket(Ticket.Priority priority, Ticket.Category category, Duration age) {
        return new Ticket("Test ticket", "Details", priority, category, NOW.minus(age));
    }

    private static void resolveAfter(Ticket ticket, Duration timeToResolve) {
        ticket.changeStatus(Ticket.Status.RESOLVED, ticket.getCreatedDate().plus(timeToResolve));
    }
}
