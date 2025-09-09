package bo.edu.ucb.ms.accounting.api;

import bo.edu.ucb.ms.accounting.bl.RegisterJournalBl;
import bo.edu.ucb.ms.accounting.dto.JournalDto;
import bo.edu.ucb.ms.accounting.entity.Journal;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounting")
public class AccountingApi {

    @Autowired
    private RegisterJournalBl registerJournalBl;

    @PostMapping("/register-journal")
    public ResponseEntity<JournalDto> registerJournal(@RequestBody JournalDto journalDto) {
        try {
            Journal journal = registerJournalBl.registerJournal(journalDto);
            return ResponseEntity.ok(journalDto); // Return updated DTO with entry number
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/compensate-journal")
    public ResponseEntity<JournalDto> compensateJournal(@RequestParam String journalEntryNumber) {
        try {
            Journal compensating = registerJournalBl.compensateJournal(journalEntryNumber);
            JournalDto dto = new JournalDto();
            dto.setJournalEntryNumber(compensating.getJournalEntryNumber());
            dto.setAccountCode(compensating.getAccountCode());
            dto.setAccountName(compensating.getAccountName());
            dto.setDescription(compensating.getDescription());
            dto.setAmount(compensating.getDebitAmount().compareTo(BigDecimal.ZERO) > 0 ? compensating.getDebitAmount() : compensating.getCreditAmount());
            dto.setBalanceType(compensating.getBalanceType().name());
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}