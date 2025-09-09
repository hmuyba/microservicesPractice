package bo.edu.ucb.ms.warehouse.bl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import bo.edu.ucb.ms.warehouse.entity.Product;
import bo.edu.ucb.ms.warehouse.repository.ProductRepository;

@Service
public class ProductStockBl {

    @Autowired
    private ProductRepository productRepository;

    public Product getProductById(Integer id) {
        return productRepository.findById(id).orElse(null);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public Product updateProductStock(Integer productId, Integer quantity, boolean isDeduction) {
        if (productId == null) {
            throw new IllegalArgumentException("Product ID cannot be null");
        }
        if (quantity == null || quantity < 0) {
            throw new IllegalArgumentException("Quantity must be non-negative");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product with ID " + productId + " not found"));

        int newStock = isDeduction ? product.getStockQuantity() - quantity : product.getStockQuantity() + quantity;
        if (newStock < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative. Available: "
                    + product.getStockQuantity() + ", Requested: " + quantity);
        }

        product.setStockQuantity(newStock);
        return productRepository.save(product);
    }
}