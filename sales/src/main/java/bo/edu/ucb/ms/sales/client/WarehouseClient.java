package bo.edu.ucb.ms.sales.client;

import bo.edu.ucb.ms.sales.dto.ProductDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "warehouse")
public interface WarehouseClient {
    @GetMapping("/api/warehouse/{id}")
    ResponseEntity<ProductDto> getProduct(@PathVariable("id") Integer id);

    @PostMapping("/api/warehouse/update-stock")
    ResponseEntity<ProductDto> updateStock(@RequestParam("productId") Integer productId, @RequestParam("quantity") Integer quantity);

    @PostMapping("/api/warehouse/compensate-stock")
    ResponseEntity<ProductDto> compensateStock(@RequestParam("productId") Integer productId, @RequestParam("quantity") Integer quantity);
}