package pl.ksr.foodorder.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.ksr.foodorder.domain.Order;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findAllByOrderByCreatedAtDesc();
}
