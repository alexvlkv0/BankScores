package volkov.accounts;

import volkov.accounts.exeptions.InsufficientBalanceExeption;

import java.time.LocalDate;

/**
 * Кредитный счёт: допускает отрицательный баланс в пределах установленного кредитного лимита.
 */
public final class CreditLimitAccount extends BankAccount {
    private final long creditLimit;

    public CreditLimitAccount(long creditLimit) {
        this.creditLimit = creditLimit;
        if (creditLimit <= 0) {
            throw new IllegalArgumentException("Кредитный лимит должен быть больше 0");
        }
    }

    @Override
    protected void validateWithdraw(long amount, LocalDate date) throws InsufficientBalanceExeption {
        if (amount > this.getBalance() + creditLimit) {
            throw new InsufficientBalanceExeption("Сумма для вывода превышает кредитный лимит");
        }
    }

    @Override
    protected void validateDeposit(long amount, LocalDate date) {

    }

    public long getCreditLimit() {
        return creditLimit;
    }

    public long getDebt() {
        return creditLimit + this.getBalance();
    }
}
