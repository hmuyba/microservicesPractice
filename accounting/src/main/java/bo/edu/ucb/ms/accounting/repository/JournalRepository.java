package bo.edu.ucb.ms.accounting.repository;

import bo.edu.ucb.ms.accounting.entity.Journal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface JournalRepository extends JpaRepository<Journal, Long> {
    Optional<Journal> findByJournalEntryNumber(String journalEntryNumber);
}