package volkov;

import volkov.accounts.BankAccount;
import volkov.accounts.CreditLimitAccount;
import volkov.accounts.DebitAccount;
import volkov.accounts.DepositAccount;
import volkov.accounts.exeptions.InsufficientBalanceExeption;
import volkov.accounts.exeptions.NonChronologicalOperationException;
import volkov.accounts.exeptions.UnsupportedOperationForAccountExeption;
import volkov.operations.Operation;
import volkov.users.UserProfile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Консольный демонстрационный сценарий наполнения модели и выполнения основных операций.
 */
public class ConsoleDemo {

    public static void main(String[] args) throws Exception {
        LocalDate baseDate = LocalDate.of(2026, 1, 1);
        List<UserProfile> profiles = createDemoProfiles(baseDate);

        System.out.println("=== 1. Наполнение модели ===");
        System.out.printf("Создано профилей: %d, счетов: %d%n", profiles.size(), profiles.size());
        for (int i = 0; i < 6; i++) {
            UserProfile profile = profiles.get(i);
            System.out.printf("  [%d] %s %s — %s%n",
                    i + 1,
                    profile.getFirstName(),
                    profile.getLastName(),
                    profile.getBankAccount().getClass().getSimpleName());
        }
        System.out.println("  ... и тд");

        DebitAccount debit = (DebitAccount) profiles.get(0).getBankAccount();
        DebitAccount secondDebit = (DebitAccount) profiles.get(3).getBankAccount();
        DepositAccount deposit = (DepositAccount) profiles.get(1).getBankAccount();
        CreditLimitAccount credit = (CreditLimitAccount) profiles.get(2).getBankAccount();

        System.out.println("\n=== 2. Пополнение счетов (deposit) ===");
        debit.deposit(5000, baseDate.plusDays(1));
        deposit.deposit(10_000, baseDate.plusDays(1));
        credit.deposit(1000, baseDate.plusDays(1));
        System.out.println("Дебетовый баланс после пополнения на 5000: " + debit.getBalance());
        System.out.println("Депозитный баланс после пополнения на 10000: " + deposit.getBalance());
        System.out.println("Кредитный баланс после пополнения на 1000: " + credit.getBalance());

        System.out.println("\n=== 3. Снятие средств (withdraw) ===");
        debit.withdraw(1200, baseDate.plusDays(5));
        credit.withdraw(3500, baseDate.plusDays(5));
        System.out.println("Дебетовый баланс после снятия 1200: " + debit.getBalance());
        System.out.println("Кредитный баланс после снятия 3500 (лимит " + credit.getCreditLimit() + "): "
                + credit.getBalance());

        System.out.println("\n=== 4. Перевод между счетами (transferTo) ===");
        System.out.printf("До перевода: отправитель=%d, получатель=%d%n",
                debit.getBalance(), secondDebit.getBalance());
        debit.transferTo(secondDebit, 800, baseDate.plusDays(10));
        System.out.printf("После перевода 800: отправитель=%d, получатель=%d%n",
                debit.getBalance(), secondDebit.getBalance());

        System.out.println("\n=== 5. Начисление процентов и закрытие вклада ===");
        LocalDate depositEnd = deposit.getEndDate();
        deposit.creditInterestIfDeadlineHit(depositEnd);
        System.out.println("Депозитный баланс после начисления процентов (" + depositEnd + "): " + deposit.getBalance());
        deposit.withdraw(2000, depositEnd.plusDays(1));
        System.out.println("Депозитный баланс после снятия 2000 по окончании срока: " + deposit.getBalance());
        long closedBalance = deposit.closeAccount(depositEnd.plusDays(2));
        System.out.println("Вклад закрыт, итоговый остаток: " + closedBalance + ", closed=" + deposit.isClosed());

        System.out.println("\n=== 6. Проверка обработки исключений ===");
        try {
            debit.withdraw(100_000, baseDate.plusDays(15));
        } catch (InsufficientBalanceExeption ex) {
            System.out.println("Поймано InsufficientBalanceExeption: " + ex.getMessage());
        }

        DepositAccount activeDeposit = (DepositAccount) profiles.get(4).getBankAccount();
        activeDeposit.deposit(3000, baseDate.plusDays(2));
        try {
            activeDeposit.withdraw(500, baseDate.plusDays(10));
        } catch (UnsupportedOperationForAccountExeption ex) {
            System.out.println("Поймано UnsupportedOperationForAccountExeption: " + ex.getMessage());
        }

        try {
            debit.deposit(500, baseDate);
        } catch (NonChronologicalOperationException ex) {
            System.out.println("Поймано NonChronologicalOperationException: " + ex.getMessage());
        }

        System.out.println("\n=== 7. Итоговая история операций (первый дебетовый счёт) ===");
        for (Operation op : debit.getOperations()) {
            System.out.printf("  %s | %-8s | сумма=%d | баланс после=%d%n",
                    op.date(), op.type(), op.amount(), op.balanceAfter());
        }

        int totalOperations = profiles.stream()
                .mapToInt(p -> p.getBankAccount().getOperations().size())
                .sum();
        int totalObjects = profiles.size() * 2 + totalOperations;
        System.out.printf("%nИтого объектов в модели: %d (профилей: %d, счетов: %d, операций: %d)%n",
                totalObjects, profiles.size(), profiles.size(), totalOperations);
    }

    private static List<UserProfile> createDemoProfiles(LocalDate baseDate) {
        String[] firstNames = {"Иван", "Алексей", "Дмитрий", "Сергей", "Максим", "Никита"};
        String[] lastNames = {"Иванов", "Петров", "Сидоров", "Волков", "Смирнов"};

        List<UserProfile> profiles = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            String firstName = firstNames[i % firstNames.length];
            String lastName = lastNames[i % lastNames.length] + "-" + (i + 1);
            BankAccount account = switch (i % 3) {
                case 0 -> new DebitAccount();
                case 1 -> new DepositAccount(baseDate.plusYears(1));
                default -> new CreditLimitAccount(10_000);
            };
            profiles.add(new UserProfile(firstName, lastName, account));
        }
        return profiles;
    }
}
