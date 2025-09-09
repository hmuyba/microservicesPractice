package bo.edu.ucb.ms.sales.client;

import bo.edu.ucb.ms.sales.dto.JournalDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "accounting")
public interface AccountingClient {
    @PostMapping("/api/accounting/register-journal")
    ResponseEntity<JournalDto> registerJournal(@RequestBody JournalDto journalDto);

    @PostMapping("/api/accounting/compensate-journal")
    ResponseEntity<JournalDto> compensateJournal(@RequestParam("journalEntryNumber") String journalEntryNumber);
}