package com.pavani.supportangent;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataLoader implements CommandLineRunner {

    private final OrderRepository orderRepository;

    public DataLoader(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public static List<Order> sampleOrders() {
        return List.of(
                new Order(1001L, "Asha Rao", "Wireless Earbuds", 2499.00, "DELIVERED"),
                new Order(1002L, "Ravi Kumar", "Running Shoes", 3999.00, "SHIPPED"),
                new Order(1003L, "Meera Nair", "Laptop Backpack", 1799.00, "PROCESSING"),
                new Order(1004L, "Arjun Singh", "Smart Watch", 8999.00, "DELIVERED"),
                new Order(1005L, "Divya Menon", "Desk Lamp", 999.00, "CANCELLED"),
                new Order(1006L, "Kiran Patel", "Bluetooth Speaker", 4599.00, "SHIPPED"),
                new Order(1007L, "Sneha Iyer", "Gaming Mouse", 1999.00, "DELIVERED"),
                new Order(1008L, "Rahul Verma", "4K Monitor", 18999.00, "PROCESSING")
        );
    }

    @Override
    public void run(String... args) {
        if (orderRepository.count() == 0) {
            orderRepository.saveAll(sampleOrders());
        }
        System.out.println("Sample orders loaded: " + orderRepository.count());
    }
}