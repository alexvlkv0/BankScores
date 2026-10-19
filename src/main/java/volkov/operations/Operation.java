package volkov.operations;

import java.time.LocalDate;
import java.util.Objects;

public record Operation(long amount, LocalDate date, OperationType type, long balanceAfter) {
    public Operation {
        if (amount < 0) { throw new IllegalArgumentException("Сумма не может быть отрицательной");}
        Objects.requireNonNull(date, "Дата не может быть null");
        Objects.requireNonNull(type, "Тип операции не может быть null");
    }
}
