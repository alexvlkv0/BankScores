package volkov.ui;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import volkov.accounts.BankAccount;
import volkov.accounts.CreditLimitAccount;
import volkov.accounts.DebitAccount;
import volkov.accounts.DepositAccount;
import volkov.users.UserProfile;

public class BankAccountsApp extends Application {
    private final ObservableList<UserProfile> userProfiles = FXCollections.observableArrayList();
    private CreateAccountStage createAccountStage;
    private Label selectedAccountLabel;

    @Override
    public void start(Stage stage) {
        MenuItem createAccountItem = new MenuItem("Создать аккаунт");
        createAccountItem.setOnAction(event -> openCreateAccountStage(stage));

        Menu accountsMenu = new Menu("Аккаунты");
        accountsMenu.getItems().add(createAccountItem);

        MenuBar menuBar = new MenuBar(accountsMenu);

        Label titleLabel = new Label("Менеджер аккаунтов");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 20));

        Label hintLabel = new Label("Нажмите на аккаунт в списке, чтобы выполнить операции (туду)");

        ListView<UserProfile> accountsListView = new ListView<>(userProfiles);
        accountsListView.setPlaceholder(new Label("Пока нет созданных аккаунтов. Создайте первый через меню «Аккаунты» -> «Создать аккаунт»."));
        accountsListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(UserProfile profile, boolean empty) {
                super.updateItem(profile, empty);
                if (empty || profile == null) {
                    setText(null);
                } else {
                    setText(formatProfile(profile));
                }
            }
        });
        accountsListView.setOnMouseClicked(event -> {
            UserProfile selected = accountsListView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                onAccountClicked(selected);
            }
        });
        VBox.setVgrow(accountsListView, Priority.ALWAYS);

        selectedAccountLabel = new Label("Аккаунт не выбран");

        VBox contentBox = new VBox(12, titleLabel, hintLabel, accountsListView, selectedAccountLabel);
        contentBox.setPadding(new Insets(20));

        BorderPane root = new BorderPane();
        root.setTop(menuBar);
        root.setCenter(contentBox);

        Scene scene = new Scene(root, 800, 600);
        stage.setTitle("BankScores — Менеджер аккаунтов");
        stage.setScene(scene);
        stage.show();
    }

    private void openCreateAccountStage(Stage owner) {
        if (createAccountStage == null) {
            createAccountStage = new CreateAccountStage(userProfiles);
            createAccountStage.initOwner(owner);
        }
        if (!createAccountStage.isShowing()) {
            createAccountStage.show();
        } else {
            createAccountStage.toFront();
        }
    }

    private void onAccountClicked(UserProfile profile) {
        // TODO: открыть экран/окно операций для выбранного аккаунта
        selectedAccountLabel.setText("Выбран аккаунт: " + formatProfile(profile));
    }

    private String formatProfile(UserProfile profile) {
        BankAccount account = profile.getBankAccount();
        return String.format(
                "%s %s — %s | Баланс: %d",
                profile.getFirstName(),
                profile.getLastName(),
                getAccountTypeName(account),
                account.getBalance()
        );
    }

    private String getAccountTypeName(BankAccount account) {
        return switch (account) {
            case DebitAccount a -> "Дебетовый счёт";
            case DepositAccount a -> "Депозитный счёт";
            case CreditLimitAccount a -> "Кредитный счёт";
        };
    }

    public ObservableList<UserProfile> getUserProfiles() {
        return userProfiles;
    }
}
