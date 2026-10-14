package volkov.ui;

import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import volkov.accounts.BankAccount;
import volkov.accounts.CreditLimitAccount;
import volkov.accounts.DebitAccount;
import volkov.accounts.DepositAccount;
import volkov.accounts.exeptions.InsufficientBalanceExeption;
import volkov.accounts.exeptions.UnsupportedOperationForAccountExeption;
import volkov.users.UserProfile;

import java.time.LocalDate;

/**
 * Панель управления выбранным аккаунтом, встраиваемая в основное окно.
 */
public class AccountManagementPane extends VBox {
    private final UserProfile userProfile;
    private final Runnable onAccountUpdated;

    private final Label balanceValueLabel;
    private final TextField amountField;
    private final DatePicker operationDatePicker;
    private final ComboBox<UserProfile> recipientComboBox;
    private final Label statusLabel;

    public AccountManagementPane(
            UserProfile userProfile,
            ObservableList<UserProfile> allProfiles,
            Runnable onAccountUpdated,
            Runnable onBack
    ) {
        this.userProfile = userProfile;
        this.onAccountUpdated = onAccountUpdated;

        Button backButton = new Button("← Назад к списку");
        backButton.setOnAction(event -> onBack.run());

        Label titleLabel = new Label("Управление аккаунтом");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 20));

        BankAccount account = userProfile.getBankAccount();

        Label ownerLabel = new Label("Владелец: " + userProfile.getFirstName() + " " + userProfile.getLastName());
        ownerLabel.setFont(Font.font("System", FontWeight.BOLD, 14));

        Label firstNameLabel = new Label("Имя: " + userProfile.getFirstName());
        Label lastNameLabel = new Label("Фамилия: " + userProfile.getLastName());
        Label accountTypeLabel = new Label("Тип счёта: " + getAccountTypeName(account));
        balanceValueLabel = new Label();
        refreshBalanceLabel();

        VBox infoBox = new VBox(6, ownerLabel, firstNameLabel, lastNameLabel, accountTypeLabel, balanceValueLabel);
        addAccountSpecificInfo(infoBox, account);

        Label operationsTitleLabel = new Label("Операции со счётом");
        operationsTitleLabel.setFont(Font.font("System", FontWeight.BOLD, 16));

        amountField = new TextField();
        amountField.setPromptText("Введите сумму");
        amountField.setMaxWidth(240);

        operationDatePicker = new DatePicker(LocalDate.now());
        operationDatePicker.setMaxWidth(240);

        FilteredList<UserProfile> recipientProfiles = new FilteredList<>(allProfiles, profile -> profile != userProfile);
        recipientComboBox = new ComboBox<>(recipientProfiles);
        recipientComboBox.setPromptText("Выберите получателя");
        recipientComboBox.setMaxWidth(360);
        recipientComboBox.setCellFactory(list -> createProfileCell());
        recipientComboBox.setButtonCell(createProfileCell());

        VBox inputsBox = new VBox(
                8,
                new VBox(4, new Label("Сумма"), amountField),
                new VBox(4, new Label("Дата операции"), operationDatePicker),
                new VBox(4, new Label("Получатель (для перевода)"), recipientComboBox)
        );

        Button depositButton = new Button("Пополнить");
        depositButton.setOnAction(event -> handleDeposit());

        Button withdrawButton = new Button("Снять");
        withdrawButton.setOnAction(event -> handleWithdraw());

        Button transferButton = new Button("Перевести");
        transferButton.setOnAction(event -> handleTransfer());

        Button statementButton = new Button("Выписка по операциям");
        statementButton.setOnAction(event -> handleStatementPlaceholder());

        HBox actionsRow = new HBox(10, depositButton, withdrawButton, transferButton);
        HBox extraActionsRow = new HBox(10, statementButton);

        statusLabel = new Label();
        statusLabel.setWrapText(true);

        setSpacing(14);
        setPadding(new Insets(20));
        getChildren().addAll(
                backButton,
                titleLabel,
                infoBox,
                new Separator(),
                operationsTitleLabel,
                inputsBox,
                actionsRow,
                extraActionsRow,
                statusLabel
        );
    }

    private void addAccountSpecificInfo(VBox infoBox, BankAccount account) {
        switch (account) {
            case DebitAccount a -> { }
            case DepositAccount depositAccount ->
                    infoBox.getChildren().add(new Label("Дата окончания вклада: " + depositAccount.getEndDate()));
            case CreditLimitAccount creditAccount ->
                    infoBox.getChildren().add(new Label("Кредитный лимит: " + creditAccount.getCreditLimit()));
        }
    }

    private void handleDeposit() {
        try {
            long amount = parseAmount();
            LocalDate date = requireDate();
            userProfile.getBankAccount().deposit(amount, date);
            refreshAfterOperation("Счёт пополнен на " + amount);
        } catch (IllegalArgumentException | UnsupportedOperationForAccountExeption ex) {
            showError(ex.getMessage());
        }
    }

    private void handleWithdraw() {
        try {
            long amount = parseAmount();
            LocalDate date = requireDate();
            userProfile.getBankAccount().withdraw(amount, date);
            refreshAfterOperation("Со счёта снято " + amount);
        } catch (InsufficientBalanceExeption | UnsupportedOperationForAccountExeption | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleTransfer() {
        try {
            if (recipientComboBox.getItems().isEmpty()) {
                throw new IllegalArgumentException("Нет других аккаунтов для перевода");
            }
            UserProfile recipientProfile = recipientComboBox.getValue();
            if (recipientProfile == null) {
                throw new IllegalArgumentException("Выберите получателя для перевода");
            }
            long amount = parseAmount();
            if (amount < 0) {
                throw new IllegalArgumentException("Сумма не может быть отрицательной");
            }
            LocalDate date = requireDate();

            userProfile.getBankAccount().transferTo(recipientProfile.getBankAccount(), amount, date);
            recipientComboBox.setValue(null);
            recipientComboBox.setValue(recipientProfile);
            refreshAfterOperation(String.format(
                    "Переведено %d -> %s %s",
                    amount,
                    recipientProfile.getFirstName(),
                    recipientProfile.getLastName()
            ));
        } catch (InsufficientBalanceExeption | UnsupportedOperationForAccountExeption | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private ListCell<UserProfile> createProfileCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(UserProfile profile, boolean empty) {
                super.updateItem(profile, empty);
                if (empty || profile == null) {
                    setText(null);
                } else {
                    BankAccount account = profile.getBankAccount();
                    setText(String.format(
                            "%s %s — %s (Баланс: %d)",
                            profile.getFirstName(),
                            profile.getLastName(),
                            getAccountTypeName(account),
                            account.getBalance()
                    ));
                }
            }
        };
    }

    private void handleStatementPlaceholder() {
        // TODO: отдельное окно с прокручиваемым списком операций
        statusLabel.setTextFill(Color.DIMGRAY);
        statusLabel.setText("Выписка по операциям: отдельное окно истории операций будет добавлено позже.");
    }

    private void refreshAfterOperation(String message) {
        refreshBalanceLabel();
        amountField.clear();
        if (onAccountUpdated != null) {
            onAccountUpdated.run();
        }
        statusLabel.setTextFill(Color.DARKGREEN);
        statusLabel.setText(message);
    }

    private void refreshBalanceLabel() {
        balanceValueLabel.setText("Баланс: " + userProfile.getBankAccount().getBalance());
    }

    private long parseAmount() {
        String text = amountField.getText();
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Введите сумму операции");
        }
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Сумма должна быть целым числом");
        }
    }

    private LocalDate requireDate() {
        LocalDate date = operationDatePicker.getValue();
        if (date == null) {
            throw new IllegalArgumentException("Укажите дату операции");
        }
        return date;
    }

    private void showError(String message) {
        statusLabel.setTextFill(Color.CRIMSON);
        statusLabel.setText(message);
    }

    private String getAccountTypeName(BankAccount account) {
        return switch (account) {
            case DebitAccount ignored -> "Дебетовый счёт";
            case DepositAccount ignored -> "Депозитный счёт";
            case CreditLimitAccount ignored -> "Кредитный счёт";
        };
    }
}
