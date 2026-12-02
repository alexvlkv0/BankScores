package volkov.accounts.exeptions;

/**
 * Исключение, возникающее при недостатке средств или превышении кредитного лимита.
 */
public class InsufficientBalanceExeption extends Exception{
    public InsufficientBalanceExeption(String message) {
        super(message);
    }
}
