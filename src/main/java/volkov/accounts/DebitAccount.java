package volkov.accounts;

import volkov.accounts.exeptions.InsufficientBalanceExeption;

import java.time.LocalDate;

public final class DebitAccount extends BankAccount {
    @Override
    protected void validateWithdraw(long amount, LocalDate date) throws InsufficientBalanceExeption {
        if (amount > this.getBalance()) {
            throw new InsufficientBalanceExeption("Сумма для вывода превышает баланс на счете");
        }
    }

    @Override
    protected void validateDeposit(long amount, LocalDate date) {

    }
}
