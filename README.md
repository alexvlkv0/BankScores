# Банковские счета

Проект на Java 21 и JavaFX: объектная модель банковских счетов (`DebitAccount`, `DepositAccount`, `CreditLimitAccount`), профили пользователей, учёт истории операций с проверкой хронологического порядка, выписка за период и графический интерфейс.

## Запуск

Нужны JDK 21 и Maven.

Графический интерфейс (JavaFX):

```bash
mvn javafx:run
```

Консольная демонстрация:

```bash
mvn compile exec:java -Dexec.mainClass=volkov.ConsoleDemo
```

Тесты:

```bash
mvn test
```

Документация в `target/reports/apidocs`:

```bash
mvn javadoc:javadoc
```

## Модель

```
src/main/java/volkov/
├── Main.java                                  точка входа JavaFX-приложения
├── ConsoleDemo.java                           консольная демонстрация (30 профилей и все операции)
├── accounts/                                  банковские счета
│   ├── BankAccount                            sealed abstract: DebitAccount | DepositAccount | CreditLimitAccount
│   ├── AccountId                              record-идентификатор счёта
│   ├── DebitAccount                           дебетовый счёт (без ухода в минус)
│   ├── DepositAccount                         вклад с процентами (20%) и датой окончания срока
│   ├── CreditLimitAccount                     кредитный счёт с заданным лимитом
│   └── exeptions/                             исключения доменной модели
│       ├── InsufficientBalanceExeption        нехватка средств или превышение лимита
│       ├── NonChronologicalOperationException операция с датой раньше последней
│       └── UnsupportedOperationForAccountExeption операция запрещена правилами/состоянием счёта
├── operations/                                учёт операций
│   ├── Operation                              record-запись: сумма, дата, тип, баланс после операции
│   └── OperationType                          перечисление: DEPOSIT | WITHDRAW | TRANSFER | INTEREST
├── users/
│   └── UserProfile                            профиль владельца и привязанный счёт
└── ui/                                        интерфейс на JavaFX
    ├── BankAccountsApp                        главное окно со списком аккаунтов и меню создания
    ├── CreateAccountStage                     окно регистрации профиля и выбора типа счёта
    ├── AccountManagementPane                  панель операций по счёту и обработки ошибок
    └── StatementStage                         модальное окно выписки за период [from, to]
```

### Типы счетов и операции

`BankAccount` задаёт общий шаблон операций (`deposit`, `withdraw`, `transferTo`) и хранит историю `List<Operation>`. Общие проверки суммы, даты и хронологии выполняются в базовом классе, а специфические правила делегируются абстрактным методам `validateWithdraw` и `validateDeposit`.

| Тип счёта | Правило снятия | Особенности |
|---|---|---|
| `DebitAccount` | `amount <= balance` | Отрицательный баланс запрещён |
| `CreditLimitAccount` | `amount <= balance + creditLimit` | `creditLimit > 0`, баланс может уходить в минус до `-creditLimit` |
| `DepositAccount` | Разрешено начиная с `endDate` | Пополнение после `endDate` запрещено; ставка 20% годовых; закрытие через `closeAccount(date)` |

Поведение `DepositAccount`:

- **Начисление процентов.** Проценты накапливаются при операциях за фактическое число дней между датами по формуле `floorDiv(days * balance * 20, effectiveDate.lengthOfYear() * 100L)` (но не дальше `endDate`) и зачисляются на баланс один раз через `creditInterestIfDeadlineHit(date)` с записью `OperationType.INTEREST`.
- **Досрочное и штатное закрытие.** `closeAccount(date)` переводит вклад в закрытое состояние (`isClosed() == true`), после чего любые операции и повторное закрытие выбрасывают `UnsupportedOperationForAccountExeption`. При закрытии до `endDate` накопленные проценты сгорают (`interest = 0`), при закрытии в `endDate` или позже — предварительно зачисляются.

### Хронология, переводы и выписка

Все операции по счёту должны выполняться в неубывающем порядке дат:

- **Несколько операций в один день** разрешены и записываются в порядке выполнения.
- **Операция «задним числом»** (`date < lastOperationDate`) отклоняется с исключением `NonChronologicalOperationException`, состояние счёта при этом не меняется.
- **Переводы `transferTo`.** Перед изменением балансов проверяются валидность получателя (`!= null`, `!= this`), сумма, хронология на **обоих** счетах, возможность снятия у отправителя и пополнения у получателя. Только после прохождения всех проверок обновляются балансы и в историю обоих счетов добавляется запись `OperationType.TRANSFER`.
- **Выписка за период (`StatementStage`).** Каждая `Operation` хранит итоговый `balanceAfter` — это позволяет точно определять остаток на начало и конец произвольного интервала `[from, to]` даже с учётом входящих и исходящих переводов, не пересчитывая всю историю по знаку суммы.

### Равенство счетов

Счёт — сущность. При создании каждый `BankAccount` получает уникальный `AccountId` (record с положительным `long id`), и `equals`/`hashCode` определяются только классом счёта и его `id`. При пополнениях, снятиях и переводах баланс и история меняются, но сам счёт остаётся тем же объектом, в том числе в `HashSet` и `HashMap`. Два отдельно созданных счёта одного типа с одинаковым балансом — разные счета.

### Исключения

| Исключение | Тип | Когда возникает |
|---|---|---|
| `InsufficientBalanceExeption` | проверяемое (`Exception`) | Сумма снятия или перевода превышает доступный остаток (с учётом лимита для `CreditLimitAccount`) |
| `NonChronologicalOperationException` | проверяемое (`Exception`) | Дата операции раньше даты последней операции по счёту отправителя или получателя |
| `UnsupportedOperationForAccountExeption` | непроверяемое (`RuntimeException`) | Операция недоступна для состояния вклада: снятие до `endDate`, пополнение после `endDate`, операции по закрытому счёту |
| `IllegalArgumentException` | непроверяемое | Отрицательная сумма, перевод на тот же счёт, `creditLimit <= 0`, `AccountId <= 0`, пустые имя/фамилия в `UserProfile` |
| `NullPointerException` | непроверяемое | `null` вместо даты, типа операции, счёта-получателя, `endDate` вклада или счёта в `UserProfile` |

В UI (`AccountManagementPane`) бизнес-исключения и ошибки ввода перехватываются и выводятся в строку статуса. В `ConsoleDemo` отдельно демонстрируется перехват `InsufficientBalanceExeption`, `UnsupportedOperationForAccountExeption` и `NonChronologicalOperationException`.

### Java 21

- `sealed` иерархия `BankAccount` (`permits DebitAccount, DepositAccount, CreditLimitAccount`);
- `record` для `AccountId` и `Operation` с проверкой инвариантов в компактном конструкторе;
- `switch` с сопоставлением с образцом (`pattern matching`) по подклассам `BankAccount` в `BankAccountsApp` и `AccountManagementPane`.

## Тесты

17 сценариев на JUnit 5 в [BankAccountTest.java](src/test/java/volkov/accounts/BankAccountTest.java):

- **Граничные случаи:** снятие всего остатка под `0`, нулевая сумма (`0`), снятие ровно до кредитного лимита (`balance == -creditLimit`), операции на депозитном счёте точно в `endDate`, несколько операций в один день;
- **Проверка исключений (`assertThrows`) и неизменности состояния при ошибке:** `InsufficientBalanceExeption`, `UnsupportedOperationForAccountExeption`, `NonChronologicalOperationException`, `IllegalArgumentException`, `NullPointerException`;
- **Переводы и депозиты:** обновление обоих счетов и поля `balanceAfter`, однократное зачисление процентов в срок, обнуление процентов и блокировка операций после закрытия вклада;
- **Контракт `equals`/`hashCode`:** рефлексивность, неизменность хеш-кода при изменении баланса, сравнение с `null`, строкой, другим типом счёта и другим экземпляром того же класса;
- **Профили:** валидация имени, фамилии и счёта в `UserProfile`.
