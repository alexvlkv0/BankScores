# Банковские счета

Первая аттестация по ООП: проект на Java 21 и JavaFX: модель банковских счетов (`DebitAccount`, `DepositAccount`, `CreditLimitAccount`), профили пользователей, история операций с проверкой хронологии, выписка за период и графический интерфейс.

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

`BankAccount` задаёт общий шаблон операций (`deposit`, `withdraw`, `transferTo`) и хранит историю `List<Operation>`. Базовый класс проверяет сумму, дату и хронологию, а конкретные правила снятия и пополнения проверяют подклассы в методах `validateWithdraw` и `validateDeposit`.

| Тип счёта | Правило снятия | Особенности |
|---|---|---|
| `DebitAccount` | `amount <= balance` | Отрицательный баланс запрещён |
| `CreditLimitAccount` | `amount <= balance + creditLimit` | `creditLimit > 0`, баланс уходит в минус до `-creditLimit` |
| `DepositAccount` | начиная с `endDate` | Пополнение после `endDate` запрещено, ставка 20% годовых, закрытие через `closeAccount(date)` |

Поведение `DepositAccount`:

- Проценты накапливаются при операциях за фактическое число дней между датами по формуле `floorDiv(days * balance * 20, effectiveDate.lengthOfYear() * 100L)` до даты `endDate` включительно. Они зачисляются на баланс один раз через `creditInterestIfDeadlineHit(date)` с записью `OperationType.INTEREST`.
- `closeAccount(date)` закрывает вклад (`isClosed() == true`), после чего любые операции и повторное закрытие бросают `UnsupportedOperationForAccountExeption`. При закрытии до `endDate` накопленные проценты обнуляются (`interest = 0`), а начиная с `endDate` предварительно зачисляются.

### Хронология, переводы и выписка

Операции по счёту должны идти в неубывающем порядке дат:

- в один день можно провести несколько операций, они записываются в порядке вызова;
- операция с датой раньше последней (`date < lastOperationDate`) бросает `NonChronologicalOperationException` и не меняет состояние счёта;
- `transferTo` сначала проверяет получателя (`!= null`, `!= this`), сумму, хронологию на обоих счетах и допустимость снятия и пополнения, и только потом меняет балансы и добавляет `OperationType.TRANSFER` в историю обоих счетов;
- каждая `Operation` хранит баланс после операции (`balanceAfter`), поэтому `StatementStage` вычисляет остаток на начало и конец периода `[from, to]` точно, включая входящие и исходящие переводы.

### Равенство счетов

Каждый `BankAccount` при создании получает уникальный `AccountId` (record с положительным `long id`), и его `equals`/`hashCode` зависят только от класса счёта и `id`. Баланс и история операций могут меняться, но в `HashSet` и `HashMap` счёт остаётся тем же объектом. Два отдельно созданных счёта одного типа с одинаковым балансом не равны друг другу.

### Исключения

| Исключение | Тип | Когда возникает |
|---|---|---|
| `InsufficientBalanceExeption` | проверяемое (`Exception`) | Сумма снятия или перевода превышает доступный остаток (с учётом лимита для `CreditLimitAccount`) |
| `NonChronologicalOperationException` | проверяемое (`Exception`) | Дата операции раньше последней операции по счёту отправителя или получателя |
| `UnsupportedOperationForAccountExeption` | непроверяемое (`RuntimeException`) | Снятие со вклада до `endDate`, пополнение после `endDate`, операции по закрытому счёту |
| `IllegalArgumentException` | непроверяемое | Отрицательная сумма, перевод на тот же счёт, `creditLimit <= 0`, `AccountId <= 0`, пустые имя или фамилия в `UserProfile` |
| `NullPointerException` | непроверяемое | `null` вместо даты, типа операции, счёта-получателя, `endDate` вклада или счёта в `UserProfile` |

`AccountManagementPane` перехватывает бизнес-исключения и ошибки ввода и выводит сообщение в строку статуса. `ConsoleDemo` перехватывает `InsufficientBalanceExeption`, `UnsupportedOperationForAccountExeption` и `NonChronologicalOperationException` и печатает их в консоль.

### Java 21

- `sealed` иерархия `BankAccount` (`permits DebitAccount, DepositAccount, CreditLimitAccount`);
- `record` для `AccountId` и `Operation` с проверкой инвариантов в компактном конструкторе;
- `switch` с сопоставлением с образцом по подклассам `BankAccount` в `BankAccountsApp` и `AccountManagementPane`.

## Тесты

17 сценариев на JUnit 5 в [BankAccountTest.java](src/test/java/volkov/accounts/BankAccountTest.java):

- граничные случаи: снятие всего остатка под `0`, нулевая сумма (`0`), снятие ровно до кредитного лимита (`balance == -creditLimit`), операции на вкладе точно в `endDate`, несколько операций в один день;
- выброс исключений (`assertThrows`) и сохранность состояния при ошибке: `InsufficientBalanceExeption`, `UnsupportedOperationForAccountExeption`, `NonChronologicalOperationException`, `IllegalArgumentException`, `NullPointerException`;
- переводы и вклады: обновление обоих счетов и поля `balanceAfter`, однократное зачисление процентов в срок, обнуление процентов и запрет операций после закрытия вклада;
- контракт `equals`/`hashCode`: рефлексивность, неизменность хеш-кода при изменении баланса, сравнение с `null`, строкой, другим типом счёта и другим счётом того же класса;
- валидация имени, фамилии и счёта в `UserProfile`.
