package bo.edu.ucb.ms.warehouse.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import bo.edu.ucb.ms.warehouse.bl.ProductStockBl;
import bo.edu.ucb.ms.warehouse.dto.ProductDto;
import bo.edu.ucb.ms.warehouse.entity.Product;

@RestController
@RequestMapping("/api/warehouse")
public class WarehouseApi {

    @Autowired
    private ProductStockBl productStockBl;

    @GetMapping("/{id}")
    public ResponseEntity<ProductDto> getProduct(@PathVariable Integer id) {
        Product product = productStockBl.getProductById(id);
        if (product == null) {
            return ResponseEntity.notFound().build();
        }
        ProductDto dto = new ProductDto(product.getName(), product.getPrice(), product.getStockQuantity());
        dto.setId(product.getId());
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/update-stock")
    public ResponseEntity<ProductDto> updateStock(@RequestParam Integer productId, @RequestParam Integer quantity) {
        try {
            Product product = productStockBl.updateProductStock(productId, quantity, true);
            ProductDto dto = new ProductDto(product.getName(), product.getPrice(), product.getStockQuantity());
            dto.setId(product.getId());
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    @PostMapping("/compensate-stock")
    public ResponseEntity<ProductDto> compensateStock(@RequestParam Integer productId, @RequestParam Integer quantity) {
        try {
            Product product = productStockBl.updateProductStock(productId, quantity, false);
            ProductDto dto = new ProductDto(product.getName(), product.getPrice(), product.getStockQuantity());
            dto.setId(product.getId());
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }
}