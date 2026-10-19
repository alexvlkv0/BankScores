package volkov.accounts;

import org.junit.jupiter.api.Test;
import volkov.accounts.exeptions.InsufficientBalanceExeption;
import volkov.accounts.exeptions.NonChronologicalOperationException;
import volkov.accounts.exeptions.UnsupportedOperationForAccountExeption;
import volkov.operations.Operation;
import volkov.operations.OperationType;
import volkov.users.UserProfile;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BankAccountTest {

    @Test
    void debitWithdrawExactBalanceLeavesZero() throws Exception {
        DebitAccount account = new DebitAccount();
        LocalDate date = LocalDate.of(2026, 10, 1);

        account.deposit(500, date);
        account.withdraw(500, date);

        assertEquals(0, account.getBalance());
        assertEquals(2, account.getOperations().size());
    }

    @Test
    void zeroAmountDepositAndWithdrawAllowed() throws Exception {
        DebitAccount account = new DebitAccount();
        LocalDate date = LocalDate.of(2026, 10, 1);

        account.deposit(0, date);
        account.withdraw(0, date);

        assertEquals(0, account.getBalance());
        assertEquals(2, account.getOperations().size());
    }

    @Test
    void debitWithdrawExceedingBalanceThrowsInsufficientBalance() throws Exception {
        DebitAccount account = new DebitAccount();
        LocalDate date = LocalDate.of(2026, 10, 1);
        account.deposit(300, date);

        assertThrows(InsufficientBalanceExeption.class, () -> account.withdraw(301, date));

        assertEquals(300, account.getBalance());
        assertEquals(1, account.getOperations().size());
    }

    @Test
    void creditAccountWithdrawUpToExactLimitSucceeds() throws Exception {
        CreditLimitAccount account = new CreditLimitAccount(1000);
        LocalDate date = LocalDate.of(2026, 10, 1);

        account.deposit(200, date);
        account.withdraw(1200, date);

        assertEquals(-1000, account.getBalance());
        assertEquals(0, account.getDebt());
    }

    @Test
    void creditAccountWithdrawExceedingLimitThrowsInsufficientBalance() throws Exception {
        CreditLimitAccount account = new CreditLimitAccount(1000);
        LocalDate date = LocalDate.of(2026, 10, 1);
        account.deposit(200, date);

        assertThrows(InsufficientBalanceExeption.class, () -> account.withdraw(1201, date));
        assertEquals(200, account.getBalance());
    }

    @Test
    void creditAccountNonPositiveLimitThrowsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> new CreditLimitAccount(0));
        assertThrows(IllegalArgumentException.class, () -> new CreditLimitAccount(-500));
    }

    @Test
    void depositAccountAllowsOperationsOnExactEndDate() throws Exception {
        LocalDate endDate = LocalDate.of(2026, 12, 31);
        DepositAccount account = new DepositAccount(endDate);

        account.deposit(1000, endDate);
        account.withdraw(400, endDate);

        assertEquals(600, account.getBalance());
    }

    @Test
    void depositAccountWithdrawBeforeEndDateThrowsUnsupported() throws Exception {
        LocalDate endDate = LocalDate.of(2026, 12, 31);
        DepositAccount account = new DepositAccount(endDate);
        account.deposit(1000, endDate.minusDays(10));

        assertThrows(UnsupportedOperationForAccountExeption.class,
                () -> account.withdraw(100, endDate.minusDays(1)));
        assertEquals(1000, account.getBalance());
    }

    @Test
    void depositAccountDepositAfterEndDateThrowsUnsupported() throws Exception {
        LocalDate endDate = LocalDate.of(2026, 12, 31);
        DepositAccount account = new DepositAccount(endDate);
        account.deposit(1000, endDate);

        assertThrows(UnsupportedOperationForAccountExeption.class,
                () -> account.deposit(100, endDate.plusDays(1)));
    }

    @Test
    void depositAccountCreditsInterestOnceAtDeadline() throws Exception {
        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2027, 1, 1);
        DepositAccount account = new DepositAccount(endDate);

        account.deposit(10_000, startDate);
        account.creditInterestIfDeadlineHit(endDate);
        account.creditInterestIfDeadlineHit(endDate.plusDays(5));

        assertEquals(12_000, account.getBalance());
        assertEquals(2, account.getOperations().size());
        assertEquals(OperationType.INTEREST, account.getOperations().getLast().type());
    }

    @Test
    void depositAccountOperationsAfterCloseThrowUnsupported() throws Exception {
        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2027, 1, 1);
        DepositAccount account = new DepositAccount(endDate);
        account.deposit(10_000, startDate);

        long finalBalance = account.closeAccount(startDate.plusMonths(6));

        assertEquals(10_000, finalBalance);
        assertEquals(0, account.getInterest());
        assertTrue(account.isClosed());
        assertThrows(UnsupportedOperationForAccountExeption.class, () -> account.deposit(100, startDate.plusMonths(7)));
        assertThrows(UnsupportedOperationForAccountExeption.class, () -> account.withdraw(100, endDate));
        assertThrows(UnsupportedOperationForAccountExeption.class, () -> account.closeAccount(endDate));
    }

    @Test
    void sameDayOperationsAllowedInChronologicalOrder() throws Exception {
        DebitAccount account = new DebitAccount();
        LocalDate date = LocalDate.of(2026, 10, 15);

        account.deposit(500, date);
        account.withdraw(200, date);
        account.deposit(100, date);

        assertEquals(400, account.getBalance());
        assertEquals(3, account.getOperations().size());
    }

    @Test
    void nonChronologicalOperationThrowsAndPreservesState() throws Exception {
        DebitAccount sender = new DebitAccount();
        DebitAccount recipient = new DebitAccount();

        sender.deposit(1000, LocalDate.of(2026, 10, 10));
        recipient.deposit(500, LocalDate.of(2026, 10, 20));

        assertThrows(NonChronologicalOperationException.class,
                () -> sender.deposit(100, LocalDate.of(2026, 10, 9)));
        assertThrows(NonChronologicalOperationException.class,
                () -> sender.withdraw(100, LocalDate.of(2026, 10, 9)));
        assertThrows(NonChronologicalOperationException.class,
                () -> sender.transferTo(recipient, 200, LocalDate.of(2026, 10, 15)));

        assertEquals(1000, sender.getBalance());
        assertEquals(500, recipient.getBalance());
        assertEquals(1, sender.getOperations().size());
        assertEquals(1, recipient.getOperations().size());
    }

    @Test
    void negativeAmountAndNullOrSelfTransferThrowExceptions() {
        DebitAccount account = new DebitAccount();
        LocalDate date = LocalDate.of(2026, 10, 10);

        assertThrows(IllegalArgumentException.class, () -> account.deposit(-1, date));
        assertThrows(IllegalArgumentException.class, () -> account.withdraw(-1, date));
        assertThrows(NullPointerException.class, () -> account.deposit(100, null));
        assertThrows(NullPointerException.class, () -> account.transferTo(null, 100, date));
        assertThrows(IllegalArgumentException.class, () -> account.transferTo(account, 100, date));
        assertThrows(NullPointerException.class, () -> new DepositAccount(null));
    }

    @Test
    void transferUpdatesBothAccountsAndRecordsBalanceAfter() throws Exception {
        DebitAccount sender = new DebitAccount();
        DebitAccount recipient = new DebitAccount();
        LocalDate date = LocalDate.of(2026, 10, 10);

        sender.deposit(1000, date);
        sender.transferTo(recipient, 350, date);

        assertEquals(650, sender.getBalance());
        assertEquals(350, recipient.getBalance());

        Operation senderOp = sender.getOperations().getLast();
        Operation recipientOp = recipient.getOperations().getLast();
        assertEquals(OperationType.TRANSFER, senderOp.type());
        assertEquals(OperationType.TRANSFER, recipientOp.type());
        assertEquals(650, senderOp.balanceAfter());
        assertEquals(350, recipientOp.balanceAfter());
    }

    @Test
    void bankAccountEqualsAndHashCodeContract() throws Exception {
        DebitAccount debit1 = new DebitAccount();
        DebitAccount debit2 = new DebitAccount();
        CreditLimitAccount credit = new CreditLimitAccount(5000);

        // Рефлексивность и согласованность hashCode
        assertTrue(debit1.equals(debit1));
        assertEquals(debit1.hashCode(), debit1.hashCode());

        // Неизменность hashCode и равенства при изменении баланса
        int initialHash = debit1.hashCode();
        debit1.deposit(1000, LocalDate.of(2026, 10, 10));
        assertEquals(initialHash, debit1.hashCode());
        assertTrue(debit1.equals(debit1));

        // Сравнение с null, другим классом и другим счётом того же класса
        assertFalse(debit1.equals(null));
        assertFalse(debit1.equals("account"));
        assertFalse(debit1.equals(credit));
        assertFalse(debit1.equals(debit2));
        assertFalse(debit2.equals(debit1));
        assertNotEquals(debit1.getId(), debit2.getId());
    }

    @Test
    void userProfileValidationThrowsOnInvalidArguments() {
        DebitAccount account = new DebitAccount();

        assertThrows(IllegalArgumentException.class, () -> new UserProfile("  ", "Иванов", account));
        assertThrows(IllegalArgumentException.class, () -> new UserProfile("Иван", null, account));
        assertThrows(NullPointerException.class, () -> new UserProfile("Иван", "Иванов", null));
    }
}
