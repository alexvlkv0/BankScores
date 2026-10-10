package volkov.accounts;

import volkov.accounts.exeptions.InsufficientBalanceExeption;

import java.time.LocalDate;

public final class CreditLimitAccount extends BankAccount {
    private final long creditLimit;

    public CreditLimitAccount(long creditLimit) {
        this.creditLimit = creditLimit;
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

    public long getDebt() {
        return creditLimit + this.getBalance();
    }
}
