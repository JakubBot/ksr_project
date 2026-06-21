package pl.ksr.foodorder.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.ksr.foodorder.domain.MenuItem;

import java.util.List;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    List<MenuItem> findByAvailableTrue();
}
