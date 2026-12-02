package volkov.accounts;

import volkov.accounts.exeptions.NonChronologicalOperationException;
import volkov.accounts.exeptions.UnsupportedOperationForAccountExeption;
import volkov.operations.OperationType;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Депозитный счёт с начислением процентов и ограничением на снятие до даты окончания срока.
 */
public final class DepositAccount extends BankAccount {
    private final int interestRate = 20;
    private final LocalDate endDate;

    private long interest = 0L;
    private LocalDate lastAccrualDate;
    private boolean interestCredited = false;
    private boolean closed = false;

    public DepositAccount(LocalDate depositEndDate) {
        this.endDate = Objects.requireNonNull(depositEndDate, "Дата не может быть null");
    }

    @Override
    protected void validateWithdraw(long amount, LocalDate date) {
        if (closed) {
            throw new UnsupportedOperationForAccountExeption("Счёт закрыт");
        }
        if (date.isBefore(endDate)) {
            throw new UnsupportedOperationForAccountExeption("Вывод невозможен до даты окончания");
        }
        accrueInterest(date);
    }

    @Override
    protected void validateDeposit(long amount, LocalDate date) {
        if (closed) {
            throw new UnsupportedOperationForAccountExeption("Счёт закрыт");
        }
        if (date.isAfter(endDate)) {
            throw new UnsupportedOperationForAccountExeption("Пополнение закрыто, тк срок счета истек");
        }
        accrueInterest(date);
    }

    /**
     * Начисляет и зачисляет накопленные проценты на баланс, если наступила дата окончания вклада.
     */
    public void creditInterestIfDeadlineHit(LocalDate date) throws NonChronologicalOperationException {
        Objects.requireNonNull(date, "Дата не может быть null");
        if (closed || interestCredited || date.isBefore(endDate)) {
            return;
        }
        accrueInterest(endDate);
        if (interest > 0) {
            applyOperation(interest, OperationType.INTEREST, endDate);
        }
        interestCredited = true;
    }

    /**
     * Закрывает вклад и возвращает итоговый баланс (без процентов при досрочном закрытии).
     */
    public long closeAccount(LocalDate date) throws NonChronologicalOperationException {
        Objects.requireNonNull(date, "Дата не может быть null");
        if (closed) {
            throw new UnsupportedOperationForAccountExeption("Счёт уже закрыт");
        }

        if (date.isBefore(endDate)) {
            interest = 0L;
        } else {
            creditInterestIfDeadlineHit(date);
        }

        closed = true;
        return getBalance();
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public long getInterest() {
        return interest;
    }

    public boolean isClosed() {
        return closed;
    }

    private void accrueInterest(LocalDate date) {
        LocalDate effectiveDate = date.isAfter(endDate) ? endDate : date;

        if (lastAccrualDate != null && effectiveDate.isAfter(lastAccrualDate)) {
            long days = ChronoUnit.DAYS.between(lastAccrualDate, effectiveDate);
            interest += Math.floorDiv(days * getBalance() * interestRate, effectiveDate.lengthOfYear() * 100L);
        }
        if (lastAccrualDate == null || effectiveDate.isAfter(lastAccrualDate)) {
            lastAccrualDate = effectiveDate;
        }
    }
}