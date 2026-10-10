package volkov.accounts;

import volkov.accounts.exeptions.UnsupportedOperationForAccountExeption;

import java.time.LocalDate;

public final class DepositAccount extends BankAccount {
    private final LocalDate endDate;

    public DepositAccount(LocalDate depositEndDate) {
        this.endDate = depositEndDate;
    }

    @Override
    protected void validateWithdraw(long amount, LocalDate date) {
        if (date.isBefore(endDate)) {
            throw new UnsupportedOperationForAccountExeption("Вывод невозможен до даты окончания");
        }
    }

    @Override
    protected void validateDeposit(long amount, LocalDate date) {

    }
}
