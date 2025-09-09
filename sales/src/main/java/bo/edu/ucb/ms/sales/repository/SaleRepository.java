package bo.edu.ucb.ms.sales.repository;

import bo.edu.ucb.ms.sales.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    Optional<Sale> findBySaleNumber(String saleNumber);
}