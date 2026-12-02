package volkov.ui;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import volkov.accounts.BankAccount;
import volkov.accounts.CreditLimitAccount;
import volkov.accounts.DebitAccount;
import volkov.accounts.DepositAccount;
import volkov.users.UserProfile;

import java.time.LocalDate;

/**
 * Окно создания нового профиля пользователя и банковского счёта.
 */
public class CreateAccountStage extends Stage {
    private enum AccountType {
        DEBIT("Дебетовый счёт"),
        DEPOSIT("Депозитный счёт"),
        CREDIT("Кредитный счёт");

        private final String displayName;

        AccountType(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private final ObservableList<UserProfile> userProfiles;

    public CreateAccountStage(ObservableList<UserProfile> userProfiles) {
        this.userProfiles = userProfiles;

        Label titleLabel = new Label("Регистрация аккаунта");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 20));

        TextField firstNameField = new TextField();
        firstNameField.setPromptText("Введите имя");

        TextField lastNameField = new TextField();
        lastNameField.setPromptText("Введите фамилию");

        ComboBox<AccountType> accountTypeBox = new ComboBox<>();
        accountTypeBox.getItems().addAll(AccountType.values());
        accountTypeBox.setValue(AccountType.DEBIT);
        accountTypeBox.setMaxWidth(Double.MAX_VALUE);

        DatePicker depositEndDatePicker = new DatePicker(LocalDate.now().plusYears(1));
        depositEndDatePicker.setMaxWidth(Double.MAX_VALUE);
        VBox depositOptionsBox = createFieldGroup("Дата окончания вклада", depositEndDatePicker);
        setNodeVisible(depositOptionsBox, false);

        TextField creditLimitField = new TextField();
        creditLimitField.setPromptText("Введите кредитный лимит");
        VBox creditOptionsBox = createFieldGroup("Кредитный лимит", creditLimitField);
        setNodeVisible(creditOptionsBox, false);

        accountTypeBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            setNodeVisible(depositOptionsBox, newVal == AccountType.DEPOSIT);
            setNodeVisible(creditOptionsBox, newVal == AccountType.CREDIT);
        });

        Label statusLabel = new Label();
        statusLabel.setWrapText(true);

        Button createButton = new Button("Создать аккаунт");
        createButton.setMaxWidth(Double.MAX_VALUE);
        createButton.setOnAction(event -> handleCreateAccount(
                firstNameField,
                lastNameField,
                accountTypeBox.getValue(),
                depositEndDatePicker.getValue(),
                creditLimitField,
                statusLabel
        ));

        VBox root = new VBox(
                12,
                titleLabel,
                createFieldGroup("Имя", firstNameField),
                createFieldGroup("Фамилия", lastNameField),
                createFieldGroup("Тип аккаунта", accountTypeBox),
                depositOptionsBox,
                creditOptionsBox,
                createButton,
                statusLabel
        );
        root.setAlignment(Pos.TOP_LEFT);
        root.setPadding(new Insets(24));

        setTitle("Создание аккаунта");
        setMinWidth(380);
        setScene(new Scene(root, 420, 440));
    }

    private void handleCreateAccount(
            TextField firstNameField,
            TextField lastNameField,
            AccountType accountType,
            LocalDate depositEndDate,
            TextField creditLimitField,
            Label statusLabel
    ) {
        try {
            BankAccount account = createBankAccount(accountType, depositEndDate, creditLimitField.getText());
            UserProfile profile = new UserProfile(firstNameField.getText(), lastNameField.getText(), account);
            userProfiles.add(profile);

            firstNameField.clear();
            lastNameField.clear();
            creditLimitField.clear();

            statusLabel.setTextFill(Color.DARKGREEN);
            statusLabel.setText(String.format(
                    "Аккаунт создан: %s %s (%s), баланс: %d",
                    profile.getFirstName(),
                    profile.getLastName(),
                    accountType,
                    profile.getBankAccount().getBalance()
            ));
        } catch (IllegalArgumentException ex) {
            statusLabel.setTextFill(Color.CRIMSON);
            statusLabel.setText(ex.getMessage());
        }
    }

    private BankAccount createBankAccount(AccountType accountType, LocalDate depositEndDate, String creditLimitText) {
        if (accountType == null) {
            throw new IllegalArgumentException("Выберите тип аккаунта");
        }
        return switch (accountType) {
            case DEBIT -> new DebitAccount();
            case DEPOSIT -> {
                if (depositEndDate == null) {
                    throw new IllegalArgumentException("Укажите дату окончания вклада");
                }
                yield new DepositAccount(depositEndDate);
            }
            case CREDIT -> {
                long limit = parseCreditLimit(creditLimitText);
                yield new CreditLimitAccount(limit);
            }
        };
    }

    private long parseCreditLimit(String creditLimitText) {
        if (creditLimitText == null || creditLimitText.isBlank()) {
            throw new IllegalArgumentException("Укажите кредитный лимит");
        }
        try {
            return Long.parseLong(creditLimitText.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Кредитный лимит должен быть целым числом");
        }
    }

    private VBox createFieldGroup(String labelText, Node input) {
        return new VBox(4, new Label(labelText), input);
    }

    private void setNodeVisible(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }
}
