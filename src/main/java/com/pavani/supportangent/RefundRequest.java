package com.pavani.supportangent;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "refund_requests")
public class RefundRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private double amount;
    private String reason;
    private String status;

    public RefundRequest() {
    }

    public RefundRequest(Long orderId, double amount, String reason) {
        this.orderId = orderId;
        this.amount = amount;
        this.reason = reason;
        this.status = "PENDING_APPROVAL";
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public double getAmount() { return amount; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
