package com.pavani.supportangent;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    private Long id;
    private String customerName;
    private String productName;
    private double amount;
    private String status;

    public Order() {
    }

    public Order(Long id, String customerName, String productName, double amount, String status) {
        this.id = id;
        this.customerName = customerName;
        this.productName = productName;
        this.amount = amount;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getCustomerName() { return customerName; }
    public String getProductName() { return productName; }
    public double getAmount() { return amount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}