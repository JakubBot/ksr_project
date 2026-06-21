package pl.ksr.foodorder;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.ksr.foodorder.domain.MenuItem;
import pl.ksr.foodorder.domain.Restaurant;
import pl.ksr.foodorder.repository.MenuItemRepository;
import pl.ksr.foodorder.repository.RestaurantRepository;

import java.math.BigDecimal;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RestaurantRepository restaurantRepo;
    private final MenuItemRepository menuItemRepo;

    DataInitializer(RestaurantRepository restaurantRepo, MenuItemRepository menuItemRepo) {
        this.restaurantRepo = restaurantRepo;
        this.menuItemRepo = menuItemRepo;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (restaurantRepo.count() > 0) return;

        Restaurant pizzeria = new Restaurant();
        pizzeria.setName("Pizza Roma");
        pizzeria.setAddress("ul. Marszałkowska 10, Warszawa");
        restaurantRepo.save(pizzeria);

        addItem(pizzeria, "Margherita",       "28.00");
        addItem(pizzeria, "Pepperoni",        "35.00");
        addItem(pizzeria, "Quattro Stagioni", "38.00");
        addItem(pizzeria, "Napoletana",       "32.00");

        Restaurant burger = new Restaurant();
        burger.setName("Burger House");
        burger.setAddress("ul. Nowy Świat 5, Warszawa");
        restaurantRepo.save(burger);

        addItem(burger, "Classic Burger", "24.00");
        addItem(burger, "BBQ Burger",     "29.00");
        addItem(burger, "Cheese Burger",  "26.00");
        addItem(burger, "Vege Burger",    "27.00");
    }

    private void addItem(Restaurant r, String name, String price) {
        MenuItem m = new MenuItem();
        m.setName(name);
        m.setPrice(new BigDecimal(price));
        m.setAvailable(true);
        m.setRestaurant(r);
        menuItemRepo.save(m);
    }
}
