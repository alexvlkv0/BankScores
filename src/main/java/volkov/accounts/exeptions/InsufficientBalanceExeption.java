package volkov.accounts.exeptions;

public class InsufficientBalanceExeption extends Exception{
    public InsufficientBalanceExeption(String message) {
        super(message);
    }
}
