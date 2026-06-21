package pl.ksr.foodorder.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.ksr.foodorder.domain.Restaurant;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {}
