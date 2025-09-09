package bo.edu.ucb.ms.accounting.bl;

import bo.edu.ucb.ms.accounting.dto.JournalDto;
import bo.edu.ucb.ms.accounting.entity.Journal;
import bo.edu.ucb.ms.accounting.repository.JournalRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class RegisterJournalBl {

    @Autowired
    private JournalRepository journalRepository;

    @Transactional(propagation = Propagation.REQUIRED)
    public Journal registerJournal(JournalDto journalDto) {
        // Simulate error for amount = 0.99
        if (journalDto.getAmount().compareTo(new BigDecimal("0.99")) == 0) {
            throw new IllegalArgumentException("Error: Journal amount cannot be 0.99 (test trigger)");
        }

        // Validations
        if (journalDto == null) {
            throw new IllegalArgumentException("JournalDto cannot be null");
        }
        if (journalDto.getAccountCode() == null || journalDto.getAccountCode().trim().isEmpty()) {
            throw new IllegalArgumentException("Account code is required");
        }
        if (journalDto.getAccountName() == null || journalDto.getAccountName().trim().isEmpty()) {
            throw new IllegalArgumentException("Account name is required");
        }
        if (journalDto.getDescription() == null || journalDto.getDescription().trim().isEmpty()) {
            throw new IllegalArgumentException("Description is required");
        }
        if (journalDto.getAmount() == null || journalDto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (journalDto.getBalanceType() == null ||
                (!journalDto.getBalanceType().equals("D") && !journalDto.getBalanceType().equals("C"))) {
            throw new IllegalArgumentException("Balance type must be 'D' (Debit) or 'C' (Credit)");
        }
        if (journalDto.getCreatedBy() == null || journalDto.getCreatedBy().trim().isEmpty()) {
            throw new IllegalArgumentException("Created by is required");
        }

        // Create journal entry
        Journal journal = new Journal();
        String journalEntryNumber = generateJournalEntryNumber();
        journal.setJournalEntryNumber(journalEntryNumber);
        journal.setAccountCode(journalDto.getAccountCode().trim());
        journal.setAccountName(journalDto.getAccountName().trim());
        journal.setDescription(journalDto.getDescription().trim());
        journal.setCreatedBy(journalDto.getCreatedBy().trim());

        LocalDate transactionDate = journalDto.getTransactionDate() != null
                ? journalDto.getTransactionDate()
                : LocalDate.now();
        journal.setTransactionDate(transactionDate);
        journal.setPostingDate(LocalDate.now());

        BigDecimal amount = journalDto.getAmount();
        if ("D".equals(journalDto.getBalanceType())) {
            journal.setDebitAmount(amount);
            journal.setCreditAmount(BigDecimal.ZERO);
            journal.setBalanceType(Journal.BalanceType.D);
        } else {
            journal.setDebitAmount(BigDecimal.ZERO);
            journal.setCreditAmount(amount);
            journal.setBalanceType(Journal.BalanceType.C);
        }

        if (journalDto.getReferenceNumber() != null && !journalDto.getReferenceNumber().trim().isEmpty()) {
            journal.setReferenceNumber(journalDto.getReferenceNumber().trim());
        }
        if (journalDto.getDepartment() != null && !journalDto.getDepartment().trim().isEmpty()) {
            journal.setDepartment(journalDto.getDepartment().trim());
        }
        if (journalDto.getCostCenter() != null && !journalDto.getCostCenter().trim().isEmpty()) {
            journal.setCostCenter(journalDto.getCostCenter().trim());
        }
        if (journalDto.getNotes() != null && !journalDto.getNotes().trim().isEmpty()) {
            journal.setNotes(journalDto.getNotes().trim());
        }

        journal.setCurrencyCode("USD");
        journal.setExchangeRate(BigDecimal.ONE);
        journal.setStatus(Journal.Status.DRAFT);

        return journalRepository.save(journal);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public Journal compensateJournal(String journalEntryNumber) {
        Journal journal = journalRepository.findByJournalEntryNumber(journalEntryNumber)
                .orElseThrow(() -> new IllegalArgumentException("Journal entry " + journalEntryNumber + " not found"));

        if (journal.getStatus() != Journal.Status.DRAFT) {
            throw new IllegalStateException("Only draft entries can be compensated");
        }

        journal.setStatus(Journal.Status.REVERSED);
        String reversedEntryNumber = generateJournalEntryNumber();
        journal.setReversedByEntry(reversedEntryNumber);

        return journalRepository.save(journal);
    }

    private String generateJournalEntryNumber() {
        LocalDate now = LocalDate.now();
        long timestamp = System.currentTimeMillis() % 100000;
        return String.format("JE-%s-%05d",
                now.format(DateTimeFormatter.ofPattern("yyyyMMdd")),
                timestamp);
    }
}