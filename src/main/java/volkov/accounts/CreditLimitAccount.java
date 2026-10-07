package volkov.accounts;

import java.time.LocalDate;

public final class CreditLimitAccount extends BankAccount {

    @Override
    protected void validateWithdraw(long amount, LocalDate date) {

    }

    @Override
    protected void validateDeposit(long amount, LocalDate date) {

    }
}
