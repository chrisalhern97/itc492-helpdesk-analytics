package edu.yourschool.helpdesk_analytics.ticket;

import java.time.Instant;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final TicketRepository tickets;
    private final TicketMetrics metrics;

    public DashboardController(TicketRepository tickets, TicketMetrics metrics) {
        this.tickets = tickets;
        this.metrics = metrics;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("metrics", metrics.calculate(tickets.findAll(), Instant.now()));
        model.addAttribute("targets", TicketMetrics.SLA_TARGETS);
        return "tickets/dashboard";
    }
}
