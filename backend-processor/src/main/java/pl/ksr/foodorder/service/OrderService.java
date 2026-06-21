package pl.ksr.foodorder.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.ksr.foodorder.domain.*;
import pl.ksr.foodorder.repository.MenuItemRepository;
import pl.ksr.foodorder.repository.OrderRepository;
import pl.ksr.foodorder.repository.RestaurantRepository;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final MenuItemRepository menuItems;
    private final RestaurantRepository restaurants;

    OrderService(OrderRepository orders, MenuItemRepository menuItems, RestaurantRepository restaurants) {
        this.orders = orders;
        this.menuItems = menuItems;
        this.restaurants = restaurants;
    }

    @Transactional
    @CircuitBreaker(name = "database")
    public Map<String, Object> create(Map<String, Object> p) {
        Long restaurantId = toLong(p.get("restaurantId"));
        Restaurant restaurant = restaurants.findById(restaurantId)
                .orElseThrow(() -> new IllegalArgumentException("Restaurant not found: " + restaurantId));

        Order order = new Order();
        order.setCustomerName((String) p.get("customerName"));
        order.setCustomerPhone((String) p.get("customerPhone"));
        order.setRestaurant(restaurant);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rawItems = (List<Map<String, Object>>) p.getOrDefault("items", List.of());
        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> i : rawItems) {
            Long menuItemId = toLong(i.get("menuItemId"));
            int qty = ((Number) i.get("quantity")).intValue();
            MenuItem mi = menuItems.findById(menuItemId)
                    .orElseThrow(() -> new IllegalArgumentException("MenuItem not found: " + menuItemId));
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setMenuItem(mi);
            oi.setQuantity(qty);
            oi.setPrice(mi.getPrice());
            order.getItems().add(oi);
            total = total.add(mi.getPrice().multiply(BigDecimal.valueOf(qty)));
        }
        order.setTotal(total);
        return toMap(orders.save(order));
    }

    @Transactional
    @CircuitBreaker(name = "database")
    public Map<String, Object> cancel(Long orderId) {
        Order o = orders.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        o.setStatus(OrderStatus.CANCELLED);
        return toMap(orders.save(o));
    }

    @Transactional
    @CircuitBreaker(name = "database")
    public Map<String, Object> updateStatus(Long orderId, String status) {
        Order o = orders.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        o.setStatus(OrderStatus.valueOf(status));
        return toMap(orders.save(o));
    }

    @CircuitBreaker(name = "database")
    public List<Map<String, Object>> findAll() {
        return orders.findAllByOrderByCreatedAtDesc().stream().map(this::toMap).collect(Collectors.toList());
    }

    @CircuitBreaker(name = "database")
    public Map<String, Object> findById(Long id) {
        return toMap(orders.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id)));
    }

    private Map<String, Object> toMap(Order o) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", o.getId());
        m.put("status", o.getStatus().name());
        m.put("customerName", o.getCustomerName());
        m.put("customerPhone", o.getCustomerPhone());
        m.put("total", o.getTotal());
        m.put("createdAt", o.getCreatedAt().toString());
        return m;
    }

    private Long toLong(Object v) {
        return ((Number) v).longValue();
    }
}
