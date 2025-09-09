package bo.edu.ucb.ms.sales.api;

import bo.edu.ucb.ms.sales.bl.CompleteSaleBl;
import bo.edu.ucb.ms.sales.dto.ErrorResponseDto;
import bo.edu.ucb.ms.sales.dto.SaleRequestDto;
import bo.edu.ucb.ms.sales.dto.SaleResponseDto;
import bo.edu.ucb.ms.sales.entity.Sale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/sales")
public class SaleApi {

    private static final Logger LOGGER = LoggerFactory.getLogger(SaleApi.class);

    @Autowired
    private CompleteSaleBl completeSaleBl;

    @PostMapping
    public ResponseEntity<?> createSale(@Valid @RequestBody SaleRequestDto requestDto) {
        LOGGER.info("Processing sale request for productId={}", requestDto.getProductId());
        try {
            Sale savedSale = completeSaleBl.createAndSaveSale(requestDto);
            SaleResponseDto responseDto = convertToDto(savedSale);
            LOGGER.info("Sale created successfully: saleNumber={}, id={}",
                    responseDto.getSaleNumber(), responseDto.getId());
            return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
        } catch (IllegalArgumentException e) {
            LOGGER.error("Validation error in sale request: {}", e.getMessage());
            ErrorResponseDto errorResponse = new ErrorResponseDto(
                    HttpStatus.BAD_REQUEST.value(),
                    "Validation error: " + e.getMessage(),
                    LocalDateTime.now(),
                    "/api/sales");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            LOGGER.error("Internal error processing sale: {}", e.getMessage());
            ErrorResponseDto errorResponse = new ErrorResponseDto(
                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                    "Sale failed due to accounting error: " + e.getMessage(),
                    LocalDateTime.now(),
                    "/api/sales");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    private SaleResponseDto convertToDto(Sale sale) {
        SaleResponseDto dto = new SaleResponseDto();
        dto.setId(sale.getId());
        dto.setSaleNumber(sale.getSaleNumber());
        dto.setProductId(sale.getProductId());
        dto.setQuantity(sale.getQuantity());
        dto.setUnitPrice(sale.getUnitPrice());
        dto.setTotalAmount(sale.getTotalAmount());
        dto.setDiscountPercentage(sale.getDiscountPercentage());
        dto.setDiscountAmount(sale.getDiscountAmount());
        dto.setFinalAmount(sale.getFinalAmount());
        dto.setSaleDate(sale.getSaleDate());
        dto.setCustomerId(sale.getCustomerId());
        dto.setCustomerName(sale.getCustomerName());
        dto.setSalesperson(sale.getSalesperson());
        dto.setPaymentMethod(sale.getPaymentMethod());
        dto.setPaymentStatus(sale.getPaymentStatus());
        dto.setNotes(sale.getNotes());
        dto.setCreatedAt(sale.getCreatedAt());
        dto.setUpdatedAt(sale.getUpdatedAt());
        return dto;
    }
}