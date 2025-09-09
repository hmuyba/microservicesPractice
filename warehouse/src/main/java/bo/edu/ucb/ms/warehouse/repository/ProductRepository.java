package bo.edu.ucb.ms.warehouse.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import bo.edu.ucb.ms.warehouse.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Integer> {
    Optional<Product> findByName(String name);

    Optional<Product> findBySku(String sku);
}