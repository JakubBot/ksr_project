package pl.ksr.foodorder.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import pl.ksr.foodorder.repository.MenuItemRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MenuService {

    private final MenuItemRepository menuItems;

    MenuService(MenuItemRepository menuItems) {
        this.menuItems = menuItems;
    }

    @CircuitBreaker(name = "database")
    public List<Map<String, Object>> getMenu() {
        return menuItems.findByAvailableTrue().stream()
                .map(m -> {
                    Map<String, Object> entry = new HashMap<>();
                    entry.put("id", m.getId());
                    entry.put("name", m.getName());
                    entry.put("price", m.getPrice());
                    entry.put("restaurantId", m.getRestaurant().getId());
                    return entry;
                })
                .collect(Collectors.toList());
    }
}
