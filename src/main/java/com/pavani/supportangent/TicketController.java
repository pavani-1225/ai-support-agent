package com.pavani.supportangent;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TicketController {

    private final TicketRepository ticketRepository;

    public TicketController(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @GetMapping("/tickets")
    public List<Ticket> listTickets() {
        return ticketRepository.findAll();
    }

    @GetMapping("/tickets/{id}/close")
    public String close(@PathVariable Long id) {
        Ticket ticket = ticketRepository.findById(id).orElse(null);
        if (ticket == null) {
            return "No ticket with id " + id;
        }
        ticket.setStatus("CLOSED");
        ticketRepository.save(ticket);
        return "Ticket " + id + " closed.";
    }
}
