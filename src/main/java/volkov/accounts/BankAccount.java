package volkov.accounts;

import volkov.accounts.exeptions.InsufficientBalanceExeption;
import volkov.accounts.exeptions.NonChronologicalOperationException;
import volkov.operations.Operation;
import volkov.operations.OperationType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public sealed abstract class BankAccount permits DebitAccount, DepositAccount, CreditLimitAccount {
    private static long nextId = 1;

    private final AccountId id;
    private long balance;
    private final List<Operation> operations = new ArrayList<>();

    protected BankAccount() {
        id = new AccountId(nextId++);
    }

    public void withdraw(long amount, LocalDate date)
            throws InsufficientBalanceExeption, NonChronologicalOperationException {
        validateAmountAndDate(amount, date);

        validateWithdraw(amount, date);
        balance -= amount;
        operations.add(new Operation(amount, date, OperationType.WITHDRAW, balance));
    }

    protected abstract void validateWithdraw(long amount, LocalDate date) throws InsufficientBalanceExeption;

    public void deposit(long amount, LocalDate date) throws NonChronologicalOperationException {
        validateAmountAndDate(amount, date);

        validateDeposit(amount, date);
        balance += amount;
        operations.add(new Operation(amount, date, OperationType.DEPOSIT, balance));
    }

    protected abstract void validateDeposit(long amount, LocalDate date);

    public void transferTo(BankAccount recipientAccount, long amount, LocalDate date)
            throws InsufficientBalanceExeption, NonChronologicalOperationException {
        Objects.requireNonNull(recipientAccount, "Счёт получателя не может быть null");
        if (recipientAccount == this) {
            throw new IllegalArgumentException("Нельзя перевести средства на тот же счёт");
        }
        validateAmountAndDate(amount, date);
        recipientAccount.validateChronologicalOrder(date);

        validateWithdraw(amount, date);
        recipientAccount.validateDeposit(amount, date);

        this.balance -= amount;
        recipientAccount.balance += amount;

        this.operations.add(new Operation(amount, date, OperationType.TRANSFER, this.balance));
        recipientAccount.operations.add(new Operation(amount, date, OperationType.TRANSFER, recipientAccount.balance));
    }

    private void validateChronologicalOrder(LocalDate date)
            throws NonChronologicalOperationException {
        if (!operations.isEmpty()) {
            LocalDate lastOperationDate = operations.getLast().date();
            if (date.isBefore(lastOperationDate)) {
                throw new NonChronologicalOperationException(
                        "Дата операции (" + date + ") не может быть раньше даты последней операции (" + lastOperationDate + ")"
                );
            }
        }
    }

    private void validateAmountAndDate(long amount, LocalDate date) throws NonChronologicalOperationException {
        if (amount < 0) {
            throw new IllegalArgumentException("Сумма не может быть отрицательной");
        }
        Objects.requireNonNull(date, "Дата не может быть null");
        validateChronologicalOrder(date);
    }

    protected void applyOperation(long delta, OperationType type, LocalDate date) throws NonChronologicalOperationException {
        validateAmountAndDate(delta, date);
        this.balance += delta;
        this.operations.add(new Operation(delta, date, type, this.balance));
    }

    public AccountId getId() {
        return id;
    }

    public long getBalance() {
        return balance;
    }

    public List<Operation> getOperations() {
        return Collections.unmodifiableList(operations);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        BankAccount ba = (BankAccount) o;
        return Objects.equals(id, ba.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
