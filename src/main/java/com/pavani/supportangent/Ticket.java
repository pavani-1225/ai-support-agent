package com.pavani.supportangent;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String customerName;
    private Long orderId;
    private String summary;
    private String status;

    public Ticket() {
    }

    public Ticket(String customerName, Long orderId, String summary) {
        this.customerName = customerName;
        this.orderId = orderId;
        this.summary = summary;
        this.status = "OPEN";
    }

    public Long getId() { return id; }
    public String getCustomerName() { return customerName; }
    public Long getOrderId() { return orderId; }
    public String getSummary() { return summary; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
