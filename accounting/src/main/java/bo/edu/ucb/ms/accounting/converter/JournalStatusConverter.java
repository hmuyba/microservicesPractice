package bo.edu.ucb.ms.accounting.converter;

import bo.edu.ucb.ms.accounting.entity.Journal.Status;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class JournalStatusConverter implements AttributeConverter<Status, String> {

    @Override
    public String convertToDatabaseColumn(Status status) {
        if (status == null) {
            return null;
        }
        return status.name().toLowerCase(); // Convierte POSTED → posted
    }

    @Override
    public Status convertToEntityAttribute(String value) {
        if (value == null) {
            return null;
        }
        return Status.valueOf(value.toUpperCase()); // Convierte posted → POSTED
    }
}