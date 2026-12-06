package edu.yourschool.helpdesk_analytics.ticket;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.stereotype.Component;

@Component
public class TicketMetrics {

    // SLA targets: the time allowed from creation to resolution for each priority.
    static final Map<Ticket.Priority, Duration> SLA_TARGETS = new EnumMap<>(Map.of(
            Ticket.Priority.CRITICAL, Duration.ofHours(4),
            Ticket.Priority.HIGH, Duration.ofHours(8),
            Ticket.Priority.MEDIUM, Duration.ofHours(24),
            Ticket.Priority.LOW, Duration.ofHours(72)));

    public record Summary(Map<Ticket.Status, Long> byStatus,
                          Map<Ticket.Priority, Long> byPriority,
                          Map<Ticket.Category, Long> byCategory,
                          Double averageHoursToResolve,
                          Map<Ticket.Priority, Double> averageHoursToResolveByPriority,
                          Double slaCompliancePercent,
                          long unresolvedPastTarget,
                          long closedWithoutResolution) {}

    public Summary calculate(List<Ticket> tickets, Instant now) {
        // Tickets closed without being resolved have no resolved time, so they are left out here.
        List<Ticket> resolved = tickets.stream().filter(t -> t.getResolvedDate() != null).toList();

        Map<Ticket.Priority, Double> averageByPriority = new EnumMap<>(Ticket.Priority.class);
        for (Ticket.Priority priority : Ticket.Priority.values()) {
            averageByPriority.put(priority, averageHours(
                    resolved.stream().filter(t -> t.getPriority() == priority).toList()));
        }

        long withinTarget = resolved.stream()
                .filter(t -> timeToResolve(t).compareTo(SLA_TARGETS.get(t.getPriority())) <= 0)
                .count();
        Double slaPercent = resolved.isEmpty() ? null : 100.0 * withinTarget / resolved.size();

        long pastTarget = tickets.stream()
                .filter(t -> t.getStatus() == Ticket.Status.OPEN || t.getStatus() == Ticket.Status.IN_PROGRESS)
                .filter(t -> Duration.between(t.getCreatedDate(), now)
                        .compareTo(SLA_TARGETS.get(t.getPriority())) > 0)
                .count();
        long closedWithoutResolution = tickets.stream()
                .filter(t -> t.getStatus() == Ticket.Status.CLOSED && t.getResolvedDate() == null)
                .count();

        return new Summary(
                count(tickets, Ticket::getStatus, Ticket.Status.class),
                count(tickets, Ticket::getPriority, Ticket.Priority.class),
                count(tickets, Ticket::getCategory, Ticket.Category.class),
                averageHours(resolved), averageByPriority, slaPercent, pastTarget, closedWithoutResolution);
    }

    private static <E extends Enum<E>> Map<E, Long> count(List<Ticket> tickets, Function<Ticket, E> key, Class<E> type) {
        Map<E, Long> counts = new EnumMap<>(type);
        for (E value : type.getEnumConstants()) {
            counts.put(value, 0L);
        }
        for (Ticket ticket : tickets) {
            counts.merge(key.apply(ticket), 1L, Long::sum);
        }
        return counts;
    }

    private static Double averageHours(List<Ticket> resolved) {
        if (resolved.isEmpty()) {
            return null;
        }
        return resolved.stream().mapToLong(t -> timeToResolve(t).toMinutes()).average().orElseThrow() / 60.0;
    }

    private static Duration timeToResolve(Ticket ticket) {
        return Duration.between(ticket.getCreatedDate(), ticket.getResolvedDate());
    }
}
