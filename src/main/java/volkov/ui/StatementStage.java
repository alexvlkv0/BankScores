package volkov.ui;

import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import volkov.accounts.BankAccount;
import volkov.operations.Operation;
import volkov.operations.OperationType;

import java.time.LocalDate;
import java.util.List;

/**
 * Модальное окно выписки по операциям счёта с остатками на начало и конец выбранного периода.
 */
public class StatementStage extends Stage {
    private final BankAccount account;
    private final DatePicker fromPicker;
    private final DatePicker toPicker;
    private final Label openingLabel = new Label();
    private final Label closingLabel = new Label();
    private final TableView<Operation> table = new TableView<>();

    public StatementStage(BankAccount account, Window owner) {
        this.account = account;
        initOwner(owner);
        initModality(Modality.WINDOW_MODAL);

        List<Operation> ops = account.getOperations();
        fromPicker = new DatePicker(ops.isEmpty() ? LocalDate.now().minusMonths(1) : ops.getFirst().date());
        toPicker = new DatePicker(ops.isEmpty() ? LocalDate.now() : ops.getLast().date());

        Button showButton = new Button("Показать");
        showButton.setOnAction(e -> refresh());

        TableColumn<Operation, LocalDate> dateCol = new TableColumn<>("Дата");
        dateCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().date()));

        TableColumn<Operation, OperationType> typeCol = new TableColumn<>("Тип");
        typeCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().type()));

        TableColumn<Operation, Long> amountCol = new TableColumn<>("Сумма");
        amountCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().amount()));

        table.getColumns().setAll(List.of(dateCol, typeCol, amountCol));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);

        HBox periodBox = new HBox(8, new Label("С:"), fromPicker, new Label("По:"), toPicker, showButton);
        HBox balancesBox = new HBox(20, openingLabel, closingLabel);
        VBox root = new VBox(10, periodBox, balancesBox, table);
        root.setPadding(new Insets(15));

        setTitle("Выписка по операциям");
        setScene(new Scene(root, 550, 400));
        refresh();
    }

    private void refresh() {
        LocalDate from = fromPicker.getValue();
        LocalDate to = toPicker.getValue();
        if (from == null || to == null) {
            return;
        }

        long opening = 0;
        long closing = 0;
        for (Operation op : account.getOperations()) {
            if (op.date().isBefore(from)) {
                opening = op.balanceAfter();
            }
            if (!op.date().isAfter(to)) {
                closing = op.balanceAfter();
            }
        }

        List<Operation> filtered = account.getOperations().stream()
                .filter(op -> !op.date().isBefore(from) && !op.date().isAfter(to))
                .toList();

        openingLabel.setText("Остаток на начало: " + opening);
        closingLabel.setText("Остаток на конец: " + closing);
        table.setItems(FXCollections.observableArrayList(filtered));
    }
}
