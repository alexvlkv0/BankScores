package volkov.accounts;

import volkov.operations.Operation;

import java.time.LocalDate;

public sealed abstract class BankAccount permits DebitAccount, DepositAccount, CreditLimitAccount {
    private static long nextId = 1;

    private final AccountId id;
    private long balance;
    private LocalDate openingDate;

    protected BankAccount() {
        id = new AccountId(nextId++);
    }

    private void withdraw(long amount, LocalDate date) {
        validateWithdraw(amount, date);
        balance -= amount;
        //TODO: запись Operation в выписку
    }

    protected abstract void validateWithdraw(long amount, LocalDate date);

    private void deposit(long amount, LocalDate date) {
        validateDeposit(amount, date);
        balance += amount;
        //TODO: запись Operation в выписку
    }

    protected abstract void validateDeposit(long amount, LocalDate date);

    private void transferTo(BankAccount recipientAccount, long amount, LocalDate date) {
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

    public LocalDate getOpeningDate() {
        return openingDate;
    }
}
