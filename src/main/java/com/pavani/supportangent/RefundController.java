package com.pavani.supportangent;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class RefundController {

    private final RefundRequestRepository refundRequestRepository;
    private final OrderRepository orderRepository;

    public RefundController(RefundRequestRepository refundRequestRepository,
                            OrderRepository orderRepository) {
        this.refundRequestRepository = refundRequestRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping("/refund-requests")
    public List<RefundRequest> listRequests() {
        return refundRequestRepository.findAll();
    }

    @GetMapping("/refund-requests/{id}/approve")
    public String approve(@PathVariable Long id) {
        RefundRequest request = refundRequestRepository.findById(id).orElse(null);
        if (request == null) {
            return "No refund request with id " + id;
        }
        if (!"PENDING_APPROVAL".equals(request.getStatus())) {
            return "Request " + id + " is already " + request.getStatus();
        }
        Order order = orderRepository.findById(request.getOrderId()).orElse(null);
        if (order == null) {
            return "Order " + request.getOrderId() + " not found";
        }
        order.setStatus("REFUNDED");
        orderRepository.save(order);
        request.setStatus("APPROVED");
        refundRequestRepository.save(request);
        return "Request " + id + " approved. Order " + order.getId() + " is now REFUNDED.";
    }

    @GetMapping("/refund-requests/{id}/reject")
    public String reject(@PathVariable Long id) {
        RefundRequest request = refundRequestRepository.findById(id).orElse(null);
        if (request == null) {
            return "No refund request with id " + id;
        }
        if (!"PENDING_APPROVAL".equals(request.getStatus())) {
            return "Request " + id + " is already " + request.getStatus();
        }
        request.setStatus("REJECTED");
        refundRequestRepository.save(request);
        return "Request " + id + " rejected. The order was not changed.";
    }
}
