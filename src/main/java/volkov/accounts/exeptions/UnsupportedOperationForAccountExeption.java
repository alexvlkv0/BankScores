package volkov.accounts.exeptions;

public class UnsupportedOperationForAccountExeption extends RuntimeException {
    public UnsupportedOperationForAccountExeption(String message) {
        super(message);
    }
}
