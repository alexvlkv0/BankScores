package volkov.accounts.exeptions;

/**
 * Исключение при попытке выполнить операцию с датой раньше последней зафиксированной операции.
 */
public class NonChronologicalOperationException extends Exception {
    public NonChronologicalOperationException(String message) {
        super(message);
    }
}
