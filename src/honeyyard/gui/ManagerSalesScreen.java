package honeyyard.gui;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import honeyyard.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.stage.Window;

// manager sales screen with filters, receipt preview, and voiding
public class ManagerSalesScreen {
	// colors and font
    private static final String YELLOW = "#F5CF42";
    private static final String ORANGE = "#FBB827";
    private static final String BROWN = "#956939";
    private static final String DARK_BROWN = "#604322";
    private static final String CREAM = "#FCF6E8";
    private static final String WHITE = "#F9F7F0";
    private static final String FONT = "Helvetica";
    
    public static VBox createContent(Manager manager, TransactionRecords records, Inventory inventory, CashWallet wallet, ArrayList<User> users) {
    	VBox content = new VBox(18);
    	content.setPadding(new Insets(30, 40, 30, 40));
    	
    	// title and subtitle
    	Label title = MySalesScreen.createLabel("Sales", 40, DARK_BROWN, true);
        Label subtitle = MySalesScreen.createLabel("Monitor store-wide transactions, receipts, and voids.", 14, BROWN, false);
        VBox heading = new VBox(4, title, subtitle);
    
        // summary cards: completed sales, voided transactions, refunded amount
        HBox summaryRow = new HBox(16);
        
        // search field for transaction ID
        TextField searchField = createSearchField("Search transaction ID or customer");
        
        // clerk filter dropdown
        ComboBox<String> clerkFilter = new ComboBox<>();
        clerkFilter.getItems().add("All Clerks");
        Set<String> clerkNames = new LinkedHashSet<>();
        
        // clerk usernames from registered accounts
        if (users != null) {
            for (User u : users) {
                if (u instanceof Clerk) {
                    clerkNames.add(u.getUsername());
                }
            }
        }
        
        // clerk usernames found in past transactions
        for (Transaction t : records.getRecords()) {
            if (t.getClerkUsername() != null && !t.getClerkUsername().isEmpty()) {
                clerkNames.add(t.getClerkUsername());
            }
        }
        
        clerkFilter.getItems().addAll(clerkNames);
        clerkFilter.setValue("All Clerks");
        styleFilter(clerkFilter);
        
        // date picker for filtering by date
        DatePicker dateFilter = new DatePicker();
        dateFilter.setPromptText("Filter by date");
        dateFilter.setPrefWidth(170);
        styleDatePicker(dateFilter);
        
        // small clear date link under the date picker, shown only when a date is picked
        Button clearDateBtn = createClearDateLink();
        VBox dateBox = new VBox(dateFilter, clearDateBtn);
        
        // yellow status filter dropdown
        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All", "Completed", "Voided");
        statusFilter.setValue("All");
        styleFilter(statusFilter);
        
        // filter bar
        HBox filters = new HBox(10, searchField, clerkFilter, dateBox, statusFilter);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.setPadding(new Insets(0, 0, 6, 0));
        
        // sales table on the left and full receipt on the right
        HBox splitPane = new HBox(20);
        VBox.setVgrow(splitPane, Priority.ALWAYS);

        // left side, table header and scrollable transaction rows
        VBox leftPane = new VBox(10);
        HBox.setHgrow(leftPane, Priority.ALWAYS);

        VBox salesList = new VBox(0);
        salesList.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 18;"
        );
        
        ScrollPane listScroll = new ScrollPane(salesList);
        listScroll.setFitToWidth(true);
        listScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        listScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        listScroll.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-background: " + WHITE + ";" +
            "-fx-border-color: transparent;"
        );
        VBox.setVgrow(listScroll, Priority.ALWAYS);
        
        leftPane.getChildren().addAll(createTableHeader(), listScroll);

        // right side, receipt of the selected transaction
        VBox receiptPanel = new VBox(12);
        receiptPanel.setPrefWidth(360);
        receiptPanel.setMinWidth(340);
        receiptPanel.setMaxWidth(380);
        receiptPanel.setPadding(new Insets(18));
        receiptPanel.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 18;" +
            "-fx-border-color: #DCCBAF;" +
            "-fx-border-radius: 18;"
        );
        
        // selected transaction, kept across refreshes
        final Transaction[] selectedTransaction = new Transaction[1];

        // refresh for the summary cards, sales list, and receipt
        final Runnable[] refreshHolder = new Runnable[1];
        refreshHolder[0] = () -> {
            updateSummaryCards(summaryRow, records);
            displaySales(
                salesList, receiptPanel, selectedTransaction,
                manager, records, inventory, wallet,
                searchField, clerkFilter, dateFilter, statusFilter,
                refreshHolder[0]
            );
            renderReceiptPanel(
                receiptPanel, selectedTransaction[0],
                manager, records, inventory, wallet, refreshHolder[0]
            );
        };
        // live filtering whenever an input changes
        searchField.textProperty().addListener((obs, oldVal, newVal) -> refreshHolder[0].run());
        clerkFilter.setOnAction(e -> refreshHolder[0].run());
        statusFilter.setOnAction(e -> refreshHolder[0].run());

        // clear date button shown only when a date is picked
        dateFilter.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasDate = newVal != null;
            clearDateBtn.setVisible(hasDate);

            // unmanaged nodes are not sized by the layout, so the link sizes itself to fit its text
            clearDateBtn.autosize();
            refreshHolder[0].run();
        });
        clearDateBtn.setOnAction(e -> dateFilter.setValue(null));

        splitPane.getChildren().addAll(leftPane, receiptPanel);
        content.getChildren().addAll(heading, summaryRow, filters, splitPane);

        // all transactions on first load
        refreshHolder[0].run();
        return content;
    }
    
    // store-wide completed sales, voided count, and refunded total
    private static void updateSummaryCards(HBox summaryRow, TransactionRecords records) {
        summaryRow.getChildren().clear();

        double completedSalesTotal = 0.0;
        int completedCount = 0;
        int voidedCount = 0;
        double refundedTotal = 0.0;

        // totals across all transactions
        for (Transaction t : records.getRecords()) {
            if (Transaction.COMPLETED.equals(t.getStatus())) {
                completedSalesTotal += t.getTotalAmount();
                completedCount++;
            } else if (t.isVoided()) {
                voidedCount++;
                refundedTotal += t.getTotalAmount();
            }
        }

        // completed sales summary card
        VBox completedCard = createSummaryCard(
            "Completed Sales",
            MySalesScreen.formatMoney(completedSalesTotal),
            completedCount + " completed transactions",
            YELLOW
        );

        // voided transactions summary card, singular or plural note
        String voidedNote;

        if (voidedCount == 1) {
            voidedNote = "1 transaction voided";
        } else {
            voidedNote = voidedCount + " transactions voided";
        }

        VBox voidedCard = createSummaryCard(
            "Voided Transactions",
            String.valueOf(voidedCount),
            voidedNote,
            ORANGE
        );

        // refunded amounts summary card
        VBox refundedCard = createSummaryCard(
            "Refunded Amounts",
            MySalesScreen.formatMoney(refundedTotal),
            "Total refunded from voids",
            WHITE
        );
        styleBorderedCard(refundedCard);

        HBox.setHgrow(completedCard, Priority.ALWAYS);
        HBox.setHgrow(voidedCard, Priority.ALWAYS);
        HBox.setHgrow(refundedCard, Priority.ALWAYS);

        summaryRow.getChildren().addAll(completedCard, voidedCard, refundedCard);
    }
    
    // summary card, also used in the cash flow screen
    static VBox createSummaryCard(String heading, String bigValue, String subtext, String bgColor) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(16, 20, 16, 20));
        card.setStyle(
            "-fx-background-color: " + bgColor + ";" +
            "-fx-background-radius: 16;"
        );

        Label titleLabel = MySalesScreen.createLabel(heading, 13, DARK_BROWN, true);
        Label valueLabel = MySalesScreen.createLabel(bigValue, 22, DARK_BROWN, true);
        Label noteLabel = MySalesScreen.createLabel(subtext, 11, BROWN, false);
        noteLabel.setFont(Font.font(FONT, FontPosture.ITALIC, 11));

        card.getChildren().addAll(titleLabel, valueLabel, noteLabel);
        return card;
    }
    
    // rounded brown table header
    private static HBox createTableHeader() {
        HBox header = new HBox(12);
        header.setPadding(new Insets(12, 15, 12, 15));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle(
            "-fx-background-color: " + BROWN + ";" +
            "-fx-background-radius: 12;"
        );

        header.getChildren().addAll(
            MySalesScreen.createColumn("Date and Time", 150, "white", true),
            MySalesScreen.createColumn("Clerk", 90, "white", true),
            MySalesScreen.createColumn("Customer", 110, "white", true),
            MySalesScreen.createColumn("Items", 50, "white", true),
            MySalesScreen.createColumn("Total Amount", 130, "white", true),
            MySalesScreen.createColumn("Status", 105, "white", true)
        );
        return header;
    }
    
    // store-wide transactions matching the filters
    private static void displaySales(VBox salesList, VBox receiptPanel,
            Transaction[] selectedTransaction, Manager manager,
            TransactionRecords records, Inventory inventory, CashWallet wallet,
            TextField searchField, ComboBox<String> clerkFilter,
            DatePicker dateFilter, ComboBox<String> statusFilter, Runnable refresh) {

        salesList.getChildren().clear();

        // all transactions, newest first
        ArrayList<Transaction> sales = new ArrayList<>(records.getRecords());
        sales.sort((a, b) -> b.getTransactionDate().compareTo(a.getTransactionDate()));

        // current filter values
        String keyword = searchField.getText().trim().toLowerCase();
        String selectedClerk = clerkFilter.getValue();
        LocalDate selectedDate = dateFilter.getValue();
        String status = statusFilter.getValue();

        // search, clerk, date, and status filters
        ArrayList<Transaction> filtered = new ArrayList<>();
        for (Transaction transaction : sales) {
            boolean matchesSearch = keyword.isEmpty() ||
                transaction.getTransactionId().toLowerCase().contains(keyword) ||
                transaction.getCustomerName().toLowerCase().contains(keyword);

            boolean matchesClerk = selectedClerk == null ||
                selectedClerk.equals("All Clerks") ||
                transaction.getClerkUsername().equalsIgnoreCase(selectedClerk);

            boolean matchesDate = selectedDate == null ||
                transaction.getTransactionDate().toLocalDate().equals(selectedDate);

            boolean matchesStatus = status == null ||
                status.equals("All") ||
                transaction.getStatus().equalsIgnoreCase(status);

            if (matchesSearch && matchesClerk && matchesDate && matchesStatus) {
                filtered.add(transaction);
            }
        }

        // selected transaction stays if still visible, otherwise the first row is selected
        if (filtered.isEmpty()) {
            selectedTransaction[0] = null;
        } else if (selectedTransaction[0] == null || !filtered.contains(selectedTransaction[0])) {
            selectedTransaction[0] = filtered.get(0);
        }
        
        // clickable row for each matching transaction
        for (Transaction transaction : filtered) {
            boolean isSelected = selectedTransaction[0] != null &&
                transaction.getTransactionId().equals(selectedTransaction[0].getTransactionId());

            HBox row = createSaleRow(transaction, isSelected);
            row.setOnMouseClicked(e -> {
                selectedTransaction[0] = transaction;
                refresh.run();
            });

            salesList.getChildren().addAll(row, MySalesScreen.createDivider());
        }
        // message when no transactions match
        if (salesList.getChildren().isEmpty()) {
            Label empty = MySalesScreen.createLabel("No transactions found.", 14, BROWN, false);
            VBox emptyBox = new VBox(empty);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setPadding(new Insets(50));
            salesList.getChildren().add(emptyBox);
        }
    }
    
    // selectable transaction row
    private static HBox createSaleRow(Transaction transaction, boolean isSelected) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14, 15, 14, 15));

        // light beige background for the selected row
        String rowBackground;

        if (isSelected) {
            rowBackground = "#F3E5C3";
        } else {
            rowBackground = "transparent";
        }

        row.setStyle(
            "-fx-background-color: " + rowBackground + ";" +
            "-fx-cursor: hand;"
        );

        // transaction date and time
        String date = transaction.getTransactionDate().format(
            DateTimeFormatter.ofPattern("MMM d, yyyy")
        );
        String time = transaction.getTransactionDate().format(
            DateTimeFormatter.ofPattern("h:mm a")
        );

        VBox dateBox = new VBox(3);
        dateBox.setPrefWidth(150);
        dateBox.setMinWidth(150);
        dateBox.getChildren().addAll(
        	MySalesScreen.createLabel(date, 13, DARK_BROWN, true),
        	MySalesScreen.createLabel(time, 11, BROWN, false)
        );

        // clerk username
        Label clerkCol = MySalesScreen.createColumn(transaction.getClerkUsername(), 90, DARK_BROWN, false);

        // customer name
        Label customerCol = MySalesScreen.createColumn(transaction.getCustomerName(), 110, DARK_BROWN, false);

        // total quantity of items purchased
        int itemCount = 0;
        for (TransactionItem item : transaction.getItems()) {
            itemCount += item.getQuantity();
        }
        Label items = MySalesScreen.createColumn(String.valueOf(itemCount), 50, DARK_BROWN, false);

        // total sale amount
        Label amount = MySalesScreen.createColumn(MySalesScreen.formatMoney(transaction.getTotalAmount()), 130, DARK_BROWN, true);

        // transaction status badge
        Label status = StatusBadge.create(transaction.getStatus());
        StackPane statusBox = new StackPane(status);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        statusBox.setPrefWidth(105);
        statusBox.setMinWidth(105);

        row.getChildren().addAll(dateBox, clerkCol, customerCol, items, amount, statusBox);
        return row;
    }

    // full receipt of the selected transaction
    private static void renderReceiptPanel(VBox receiptPanel, Transaction transaction,
            Manager manager, TransactionRecords records, Inventory inventory,
            CashWallet wallet, Runnable refresh) {

        receiptPanel.getChildren().clear();

        Label panelTitle = MySalesScreen.createLabel("Transaction Receipt", 16, DARK_BROWN, true);
        receiptPanel.getChildren().addAll(panelTitle, MySalesScreen.createDivider());

        // message when no transaction is selected
        if (transaction == null) {
            Label empty = MySalesScreen.createLabel("Select a transaction to view its receipt.", 13, BROWN, false);
            empty.setWrapText(true);
            VBox placeholder = new VBox(empty);
            placeholder.setAlignment(Pos.CENTER);
            VBox.setVgrow(placeholder, Priority.ALWAYS);
            receiptPanel.getChildren().add(placeholder);
            return;
        }

        // cream receipt card, same layout as the receipt window
        VBox receiptBody = new VBox(10);
        receiptBody.setPadding(new Insets(16));
        receiptBody.setAlignment(Pos.TOP_CENTER);
        receiptBody.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-background-radius: 14;"
        );

        // receipt logo
        ImageView logo = new ImageView();
        InputStream logoFile = ManagerSalesScreen.class.getResourceAsStream(
            "/honeyyard/source/logo-receipt.png"
        );
        if (logoFile != null) {
            logo.setImage(new Image(logoFile));
        }
        logo.setFitWidth(170);
        logo.setFitHeight(28);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);

        // date and time, clerk, and transaction ID
        String date = transaction.getTransactionDate().format(
            DateTimeFormatter.ofPattern("MMMM d, yyyy | h:mm a")
        );

        Label dateLabel = MySalesScreen.createLabel(date, 12, DARK_BROWN, false);
        Label clerkLabel = MySalesScreen.createLabel("Clerk: " + transaction.getClerkUsername(), 12, DARK_BROWN, false);
        Label customerLabel = MySalesScreen.createLabel("Customer: " + transaction.getCustomerName(), 12, DARK_BROWN, false);
        Label idLabel = MySalesScreen.createLabel("Transaction ID: " + transaction.getTransactionId(), 10, BROWN, false);
        idLabel.setWrapText(true);

        receiptBody.getChildren().addAll(
            logo, dateLabel, clerkLabel, customerLabel, idLabel, MySalesScreen.createDivider()
        );

        // void date and the user who authorized it, for voided transactions
        if (transaction.getVoidDate() != null) {
            String voidDate = transaction.getVoidDate().format(
                DateTimeFormatter.ofPattern("MMMM d, yyyy | h:mm a")
            );
            Label voidDateLabel = MySalesScreen.createLabel("Voided on: " + voidDate, 11, BROWN, false);
            Label voidedByLabel = MySalesScreen.createLabel("Voided by: " + transaction.getVoidedBy(), 11, BROWN, false);
            receiptBody.getChildren().addAll(voidDateLabel, voidedByLabel, MySalesScreen.createDivider());
        }

        // purchased items
        receiptBody.getChildren().add(createReceiptRow("Item", "Amount", true));

        for (TransactionItem item : transaction.getItems()) {
            String name = item.getProduct().getName();
            String quantity = item.getQuantity() + " × " + MySalesScreen.formatMoney(item.getUnitPrice());

            Label nameLabel = MySalesScreen.createLabel(name, 12, DARK_BROWN, true);
            nameLabel.setWrapText(true);
            Label quantityLabel = MySalesScreen.createLabel(quantity, 11, BROWN, false);
            VBox itemDetails = new VBox(2, nameLabel, quantityLabel);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label subtotal = MySalesScreen.createLabel(MySalesScreen.formatMoney(item.calculateSubtotal()), 12, DARK_BROWN, true);

            HBox itemRow = new HBox(10, itemDetails, spacer, subtotal);
            itemRow.setAlignment(Pos.CENTER_LEFT);
            receiptBody.getChildren().add(itemRow);
        }

        // payment summary: total, amount received, change
        receiptBody.getChildren().addAll(
        	MySalesScreen.createDivider(),
            createReceiptRow("Total", MySalesScreen.formatMoney(transaction.getTotalAmount()), true),
            createReceiptRow("Amount received", MySalesScreen.formatMoney(transaction.getAmountPaid()), false),
            createReceiptRow("Change", MySalesScreen.formatMoney(transaction.getChange()), false),
            MySalesScreen.createDivider()
        );

        // status badge, with the refund note for voided transactions
        Label statusBadge = StatusBadge.create(transaction.getStatus());
        receiptBody.getChildren().add(statusBadge);

        if (transaction.isVoided()) {
            Label refund = MySalesScreen.createLabel(
                "Refund: " + MySalesScreen.formatMoney(transaction.getTotalAmount()),
                12, "#992417", true
            );
            receiptBody.getChildren().add(refund);
        }

        // scrollable receipt
        ScrollPane receiptScroll = new ScrollPane(receiptBody);
        receiptScroll.setFitToWidth(true);
        receiptScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        receiptScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        receiptScroll.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-background: " + CREAM + ";" +
            "-fx-border-color: transparent;"
        );
        VBox.setVgrow(receiptScroll, Priority.ALWAYS);

        receiptPanel.getChildren().add(receiptScroll);

        // void button for completed transactions only
        boolean canVoid = Transaction.COMPLETED.equals(transaction.getStatus());
        if (canVoid) {
            Button voidButton = ButtonStyle.createDangerButton("Void Transaction");
            voidButton.setMaxWidth(Double.MAX_VALUE);

            // manager pin before the void, refund, and stock restoration
            voidButton.setOnAction(e -> {
                Window owner = receiptPanel.getScene().getWindow();
                String pin = AuthorizationWindow.show(
                    owner, manager,
                    "Void transaction - Refund: " + MySalesScreen.formatMoney(transaction.getTotalAmount())
                );

                if (pin == null) {
                    return;
                }

                try {
                    manager.authorizeVoid(
                        pin, transaction.getTransactionId(),
                        inventory, records, wallet
                    );
                    NotificationWindow.showSuccess(
                        owner, "Transaction Voided",
                        "Refund: " + MySalesScreen.formatMoney(transaction.getTotalAmount())
                    );
                    refresh.run();
                } catch (SecurityException | IllegalArgumentException | IllegalStateException ex) {
                    NotificationWindow.showError(owner, "Unable to Void", ex.getMessage());
                }
            });

            receiptPanel.getChildren().add(voidButton);
        }
    }

    // label and amount row in the receipt
    private static HBox createReceiptRow(String text, String amount, boolean bold) {
        Label title = MySalesScreen.createLabel(text, 12, DARK_BROWN, bold);
        Label value = MySalesScreen.createLabel(amount, 12, DARK_BROWN, bold);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(10, title, spacer, value);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    // white rounded search field with brown border, also used in the cash flow screen
    static TextField createSearchField(String prompt) {
        TextField searchField = new TextField();
        searchField.setPromptText(prompt);
        searchField.setPrefWidth(240);
        searchField.setPrefHeight(36);
        searchField.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 20;" +
            "-fx-border-color: " + BROWN + ";" +
            "-fx-border-radius: 20;" +
            "-fx-padding: 8 15;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;"
        );
        return searchField;
    }

    // white summary card with a rounded beige border, also used in the cash flow screen
    static void styleBorderedCard(VBox card) {
        card.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 16;" +
            "-fx-border-color: #DCCBAF;" +
            "-fx-border-radius: 16;"
        );
    }

    // small underlined clear date link, also used in the cash flow screen
    // it sits in the gap below the date picker without taking up space,
    // so the filters and the table keep their usual spacing
    static Button createClearDateLink() {
        Button link = new Button("Clear date");
        link.setVisible(false);
        link.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + BROWN + ";" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 11px;" +
            "-fx-font-weight: bold;" +
            "-fx-underline: true;" +
            "-fx-padding: 0;" +
            "-fx-cursor: hand;"
        );
        link.setManaged(false);
        link.setLayoutX(15);
        link.setLayoutY(40);
        return link;
    }

    // yellow rounded dropdown, also used in the cash flow screen
    static void styleFilter(ComboBox<String> filter) {
        filter.setPrefHeight(36);
        filter.setStyle(
            "-fx-background-color: " + YELLOW + ";" +
            "-fx-background-radius: 20;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;" +
            "-fx-cursor: hand;"
        );
    }

    // white rounded date picker with brown border, also used in the cash flow screen
    static void styleDatePicker(DatePicker datePicker) {
        datePicker.setPrefHeight(36);
        datePicker.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 20;" +
            "-fx-border-color: " + BROWN + ";" +
            "-fx-border-radius: 20;" +
            "-fx-font-family: '" + FONT + "';"
        );

        // date text box blends into the rounded field
        datePicker.getEditor().setStyle(
            "-fx-background-color: transparent;" +
            "-fx-padding: 0 0 0 15;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;"
        );

        // calendar button blends into the rounded field once javafx creates it
        datePicker.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            Node calendarButton = datePicker.lookup(".arrow-button");

            if (calendarButton != null) {
                calendarButton.setStyle(
                    "-fx-background-color: transparent;" +
                    "-fx-cursor: hand;"
                );
            }
        });
    }
}