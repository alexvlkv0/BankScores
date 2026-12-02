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

import java.time.LocalDate;
import java.util.Random;

/**
 * Главное окно JavaFX-приложения для просмотра списка счетов и перехода к управлению ими.
 */
public class BankAccountsApp extends Application {
    private final ObservableList<UserProfile> userProfiles = FXCollections.observableArrayList();
    private final Random random = new Random();
    private CreateAccountStage createAccountStage;
    private BorderPane root;
    private VBox accountsListBox;
    private ListView<UserProfile> accountsListView;

    @Override
    public void start(Stage stage) {
        MenuItem createAccountItem = new MenuItem("Создать аккаунт");
        createAccountItem.setOnAction(event -> openCreateAccountStage(stage));

        MenuItem createRandomAccountItem = new MenuItem("Создать случайный аккаунт");
        createRandomAccountItem.setOnAction(event -> createRandomAccount());

        Menu accountsMenu = new Menu("Аккаунты");
        accountsMenu.getItems().addAll(createAccountItem, createRandomAccountItem);

        MenuBar menuBar = new MenuBar(accountsMenu);

        Label titleLabel = new Label("Менеджер аккаунтов");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 20));

        Label hintLabel = new Label("Нажмите на аккаунт в списке, чтобы перейти к управлению");

        accountsListView = new ListView<>(userProfiles);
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

        accountsListBox = new VBox(12, titleLabel, hintLabel, accountsListView);
        accountsListBox.setPadding(new Insets(20));

        root = new BorderPane();
        root.setTop(menuBar);
        root.setCenter(accountsListBox);

        Scene scene = new Scene(root, 800, 600);
        stage.setTitle("Менеджер аккаунтов");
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
        AccountManagementPane managementPane = new AccountManagementPane(
                profile,
                getUserProfiles(),
                accountsListView::refresh,
                () -> {
                    accountsListView.refresh();
                    root.setCenter(accountsListBox);
                }
        );
        root.setCenter(managementPane);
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

    private void createRandomAccount() {
        String[] firstNames = {"Иван", "Алексей", "Дмитрий", "Сергей", "Максим", "Никита"};
        String[] lastNames = {"Иванов", "Петров", "Сидоров", "Волков", "Смирнов", "Кузнецов"};

        String firstName = firstNames[random.nextInt(firstNames.length)];
        String lastName = lastNames[random.nextInt(lastNames.length)];

        BankAccount account = switch (random.nextInt(3)) {
            case 0 -> new DebitAccount();
            case 1 -> new DepositAccount(LocalDate.now().plusMonths(random.nextInt(1, 25)));
            default -> new CreditLimitAccount(random.nextInt(1, 21) * 5000L);
        };

        userProfiles.add(new UserProfile(firstName, lastName, account));
    }

    public ObservableList<UserProfile> getUserProfiles() {
        return userProfiles;
    }
}
