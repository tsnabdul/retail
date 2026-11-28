package com.aone.web;

import com.aone.model.*;
import com.aone.repo.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class OrderController {
    static final BigDecimal DELIVERY_FEE = new BigDecimal("30.00");
    static final List<String> STATUSES =
            List.of("PLACED", "CONFIRMED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED");

    private final OrderRepo orders;
    private final OrderItemRepo items;
    private final VendorRepo vendors;
    private final ProductRepo products;
    private final String adminKey;

    public OrderController(OrderRepo orders, OrderItemRepo items, VendorRepo vendors, ProductRepo products,
                           @Value("${aone.admin-key}") String adminKey) {
        this.orders = orders;
        this.items = items;
        this.vendors = vendors;
        this.products = products;
        this.adminKey = adminKey;
    }

    public record Line(Long productId, int qty) {}
    public record OrderReq(Long vendorId, String address, List<Line> items) {}
    public record StatusReq(String status) {}

    @PostMapping("/orders")
    @Transactional
    public Map<String, Object> place(@RequestAttribute("user") User user, @RequestBody OrderReq r) {
        if (r.address() == null || r.address().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery address is required");
        if (r.items() == null || r.items().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty");
        Vendor v = vendors.findById(r.vendorId() == null ? -1L : r.vendorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vendor not found"));
        if (!v.openNow) throw new ResponseStatusException(HttpStatus.CONFLICT, v.name + " is closed right now");

        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> lines = new ArrayList<>();
        for (Line l : r.items()) {
            if (l.qty() < 1 || l.qty() > 50)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be 1-50");
            Product p = products.findById(l.productId() == null ? -1L : l.productId())
                    .filter(x -> x.vendorId.equals(v.id) && x.available)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Product " + l.productId() + " is not available from this vendor"));
            OrderItem oi = new OrderItem();
            oi.productId = p.id;
            oi.name = p.name;
            oi.price = p.price;
            oi.qty = l.qty();
            lines.add(oi);
            subtotal = subtotal.add(p.price.multiply(BigDecimal.valueOf(l.qty())));
        }

        OrderEntity o = new OrderEntity();
        o.userId = user.id;
        o.vendorId = v.id;
        o.address = r.address().trim();
        o.subtotal = subtotal;
        o.deliveryFee = DELIVERY_FEE;
        o.total = subtotal.add(DELIVERY_FEE);
        o.status = "PLACED";
        o.createdAt = LocalDateTime.now();
        orders.save(o);
        for (OrderItem oi : lines) {
            oi.orderId = o.id;
            items.save(oi);
        }
        return view(o);
    }

    @GetMapping("/orders")
    public List<Map<String, Object>> mine(@RequestAttribute("user") User user) {
        return orders.findByUserIdOrderByIdDesc(user.id).stream().map(this::view).toList();
    }

    @GetMapping("/orders/{id}")
    public Map<String, Object> one(@RequestAttribute("user") User user, @PathVariable Long id) {
        OrderEntity o = orders.findById(id).filter(x -> x.userId.equals(user.id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return view(o);
    }

    /** Demo/vendor hook: advance an order. Requires header X-Admin-Key. */
    @PatchMapping("/admin/orders/{id}/status")
    public Map<String, Object> setStatus(@RequestHeader(value = "X-Admin-Key", required = false) String key,
                                         @PathVariable Long id, @RequestBody StatusReq r) {
        if (!adminKey.equals(key)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bad admin key");
        if (r.status() == null || !STATUSES.contains(r.status()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must be one of " + STATUSES);
        OrderEntity o = orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        o.status = r.status();
        orders.save(o);
        return view(o);
    }

    private Map<String, Object> view(OrderEntity o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.id);
        m.put("vendorId", o.vendorId);
        m.put("vendorName", vendors.findById(o.vendorId).map(v -> v.name).orElse("?"));
        m.put("address", o.address);
        m.put("subtotal", o.subtotal);
        m.put("deliveryFee", o.deliveryFee);
        m.put("total", o.total);
        m.put("status", o.status);
        m.put("createdAt", o.createdAt);
        m.put("items", items.findByOrderId(o.id));
        return m;
    }
}
