package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

import honeyyard.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.stage.Stage;

public class ManagerDashboard {

    // manager dashboard
    public static Scene createScene(Stage stage, Manager manager, Inventory inventory,
            TransactionRecords transactionRecords, CashWallet cashWallet, ArrayList<User> users) {

        // cream background
        BorderPane root = new BorderPane();
        root.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-font-family: '" + FONT + "';"
        );

        // navigation actions
        Runnable onInventory = () -> {
            NavigationBar.setActivePage("Inventory");
            root.setCenter(ProductsScreen.createManagerContent(stage, manager, inventory));
        };

        // sales page
        Runnable onSales = () -> {
            NavigationBar.setActivePage("Sales");
            root.setCenter(ManagerSalesScreen.createContent(
                    manager, transactionRecords, inventory, cashWallet, users
            ));
        };

        // cash flow page
        Runnable onCashFlow = () -> {
            NavigationBar.setActivePage("Cash Flow");
            root.setCenter(ManagerCashFlowScreen.createContent(cashWallet));
        };

        // clerks page, refreshed after a new clerk is added
        Runnable onClerks = () -> {
            NavigationBar.setActivePage("Clerks");
            root.setCenter(ClerksScreen.createView(manager, inventory, transactionRecords, () -> {
                root.setCenter(ClerksScreen.createView(manager, inventory, transactionRecords, null));
            }));
        };

        // refresh dashboard data whenever the manager returns to the dashboard tab
        Runnable onDashboard = () -> refreshDashboard(
            root, stage, manager, inventory, transactionRecords,
            cashWallet, users, onInventory, onSales
        );

        // go back to login screen
        Runnable onLogout = () -> {
            stage.setScene(LogInScreen.createScene(stage, inventory, transactionRecords, cashWallet, users));
            stage.sizeToScene();
            stage.centerOnScreen();
        };

        // navigation bar at the top
        HBox navigationBar = NavigationBar.createManagerNavigationBar(
            manager, "Dashboard", onDashboard, onInventory,
            onSales, onCashFlow, onClerks, onLogout
        );

        root.setTop(navigationBar);
        onDashboard.run();

        // window dimensions
        Scene scene = new Scene(root, 1200, 800);
        stage.setWidth(1200);
        stage.setHeight(800);
        return scene;
    }

    // refresh dashboard
    private static void refreshDashboard(BorderPane root, Stage stage,
            Manager manager, Inventory inventory, TransactionRecords records,
            CashWallet wallet, ArrayList<User> users,
            Runnable onOpenInventory, Runnable onOpenSales) {

        // dashboard refresh after adding a product
        Runnable onRefreshDashboard = () -> refreshDashboard(
            root, stage, manager, inventory, records, wallet, users,
            onOpenInventory, onOpenSales
        );

        // scrollable dashboard with hidden scrollbars
        ScrollPane scroll = new ScrollPane(createDashboardContent(
            stage, manager, inventory, records, wallet, users,
            onRefreshDashboard, onOpenInventory, onOpenSales
        ));

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
            "-fx-background: " + CREAM + ";" +
            "-fx-background-color: " + CREAM + ";" +
            "-fx-border-color: transparent;"
        );

        root.setCenter(scroll);
    }

    // dashboard layout
    private static VBox createDashboardContent(Stage stage, Manager manager,
            Inventory inventory, TransactionRecords records, CashWallet wallet,
            ArrayList<User> users, Runnable onRefreshDashboard,
            Runnable onOpenInventory, Runnable onOpenSales) {

        VBox content = new VBox(20);
        content.setPadding(new Insets(35, 40, 35, 40));
        content.setStyle("-fx-background-color: " + CREAM + ";");

        // upper row: greeting, today's sales, cash balance and voided sales
        HBox topRow = new HBox(20);
        VBox greetingCard = createGreetingCard(stage, manager, inventory, onRefreshDashboard);
        VBox salesCard = createSalesCard(records);
        VBox cashBalanceCard = createCashBalanceCard(wallet);
        VBox voidedCard = createVoidedCard(records);

        // cards expand with the window
        HBox.setHgrow(greetingCard, Priority.ALWAYS);
        HBox.setHgrow(salesCard, Priority.ALWAYS);
        HBox.setHgrow(cashBalanceCard, Priority.ALWAYS);
        HBox.setHgrow(voidedCard, Priority.ALWAYS);
        topRow.getChildren().addAll(greetingCard, salesCard, cashBalanceCard, voidedCard);

        // middle row: recent sales and inventory alerts
        HBox middleRow = new HBox(20);
        VBox recentSales = createRecentSales(records, onOpenSales);
        VBox inventoryAlerts = createInventoryAlerts(inventory, onOpenInventory);

        // cards expand with the window
        HBox.setHgrow(recentSales, Priority.ALWAYS);
        HBox.setHgrow(inventoryAlerts, Priority.ALWAYS);
        middleRow.getChildren().addAll(recentSales, inventoryAlerts);

        // lower row: completed sales per clerk
        VBox clerkOverview = createClerkOverview(users, records);

        content.getChildren().addAll(topRow, middleRow, clerkOverview);
        return content;
    }

    // brown greeting card
    private static VBox createGreetingCard(Stage stage, Manager manager,
            Inventory inventory, Runnable onRefreshDashboard) {

        VBox card = ClerkDashboard.createCard(BROWN);
        card.setPrefWidth(340);
        card.setPrefHeight(250);

        // current date in white text
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy");
        String today = LocalDate.now().format(formatter);
        Label dateLabel = ClerkDashboard.createLabel(today, 16, WHITE, true);

        // space between the date and greeting
        Region space = new Region();
        VBox.setVgrow(space, Priority.ALWAYS);

        // greeting and subtitle
        Label greeting = ClerkDashboard.createLabel("Hi, " + manager.getUsername() + "!", 30, WHITE, true);
        Label subtitle = ClerkDashboard.createLabel("Here's what's happening in your store.", 16, WHITE, false);
        subtitle.setWrapText(true);
        VBox greetingText = new VBox(3);
        greetingText.getChildren().addAll(greeting, subtitle);

        // italic subtitle
        subtitle.setFont(Font.font(FONT, FontPosture.ITALIC, 16));

        // yellow add product button
        Button addProductButton = ButtonStyle.createDashboardButton("+ Add Product", YELLOW, DARK_BROWN);
        addProductButton.setOnAction(e ->
            AddProductWindow.show(stage, manager, inventory, onRefreshDashboard)
        );

        card.getChildren().addAll(dateLabel, space, greetingText, addProductButton);
        return card;
    }

    // today's sales card across all clerks
    private static VBox createSalesCard(TransactionRecords records) {
        double totalSales = 0;
        int completedCount = 0;
        LocalDate today = LocalDate.now();

        // total of today's completed sales
        for (Transaction transaction : records.getRecords()) {
            if (transaction.getTransactionDate().toLocalDate().equals(today) && Transaction.COMPLETED.equals(transaction.getStatus())) {
                totalSales += transaction.getTotalAmount();
                completedCount++;
            }
        }

        // yellow card
        VBox card = ClerkDashboard.createCard(YELLOW);
        card.setPrefHeight(250);

        // title, total sales and completed sales count
        Label title = ClerkDashboard.createLabel("Today's Sales", 16, DARK_BROWN, true);
        Label amount = ClerkDashboard.createLabel(ClerkDashboard.formatMoney(totalSales), 26, DARK_BROWN, true);
        Label count = ClerkDashboard.createLabel(completedCount + " completed sales", 16, DARK_BROWN, false);

        // italic sales count
        count.setFont(Font.font(FONT, FontPosture.ITALIC, 16));
        VBox.setMargin(amount, new Insets(8, 0, 0, 0));

        card.getChildren().addAll(title, amount, count);
        return card;
    }

    // current balance of the shared cash wallet
    private static VBox createCashBalanceCard(CashWallet wallet) {

        // brown card
        VBox card = ClerkDashboard.createCard(BROWN);
        card.setPrefHeight(250);

        // title, wallet balance and note
        Label title = ClerkDashboard.createLabel("Cash Balance", 16, WHITE, true);
        Label amount = ClerkDashboard.createLabel(ClerkDashboard.formatMoney(wallet.getBalance()), 26, WHITE, true);
        Label note = ClerkDashboard.createLabel("Shared cash wallet", 16, WHITE, false);

        // italic note
        note.setFont(Font.font(FONT, FontPosture.ITALIC, 16));
        VBox.setMargin(amount, new Insets(8, 0, 0, 0));

        card.getChildren().addAll(title, amount, note);
        return card;
    }

    // voided sales card across all clerks
    private static VBox createVoidedCard(TransactionRecords records) {
        int voidedCount = 0;
        double refundedAmount = 0;
        LocalDate today = LocalDate.now();

        // count transactions voided today
        for (Transaction transaction : records.getRecords()) {
            if (transaction.isVoided() && transaction.getVoidDate() != null &&
                transaction.getVoidDate().toLocalDate().equals(today)) {
                voidedCount++;
                refundedAmount += transaction.getTotalAmount();
            }
        }

        // orange card
        VBox card = ClerkDashboard.createCard(ORANGE);
        card.setPrefHeight(250);

        // title, voided sales count, and refunded amount
        Label title = ClerkDashboard.createLabel("Voided today", 16, DARK_BROWN, true);
        Label count = ClerkDashboard.createLabel(String.valueOf(voidedCount), 24, DARK_BROWN, true);
        Label refund = ClerkDashboard.createLabel(ClerkDashboard.formatMoney(refundedAmount) + " refunded", 16, DARK_BROWN, false);
        refund.setWrapText(true);

        // italic refund amount
        refund.setFont(Font.font(FONT, FontPosture.ITALIC, 16));
        VBox.setMargin(count, new Insets(8, 0, 0, 0));

        card.getChildren().addAll(title, count, refund);
        return card;
    }

    // recent sales card from all clerks
    private static VBox createRecentSales(TransactionRecords records, Runnable onOpenSales) {
        // white card with rounded brown border
        VBox card = ClerkDashboard.createCard(WHITE);
        card.setPrefWidth(700);
        card.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 20;" +
            "-fx-border-color: " + BROWN + ";" +
            "-fx-border-radius: 20;"
        );

        // recent sales header
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = ClerkDashboard.createLabel("Recent Sales", 16, DARK_BROWN, true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button seeAll = new Button("See all");
        seeAll.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + BROWN + ";" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;" +
            "-fx-font-weight: bold;" +
            "-fx-underline: true;" +
            "-fx-cursor: hand;"
        );
        
        seeAll.setOnAction(e -> onOpenSales.run());
        header.getChildren().addAll(title, spacer, seeAll);
        card.getChildren().addAll(header, ClerkDashboard.createDivider());

        // copy of the sales list sorted from newest to oldest
        ArrayList<Transaction> recentSales = new ArrayList<>(records.getRecords());
        recentSales.sort((a, b) -> b.getTransactionDate().compareTo(a.getTransactionDate()));

        // message when there are no sales yet
        if (recentSales.isEmpty()) {
            Label empty = ClerkDashboard.createLabel("No recent sales yet.", 14, BROWN, false);
            VBox emptyBox = new VBox(empty);
            emptyBox.setAlignment(Pos.CENTER);
            VBox.setVgrow(emptyBox, Priority.ALWAYS);
            card.getChildren().add(emptyBox);

        } else {
            // three most recent transactions
            int limit = Math.min(3, recentSales.size());
            for (int i = 0; i < limit; i++) {
                Transaction transaction = recentSales.get(i);
                card.getChildren().add(createSaleRow(transaction));

                // divider between transaction rows
                if (i < limit - 1) {
                    card.getChildren().add(ClerkDashboard.createDivider());
                }
            }
        }
        return card;
    }

    // recent sale row with the clerk's name
    private static HBox createSaleRow(Transaction transaction) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        // transaction date and time in bold text
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM d, h:mm a");
        String time = transaction.getTransactionDate().format(formatter);
        Label timeLabel = ClerkDashboard.createLabel(time, 14, DARK_BROWN, true);

        // clerk name in smaller italic text
        Label clerkLabel = ClerkDashboard.createLabel("Clerk: " + transaction.getClerkUsername(), 12, DARK_BROWN, false);
        clerkLabel.setFont(Font.font(FONT, FontPosture.ITALIC, 12));

        // transaction time on top, clerk name below
        VBox details = new VBox(2);
        details.getChildren().addAll(timeLabel, clerkLabel);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // transaction amount
        Label amount = ClerkDashboard.createLabel(ClerkDashboard.formatMoney(transaction.getTotalAmount()), 14, DARK_BROWN, true);

        // transaction status badge
        Label status = StatusBadge.create(transaction.getStatus());
        status.setMinWidth(Region.USE_PREF_SIZE);

        // transaction details on the left, amount and status on the right
        row.getChildren().addAll(details, spacer, amount, status);
        return row;
    }

    // yellow inventory alerts card
    private static VBox createInventoryAlerts(Inventory inventory, Runnable onOpenInventory) {
        int lowStock = inventory.getLowStockProducts().size();
        int outOfStock = inventory.getOutOfStockProducts().size();
        int expiredBatches = inventory.getExpiredBatches().size();
        int nearExpiryBatches = inventory.getNearExpiryBatches().size();

        VBox card = ClerkDashboard.createCard(YELLOW);
        card.setPrefWidth(400);

        // inventory alerts header
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = ClerkDashboard.createLabel("Inventory Alerts", 16, DARK_BROWN, true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // view inventory button on the right, opens the inventory tab
        Button viewInventory = new Button("View inventory");
        viewInventory.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + BROWN + ";" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;" +
            "-fx-font-weight: bold;" +
            "-fx-underline: true;" +
            "-fx-cursor: hand;"
        );
        viewInventory.setOnAction(e -> onOpenInventory.run());
        header.getChildren().addAll(title, spacer, viewInventory);

        // alert counts
        card.getChildren().addAll(
            header,
            createAlertRow("Low Stock", lowStock),
            createAlertRow("Out of Stock", outOfStock),
            createAlertRow("Expired Batches", expiredBatches),
            createAlertRow("Near-expiry Batches", nearExpiryBatches)
        );

        return card;
    }

    // inventory alert and its current count
    private static HBox createAlertRow(String description, int count) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        // alert name on the left, count on the right, both in dark brown
        Label name = ClerkDashboard.createLabel(description, 14, DARK_BROWN, false);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label number = ClerkDashboard.createLabel(String.valueOf(count), 16, DARK_BROWN, true);

        row.getChildren().addAll(name, spacer, number);
        return row;
    }

    // completed sales summary for every registered clerk
    private static VBox createClerkOverview(ArrayList<User> users, TransactionRecords records) {
        // white card with rounded brown border
        VBox card = ClerkDashboard.createCard(WHITE);
        card.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 20;" +
            "-fx-border-color: " + BROWN + ";" +
            "-fx-border-radius: 20;"
        );

        // title and subtitle
        Label title = ClerkDashboard.createLabel("Clerk Overview", 16, DARK_BROWN, true);
        Label subtitle = ClerkDashboard.createLabel("Completed sales per clerk", 12, DARK_BROWN, false);
        subtitle.setFont(Font.font(FONT, FontPosture.ITALIC, 12));
        card.getChildren().addAll(title, subtitle, ClerkDashboard.createDivider());

        // all registered clerks
        ArrayList<Clerk> clerks = new ArrayList<>();

        for (User user : users) {
            if (user instanceof Clerk) {
                clerks.add((Clerk) user);
            }
        }

        // clerks sorted by highest total sales
        clerks.sort((first, second) -> {
            double firstSales = records.getTotalSales(first.getUsername());
            double secondSales = records.getTotalSales(second.getUsername());

            // highest sales first
            int comparison = Double.compare(secondSales, firstSales);

            // alphabetical order when sales are equal
            if (comparison == 0) {
                return first.getUsername().compareToIgnoreCase(second.getUsername());
            }

            return comparison;
        });

        // row for each clerk
        int clerkCount = 0;
        for (Clerk clerk : clerks) {
            ArrayList<Transaction> clerkTransactions = records.getTransactionByClerk(clerk.getUsername());

            // number of completed transactions
            int completedCount = 0;
            for (Transaction transaction : clerkTransactions) {
                if (Transaction.COMPLETED.equals(transaction.getStatus())) {
                    completedCount++;
                }
            }

            double totalSales = records.getTotalSales(clerk.getUsername());

            // clerk name in bold text, completed count below in smaller italic text
            Label username = ClerkDashboard.createLabel(clerk.getUsername(), 14, DARK_BROWN, true);
            Label count = ClerkDashboard.createLabel(completedCount + " completed sales", 12, DARK_BROWN, false);
            count.setFont(Font.font(FONT, FontPosture.ITALIC, 12));
            VBox clerkDetails = new VBox(2);
            clerkDetails.getChildren().addAll(username, count);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            // total sales of the clerk
            Label total = ClerkDashboard.createLabel(ClerkDashboard.formatMoney(totalSales), 14, DARK_BROWN, true);

            // clerk details on the left, total sales on the right
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getChildren().addAll(clerkDetails, spacer, total);

            // divider between clerk rows
            if (clerkCount > 0) {
                card.getChildren().add(ClerkDashboard.createDivider());
            }

            card.getChildren().add(row);
            clerkCount++;
        }

        // message when there are no clerk accounts
        if (clerkCount == 0) {
            Label empty = ClerkDashboard.createLabel("No clerk accounts found.", 14, BROWN, false);
            card.getChildren().add(empty);
        }

        return card;
    }
}