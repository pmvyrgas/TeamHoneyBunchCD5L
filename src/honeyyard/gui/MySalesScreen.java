package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import java.util.ArrayList;
import java.time.format.DateTimeFormatter;
import honeyyard.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class MySalesScreen {

    // my sales
    public static VBox createContent(Clerk clerk, TransactionRecords records, Inventory inventory, CashWallet wallet) {
        // cream background
        VBox content = new VBox(18);
        content.setPadding(new Insets(30, 40, 30, 40));
        content.setStyle("-fx-background-color: " + CREAM + ";");

        // title and subtitle
        Label title = createLabel("My Sales",40, DARK_BROWN, true);
        Label subtitle = createLabel("View and manage your transactions.", 14, BROWN, false);
        VBox heading = new VBox(4);
        heading.getChildren().addAll(title, subtitle);

        // white search field with brown border
        TextField searchField = new TextField();
        searchField.setPromptText("Search ID, customer, or date");
        searchField.setPrefWidth(300);
        searchField.setPrefHeight(36);
        searchField.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 20;" +
            "-fx-border-color: " + BROWN + ";" +
            "-fx-border-radius: 20;" +
            "-fx-padding: 8 15;" +
            "-fx-font-family: '" + FONT + "';"
        );

        // yellow status dropdown
        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All", "Completed", "Voided");
        statusFilter.setValue("All");
        statusFilter.setPrefHeight(36);
        statusFilter.setStyle(
            "-fx-background-color: " + YELLOW + ";" +
            "-fx-background-radius: 20;" +
            "-fx-font-family: '" + FONT + "';"
        );

        // search field and status filter
        HBox filters = new HBox(10, searchField, statusFilter);
        filters.setAlignment(Pos.CENTER_LEFT);

        // white sales list
        VBox salesList = new VBox(0);
        salesList.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 18;"
        );

        // scrollable sales list
        ScrollPane scroll = new ScrollPane(salesList);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-background: " + WHITE + ";" +
            "-fx-border-color: transparent;"
        );
        VBox.setVgrow(scroll, Priority.ALWAYS);

        // sales list refresh
        Runnable refresh = () -> displaySales(
            salesList, clerk, records, inventory, wallet,
            searchField, statusFilter
        );

        // search and filter actions
        searchField.textProperty().addListener((obs, oldValue, newValue) -> refresh.run());
        statusFilter.setOnAction(e -> refresh.run());

        content.getChildren().addAll(heading, filters, createTableHeader(), scroll);
        refresh.run();
        return content;
    }

    // table header
    private static HBox createTableHeader() {
        // rounded brown header with white text
        HBox header = new HBox(12);
        header.setPadding(new Insets(12, 15, 12, 15));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle(
            "-fx-background-color: " + BROWN + ";" +
            "-fx-background-radius: 12;"
        );

        // column names and widths
        header.getChildren().addAll(
            createColumn("Date and Time", 180, "white", true),
            createColumn("Customer", 160, "white", true),
            createColumn("Items", 70, "white", true),
            createColumn("Total Amount", 140, "white", true),
            createColumn("Status", 110, "white", true),
            createColumn("Action", 120, "white", true)
        );
        return header;
    }

    // display sales
    private static void displaySales(VBox salesList, Clerk clerk, TransactionRecords records, Inventory inventory, CashWallet wallet, TextField searchField, ComboBox<String> statusFilter) {
        salesList.getChildren().clear();

        // transactions of the logged-in clerk
        ArrayList<Transaction> sales = new ArrayList<>(
            records.getTransactionByClerk(clerk.getUsername())
        );

        // newest transactions first
        sales.sort((a, b) -> b.getTransactionDate().compareTo(a.getTransactionDate()));

        // current search keyword and status
        String keyword = searchField.getText().trim().toLowerCase();
        String status = statusFilter.getValue();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM d, yyyy");

        // sales list refresh after viewing a receipt
        Runnable refresh = () -> displaySales(
            salesList, clerk, records, inventory, wallet,
            searchField, statusFilter
        );

        // transactions matching the search keyword and status
        for (Transaction transaction : sales) {
            String date = transaction.getTransactionDate().format(formatter);

            boolean matchesSearch = transaction.getTransactionId().toLowerCase().contains(keyword) ||
                transaction.getCustomerName().toLowerCase().contains(keyword) ||
                date.toLowerCase().contains(keyword);

            boolean matchesStatus = status.equals("All") ||
                transaction.getStatus().equalsIgnoreCase(status);

            if (matchesSearch && matchesStatus) {
                salesList.getChildren().addAll(
                    createSaleRow(transaction, clerk, records, inventory, wallet, refresh),
                    createDivider()
                );
            }
        }

        // empty sales message
        if (salesList.getChildren().isEmpty()) {
            Label empty = createLabel("No transactions found.", 14, BROWN, false);
            VBox emptyBox = new VBox(empty);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setPadding(new Insets(50));
            salesList.getChildren().add(emptyBox);
        }
    }

    // transaction row
    private static HBox createSaleRow(Transaction transaction, Clerk clerk, TransactionRecords records, Inventory inventory, CashWallet wallet, Runnable refresh) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(15));

        // transaction date and time
        String date = transaction.getTransactionDate().format(
            DateTimeFormatter.ofPattern("MMM d, yyyy")
        );
        String time = transaction.getTransactionDate().format(
            DateTimeFormatter.ofPattern("h:mm a")
        );

        // date in bold text, time below in smaller text
        VBox dateBox = new VBox(3);
        dateBox.setPrefWidth(180);
        dateBox.setMinWidth(180);
        dateBox.getChildren().addAll(
            createLabel(date, 13, DARK_BROWN, true),
            createLabel(time, 11, BROWN, false)
        );

        // total quantity of items purchased
        int itemCount = 0;
        for (TransactionItem item : transaction.getItems()) {
            itemCount += item.getQuantity();
        }
        Label items = createColumn(String.valueOf(itemCount), 70, DARK_BROWN, false);

        // customer name
        Label customer = createColumn(transaction.getCustomerName(), 160, DARK_BROWN, false);

        // total amount in bold brown text
        Label amount = createColumn(formatMoney(transaction.getTotalAmount()), 140, DARK_BROWN, true);

        // transaction status badge
        Label status = StatusBadge.create(transaction.getStatus());
        StackPane statusBox = new StackPane(status);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        statusBox.setPrefWidth(110);
        statusBox.setMinWidth(110);

        // yellow view receipt button
        Button receiptButton = ButtonStyle.createReceiptButton();
        receiptButton.setPrefWidth(120);

        // receipt window and sales list refresh
        receiptButton.setOnAction(e -> {
            ReceiptWindow.show(row.getScene().getWindow(), clerk, transaction, inventory, records, wallet);
            refresh.run();
        });

        row.getChildren().addAll(dateBox, customer, items, amount, statusBox, receiptButton);
        return row;
    }

    // label style, also used in the manager sales and cash flow screens
    static Label createLabel(String text, int size, String color, boolean bold) {
        Label label = new Label(text);
        if (bold) {
            label.setFont(Font.font(FONT, FontWeight.BOLD, size));
        } else {
            label.setFont(Font.font(FONT, size));
        }
        label.setTextFill(Color.web(color));
        return label;
    }

    // table column, also used in the manager sales and cash flow screens
    static Label createColumn(String text, double width, String color, boolean bold) {
        Label label = createLabel(text, 13, color, bold);
        label.setPrefWidth(width);
        label.setMinWidth(width);
        return label;
    }

    // thin brown divider, also used in the manager sales and cash flow screens
    static Region createDivider() {
        Region line = new Region();
        line.setPrefHeight(1);
        line.setMinHeight(1);
        line.setStyle("-fx-background-color: #DCCBAF;");
        return line;
    }

    // money format, also used in the manager sales and cash flow screens
    static String formatMoney(double amount) {
        return String.format("PHP %,.2f", amount);
    }
}
