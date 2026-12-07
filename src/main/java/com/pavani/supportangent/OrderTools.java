package com.pavani.supportangent;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

@Component
public class OrderTools {

    private static final double REFUND_LIMIT = 5000.0;
    private static final String NOT_VERIFIED =
            "Could not verify this order for the name given. Ask the customer to double-check "
                    + "the order number and the full name on the order. Do not reveal any order details.";

    private final OrderRepository orderRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final TicketRepository ticketRepository;

    public OrderTools(OrderRepository orderRepository,
                      RefundRequestRepository refundRequestRepository,
                      TicketRepository ticketRepository) {
        this.orderRepository = orderRepository;
        this.refundRequestRepository = refundRequestRepository;
        this.ticketRepository = ticketRepository;
    }

    private boolean isOwner(Order order, String customerName) {
        return customerName != null
                && order.getCustomerName().trim().equalsIgnoreCase(customerName.trim());
    }

    @Tool("Looks up one order. The customer must give both the order number and the full name "
            + "on the order. Returns the product, amount and status only if the name matches.")
    public String lookupOrder(@P("The order number, for example 1001") long orderId,
                              @P("The full name of the customer on the order") String customerName) {
        Order o = orderRepository.findById(orderId).orElse(null);
        if (o == null || !isOwner(o, customerName)) {
            return NOT_VERIFIED;
        }
        return "Order " + o.getId() + ": product=" + o.getProductName()
                + ", amount=" + o.getAmount() + ", status=" + o.getStatus();
    }

    @Tool("Checks whether an order is eligible for a refund and explains why. Requires the order "
            + "number and the full name on the order. Always call this before telling a customer "
            + "anything about a refund.")
    public String checkRefundEligibility(@P("The order number, for example 1001") long orderId,
                                         @P("The full name of the customer on the order") String customerName) {
        Order o = orderRepository.findById(orderId).orElse(null);
        if (o == null || !isOwner(o, customerName)) {
            return NOT_VERIFIED;
        }
        return switch (o.getStatus()) {
            case "DELIVERED" -> "Order " + o.getId() + " is ELIGIBLE for a refund of "
                    + o.getAmount() + ".";
            case "SHIPPED", "PROCESSING" -> "Order " + o.getId() + " is NOT eligible yet. "
                    + "It has not been delivered (status=" + o.getStatus() + ").";
            case "CANCELLED" -> "Order " + o.getId() + " is NOT eligible. "
                    + "It was cancelled, so there is nothing to refund.";
            case "REFUNDED" -> "Order " + o.getId() + " is NOT eligible. "
                    + "It has already been refunded.";
            default -> "Order " + o.getId() + " has an unknown status ("
                    + o.getStatus() + "). Please escalate to a human agent.";
        };
    }

    @Tool("Issues a refund for an order. Requires the order number and the full name on the order. "
            + "Call this only after checkRefundEligibility says the order is ELIGIBLE and the "
            + "customer has clearly asked for the refund. Refunds above the automatic limit are not "
            + "issued; they are sent to a human for approval.")
    public String issueRefund(@P("The order number, for example 1001") long orderId,
                              @P("The full name of the customer on the order") String customerName,
                              @P("Short reason the customer gave for the refund") String reason) {
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null || !isOwner(order, customerName)) {
            return NOT_VERIFIED;
        }
        if (!"DELIVERED".equals(order.getStatus())) {
            return "Refund NOT issued. Order " + orderId + " is not eligible (status="
                    + order.getStatus() + ").";
        }
        if (order.getAmount() > REFUND_LIMIT) {
            if (refundRequestRepository.existsByOrderIdAndStatus(orderId, "PENDING_APPROVAL")) {
                return "A refund request for order " + orderId
                        + " is already waiting for human approval.";
            }
            RefundRequest request = refundRequestRepository.save(
                    new RefundRequest(orderId, order.getAmount(), reason));
            return "Refund NOT issued yet. The amount " + order.getAmount()
                    + " is above the automatic limit of " + REFUND_LIMIT + ". Request #"
                    + request.getId() + " has been sent to a human agent for approval.";
        }
        order.setStatus("REFUNDED");
        orderRepository.save(order);
        return "Refund of " + order.getAmount() + " has been issued for order " + orderId
                + ". The order status is now REFUNDED.";
    }

    @Tool("Creates a support ticket so a human agent can follow up. Use it when you cannot solve the "
            + "customer's problem with the other tools, when the question is about store policies you "
            + "have no information on, or when the customer asks for a human. Requires the customer's "
            + "name and a short summary of the problem.")
    public String createTicket(@P("The full name of the customer") String customerName,
                               @P("The related order number, or 0 if there is none") long orderId,
                               @P("A short summary of the customer's problem or question") String summary) {
        Ticket ticket = ticketRepository.save(
                new Ticket(customerName, orderId == 0 ? null : orderId, summary));
        return "Ticket #" + ticket.getId() + " has been created. A human agent will follow up.";
    }
}