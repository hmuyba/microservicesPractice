package bo.edu.ucb.ms.sales.bl;

import bo.edu.ucb.ms.sales.client.AccountingClient;
import bo.edu.ucb.ms.sales.client.WarehouseClient;
import bo.edu.ucb.ms.sales.dto.JournalDto;
import bo.edu.ucb.ms.sales.dto.ProductDto;
import bo.edu.ucb.ms.sales.dto.SaleRequestDto;
import bo.edu.ucb.ms.sales.entity.Sale;
import bo.edu.ucb.ms.sales.repository.SaleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class CompleteSaleBl {

    private static final Logger LOGGER = LoggerFactory.getLogger(CompleteSaleBl.class);

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private WarehouseClient warehouseClient;

    @Autowired
    private AccountingClient accountingClient;

    @Transactional(propagation = Propagation.REQUIRED)
    public Sale createAndSaveSale(SaleRequestDto requestDto) {
        String saleNumber = "SALE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        LOGGER.info("Starting sale process for saleNumber={}, productId={}, quantity={}",
                saleNumber, requestDto.getProductId(), requestDto.getQuantity());

        // Validate product exists and has sufficient stock
        LOGGER.info("Fetching product from warehouse for productId={}", requestDto.getProductId());
        ResponseEntity<ProductDto> productResponse = warehouseClient.getProduct(requestDto.getProductId());
        if (!productResponse.getStatusCode().is2xxSuccessful() || productResponse.getBody() == null) {
            LOGGER.error("Product not found: productId={}, status={}",
                    requestDto.getProductId(), productResponse.getStatusCode());
            throw new IllegalArgumentException("Product with ID " + requestDto.getProductId() + " not found");
        }

        ProductDto productDto = productResponse.getBody();
        LOGGER.info("Product found: productId={}, stockQuantity={}",
                productDto.getId(), productDto.getStockQuantity());

        if (productDto.getStockQuantity() < requestDto.getQuantity()) {
            LOGGER.error("Insufficient stock for productId={}: available={}, requested={}",
                    productDto.getId(), productDto.getStockQuantity(), requestDto.getQuantity());
            throw new IllegalArgumentException("Insufficient stock. Available: " + productDto.getStockQuantity() +
                    ", Requested: " + requestDto.getQuantity());
        }

        // Create sale
        LOGGER.info("Creating sale record for saleNumber={}", saleNumber);
        Sale sale = new Sale(saleNumber, requestDto.getProductId(), requestDto.getQuantity(),
                requestDto.getPrice());
        sale.setTotalAmount(requestDto.getPrice().multiply(BigDecimal.valueOf(requestDto.getQuantity())));
        sale.setPaymentStatus("pending");
        LOGGER.info("Sale created: saleNumber={}, totalAmount={}", saleNumber, sale.getTotalAmount());

        // Step 1: Update stock in warehouse
        LOGGER.info("Updating stock in warehouse for productId={}, quantity={}",
                requestDto.getProductId(), requestDto.getQuantity());
        ResponseEntity<ProductDto> stockResponse = warehouseClient.updateStock(requestDto.getProductId(),
                requestDto.getQuantity());
        if (!stockResponse.getStatusCode().is2xxSuccessful()) {
            LOGGER.error("Failed to update stock for productId={}, status={}",
                    requestDto.getProductId(), stockResponse.getStatusCode());
            throw new RuntimeException("Failed to update stock for product ID " + requestDto.getProductId());
        }
        LOGGER.info("Stock updated successfully for productId={}", requestDto.getProductId());

        // Step 2: Register journal entries in accounting
        String debitEntryNumber = null;
        try {
            LOGGER.info("Registering journal entries for saleNumber={}", saleNumber);
            debitEntryNumber = registerSaleInJournal(sale);
            LOGGER.info("Journal entries registered successfully for saleNumber={}", saleNumber);

            // Step 3: Persist sale
            LOGGER.info("Saving sale to database: saleNumber={}", saleNumber);
            Sale savedSale = saleRepository.save(sale);
            LOGGER.info("Sale saved successfully: saleNumber={}, id={}", saleNumber, savedSale.getId());
            return savedSale;

        } catch (Exception e) {
            LOGGER.error("Sale failed for saleNumber={}: {}", saleNumber, e.getMessage());
            // Compensate stock
            LOGGER.info("Compensating stock for productId={}, quantity={}",
                    requestDto.getProductId(), requestDto.getQuantity());
            warehouseClient.compensateStock(requestDto.getProductId(), requestDto.getQuantity());
            // Compensate debit journal if created
            if (debitEntryNumber != null) {
                LOGGER.info("Compensating debit journal entry: {}", debitEntryNumber);
                accountingClient.compensateJournal(debitEntryNumber);
            }
            throw new RuntimeException("Sale failed due to accounting error: " + e.getMessage(), e);
        }
    }

    private String registerSaleInJournal(Sale sale) {
        LOGGER.info("Registering journal entries for saleNumber={}", sale.getSaleNumber());

        final String ACCOUNTS_RECEIVABLE_CODE = "1200";
        final String ACCOUNTS_RECEIVABLE_NAME = "Cuentas por Cobrar";
        final String SALES_REVENUE_CODE = "4100";
        final String SALES_REVENUE_NAME = "Ingresos por Ventas";
        final String CREATED_BY = "SISTEMA_VENTAS";
        final String DEPARTMENT = "VENTAS";

        // Debit entry for Accounts Receivable
        JournalDto debitDto = new JournalDto(
                ACCOUNTS_RECEIVABLE_CODE,
                ACCOUNTS_RECEIVABLE_NAME,
                "Venta - " + sale.getSaleNumber() + " - Producto ID: " + sale.getProductId(),
                sale.getTotalAmount(),
                "D",
                CREATED_BY);
        debitDto.setReferenceNumber(sale.getSaleNumber());
        debitDto.setDepartment(DEPARTMENT);
        debitDto.setTransactionDate(LocalDate.now());
        debitDto.setNotes("Registro automático por venta de producto");

        // Credit entry for Sales Revenue
        JournalDto creditDto = new JournalDto(
                SALES_REVENUE_CODE,
                SALES_REVENUE_NAME,
                "Venta - " + sale.getSaleNumber() + " - Producto ID: " + sale.getProductId(),
                sale.getTotalAmount(),
                "C",
                CREATED_BY);
        creditDto.setReferenceNumber(sale.getSaleNumber());
        creditDto.setDepartment(DEPARTMENT);
        creditDto.setTransactionDate(LocalDate.now());
        creditDto.setNotes("Registro automático por venta de producto");

        // Register debit entry
        LOGGER.info("Registering debit journal entry for saleNumber={}", sale.getSaleNumber());
        ResponseEntity<JournalDto> debitResponse = accountingClient.registerJournal(debitDto);
        if (!debitResponse.getStatusCode().is2xxSuccessful()) {
            LOGGER.error("Failed to register debit journal entry for saleNumber={}, status={}",
                    sale.getSaleNumber(), debitResponse.getStatusCode());
            throw new RuntimeException("Failed to register debit journal entry");
        }
        String debitEntryNumber = debitResponse.getBody().getJournalEntryNumber();
        LOGGER.info("Debit journal entry registered: saleNumber={}, entryNumber={}",
                sale.getSaleNumber(), debitEntryNumber);

        // Register credit entry
        try {
            LOGGER.info("Registering credit journal entry for saleNumber={}", sale.getSaleNumber());
            ResponseEntity<JournalDto> creditResponse = accountingClient.registerJournal(creditDto);
            if (!creditResponse.getStatusCode().is2xxSuccessful()) {
                LOGGER.error("Failed to register credit journal entry for saleNumber={}, status={}",
                        sale.getSaleNumber(), creditResponse.getStatusCode());
                // Compensate debit entry
                LOGGER.info("Compensating debit journal entry: {}", debitEntryNumber);
                accountingClient.compensateJournal(debitEntryNumber);
                throw new RuntimeException("Failed to register credit journal entry");
            }
            LOGGER.info("Credit journal entry registered successfully for saleNumber={}",
                    sale.getSaleNumber());
            return debitEntryNumber;
        } catch (Exception e) {
            LOGGER.error("Error registering credit journal entry for saleNumber={}: {}",
                    sale.getSaleNumber(), e.getMessage());
            LOGGER.info("Compensating debit journal entry due to error: {}", debitEntryNumber);
            accountingClient.compensateJournal(debitEntryNumber);
            throw e;
        }
    }
}