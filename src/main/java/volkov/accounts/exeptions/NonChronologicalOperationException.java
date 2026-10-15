package volkov.accounts.exeptions;

public class NonChronologicalOperationException extends Exception {
    public NonChronologicalOperationException(String message) {
        super(message);
    }
}
