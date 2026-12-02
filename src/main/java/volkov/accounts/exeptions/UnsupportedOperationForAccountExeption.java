package volkov.accounts.exeptions;

/**
 * Исключение при выполнении операции, недоступной для данного типа или состояния счёта.
 */
public class UnsupportedOperationForAccountExeption extends RuntimeException {
    public UnsupportedOperationForAccountExeption(String message) {
        super(message);
    }
}
