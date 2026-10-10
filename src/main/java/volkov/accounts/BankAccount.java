package volkov.accounts;

import volkov.accounts.exeptions.InsufficientBalanceExeption;

import java.time.LocalDate;
import java.util.Objects;

public sealed abstract class BankAccount permits DebitAccount, DepositAccount, CreditLimitAccount {
    private static long nextId = 1;

    private final AccountId id;
    private long balance;

    protected BankAccount() {
        id = new AccountId(nextId++);
    }

    private void withdraw(long amount, LocalDate date) throws InsufficientBalanceExeption {
        if (amount < 0) { throw new IllegalArgumentException("Сумма не может быть отрицательной");}
        Objects.requireNonNull(date, "Дата не может быть null");

        validateWithdraw(amount, date);
        balance -= amount;
        //TODO: запись Operation в выписку
    }

    protected abstract void validateWithdraw(long amount, LocalDate date) throws InsufficientBalanceExeption;

    private void deposit(long amount, LocalDate date) {
        if (amount < 0) { throw new IllegalArgumentException("Сумма не может быть отрицательной");}
        Objects.requireNonNull(date, "Дата не может быть null");

        validateDeposit(amount, date);
        balance += amount;
        //TODO: запись Operation в выписку
    }

    protected abstract void validateDeposit(long amount, LocalDate date);

    private void transferTo(BankAccount recipientAccount, long amount, LocalDate date) throws InsufficientBalanceExeption {
        validateWithdraw(amount, date);
        recipientAccount.validateDeposit(amount, date);
        
        this.balance -= amount;
        recipientAccount.balance += amount;

        //TODO: запись Operation в выписку
    }

    public AccountId getId() {
        return id;
    }

    public long getBalance() {
        return balance;
    }
}
