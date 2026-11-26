package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import java.util.ArrayList;
import honeyyard.CashWallet;
import honeyyard.Clerk;
import honeyyard.Inventory;
import honeyyard.Product;
import honeyyard.Transaction;
import honeyyard.TransactionItem;
import honeyyard.TransactionRecords;
import honeyyard.User;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.FontPosture;
import javafx.stage.Stage;

public class ClerkDashboard {
    // clerk dashboard
    public static Scene createScene(Stage stage, Clerk clerk, Inventory inventory, TransactionRecords transactionRecords, CashWallet cashWallet, ArrayList<User> users) {
       
    	// cream background
        BorderPane root = new BorderPane();
        root.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-font-family: '" + FONT + "';"
        );

        // page navigation
        Runnable onProducts = () -> root.setCenter(ProductsScreen.createContent(inventory));
        Runnable onMySales = () -> {
            // highlight my sales in the navigation bar, even when opened from see all
            NavigationBar.setActivePage("My Sales");
            root.setCenter(MySalesScreen.createContent(clerk, transactionRecords, inventory, cashWallet));
        };
        
        // refresh dashboard data whenever the clerk returns to the dashboard tab
        Runnable onDashboard = () -> refreshDashboard(root, stage, clerk, inventory, transactionRecords, cashWallet, onMySales);
        
        // go back to login screen
        Runnable onLogout = () -> stage.setScene(LogInScreen.createScene(stage, inventory, transactionRecords, cashWallet, users));

        // navigation bar at the top
        HBox navigationBar = NavigationBar.createNavigationBar(clerk, "Dashboard", onDashboard, onProducts, onMySales, onLogout);
        root.setTop(navigationBar);
        onDashboard.run();

        // window dimensions
        Scene scene = new Scene(root, 1200, 800);
        stage.setWidth(1200);
        stage.setHeight(800);
        return scene;
    }

    // refresh dashboard
    private static void refreshDashboard(BorderPane root, Stage stage, Clerk clerk, Inventory inventory, TransactionRecords transactionRecords, CashWallet cashWallet, Runnable onMySales) {
        // new sale window and dashboard refresh
        Runnable onNewSale = () -> {
            NewSaleWindow.show(stage, clerk, inventory, transactionRecords, cashWallet);
            refreshDashboard(root, stage, clerk, inventory, transactionRecords, cashWallet, onMySales);
        };

        // transactions of the logged-in clerk
        ArrayList<Transaction> sales = transactionRecords.getTransactionByClerk(clerk.getUsername());
        root.setCenter(createDashboardContent(clerk, inventory, sales, onNewSale, onMySales));
    }

    // dashboard layout
    private static VBox createDashboardContent(Clerk clerk, Inventory inventory, ArrayList<Transaction> sales, Runnable onNewSale, Runnable onMySales) {
    	VBox content = new VBox(20);
        content.setPadding(new Insets(35, 40, 35, 40));
        content.setAlignment(Pos.CENTER);

        // upper row: greeting, today's sales and voided sales
        HBox topRow = new HBox(20);
        VBox greetingCard = createGreetingCard(clerk, onNewSale);
        VBox salesCard = createSalesCard(sales);
        VBox voidedCard = createVoidedCard(sales);

        // cards expand with the window
        HBox.setHgrow(greetingCard, Priority.ALWAYS);
        HBox.setHgrow(salesCard, Priority.ALWAYS);
        HBox.setHgrow(voidedCard, Priority.ALWAYS);
        topRow.getChildren().addAll(greetingCard, salesCard, voidedCard);

        // lower row: recent sales and quick stock check
        HBox bottomRow = new HBox(20);
        VBox recentSales = createRecentSales(sales, onMySales);
        VBox stockCheck = createStockCheck(inventory);
        
        // cards expand with the window
        HBox.setHgrow(recentSales, Priority.ALWAYS);
        HBox.setHgrow(stockCheck, Priority.ALWAYS);
        bottomRow.getChildren().addAll(recentSales, stockCheck);
        VBox.setVgrow(bottomRow, Priority.ALWAYS);
        
        content.getChildren().addAll(topRow, bottomRow);
        
        return content;
    }

    // brown greeting card
    private static VBox createGreetingCard(Clerk clerk, Runnable onNewSale) {
        VBox card = createCard(BROWN);
        card.setPrefWidth(440);
        card.setPrefHeight(250);

        // current date in white text
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy");
        String today = LocalDate.now().format(formatter);
        Label dateLabel = createLabel(today, 16, WHITE, true);

        // space between the date and greeting
        Region space = new Region();
        VBox.setVgrow(space, Priority.ALWAYS);

        // greeting and subtitle
        Label greeting = createLabel("Hi, " + clerk.getUsername() + "!", 30, WHITE, true);
        Label subtitle = createLabel("Ready for the next customer?", 16, WHITE, false);
        VBox greetingText = new VBox(3);
        greetingText.getChildren().addAll(greeting, subtitle);
        
        // italic subtitle
        subtitle.setFont(Font.font(FONT, FontPosture.ITALIC, 16));

        // yellow start new sale button
        Button newSaleButton = ButtonStyle.createDashboardButton("+ Start New Sale", YELLOW, DARK_BROWN);
        newSaleButton.setOnAction(e -> onNewSale.run());

        card.getChildren().addAll(dateLabel, space, greetingText, newSaleButton);
        return card;
    }

    // today's sales card
    private static VBox createSalesCard(ArrayList<Transaction> sales) {
        double totalSales = 0;
        int completedCount = 0;
        LocalDate today = LocalDate.now();

        // total of today's completed sales
        for(Transaction transaction : sales) {
            if(transaction.getTransactionDate().toLocalDate().equals(today) && Transaction.COMPLETED.equals(transaction.getStatus())) {
                totalSales += transaction.getTotalAmount();
                completedCount++;
            }
        }

        // yellow card
        VBox card = createCard(YELLOW);
        card.setPrefWidth(300);
        card.setPrefHeight(250);

        // title, total sales and completed sales count
        Label title = createLabel("Today's Sales", 16, DARK_BROWN, true);
        Label amount = createLabel(formatMoney(totalSales), 30, DARK_BROWN, true);
        Label count = createLabel(completedCount + " completed sales", 16, DARK_BROWN, false);
        
        // italic sales count
        count.setFont(Font.font(FONT, FontPosture.ITALIC, 16));
        VBox.setMargin(amount, new Insets(8, 0, 0, 0));

        card.getChildren().addAll(title, amount, count);
        return card;
    }

    // voided sales card
    private static VBox createVoidedCard(ArrayList<Transaction> sales) {
        int voidedCount = 0;
        double refundedAmount = 0;
        LocalDate today = LocalDate.now();

        // count transactions voided today
        for (Transaction transaction : sales) {
            if (transaction.isVoided() && transaction.getVoidDate() != null &&
                transaction.getVoidDate().toLocalDate().equals(today)) {
                voidedCount++;
                refundedAmount += transaction.getTotalAmount();
            }
        }

        // orange card
        VBox card = createCard(ORANGE);
        card.setPrefWidth(300);
        card.setPrefHeight(250);

        // title, voided sales count, and refunded amount
        Label title = createLabel("Voided today", 16, DARK_BROWN, true);
        Label count = createLabel(String.valueOf(voidedCount), 24, DARK_BROWN, true);
        Label refund = createLabel(formatMoney(refundedAmount) + " refunded", 16, DARK_BROWN, false);
        
        // italic refund amount
        refund.setFont(Font.font(FONT, FontPosture.ITALIC, 16));
        VBox.setMargin(count, new Insets(8, 0, 0, 0));

        card.getChildren().addAll(title, count, refund);
        return card;
    }

    // recent sales card
    private static VBox createRecentSales(ArrayList<Transaction> sales, Runnable onMySales) {
        // white card with rounded brown border
        VBox card = createCard(WHITE);
        card.setPrefWidth(700);
        card.setPrefHeight(320);
        card.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 20;" +
            "-fx-border-color: " + BROWN + ";" +
            "-fx-border-radius: 20;"
        );

        // recent sales header
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = createLabel("Recent Sales", 16, DARK_BROWN, true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // see all button on the right, opens the my sales tab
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
        seeAll.setOnAction(e -> onMySales.run());
        header.getChildren().addAll(title, spacer, seeAll);
        card.getChildren().addAll(header, createDivider());

        // copy of the sales list sorted from newest to oldest
        ArrayList<Transaction> recentSales = new ArrayList<>(sales);
        recentSales.sort((a, b) -> b.getTransactionDate().compareTo(a.getTransactionDate()));

        // message when there are no sales yet
        if(recentSales.isEmpty()) {
            Label empty = createLabel("No recent sales yet.", 14, BROWN, false);
            VBox emptyBox = new VBox(empty);
            emptyBox.setAlignment(Pos.CENTER);
            VBox.setVgrow(emptyBox, Priority.ALWAYS);
            card.getChildren().add(emptyBox);
            
        } else {
            // six most recent transactions
            int limit = Math.min(6, recentSales.size());
            for (int i = 0; i < limit; i++) {
                Transaction transaction = recentSales.get(i);
                card.getChildren().add(createSaleRow(transaction));

                // divider between transaction rows
                if (i < limit - 1) {
                    card.getChildren().add(createDivider());
                }
            }
        }
        return card;
    }

    // recent sale row
    private static HBox createSaleRow(Transaction transaction) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        // transaction time in bold text
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("h:mm a");
        String time = transaction.getTransactionDate().format(formatter);
        Label timeLabel = createLabel(time, 14, DARK_BROWN, true);

        // total quantity of items purchased
        int itemCount = 0;
        for (TransactionItem item : transaction.getItems()) {
            itemCount += item.getQuantity();
        }

        // item count in smaller italic text
        Label itemsLabel = createLabel(itemCount + " items", 12, DARK_BROWN, false);
        itemsLabel.setFont(Font.font(FONT, FontPosture.ITALIC, 12));

        // transaction time on top, item count below
        VBox details = new VBox(2);
        details.getChildren().addAll(timeLabel, itemsLabel);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // transaction amount
        Label amount = createLabel(formatMoney(transaction.getTotalAmount()), 14, DARK_BROWN, true);

        // transaction status badge
        Label status = StatusBadge.create(transaction.getStatus());
        status.setMinWidth(Region.USE_PREF_SIZE);

        // transaction details on the left, amount and status on the right
        row.getChildren().addAll(details, spacer, amount, status);
        return row;
    }

    // brown quick stock check card
    private static VBox createStockCheck(Inventory inventory) {
        VBox card = createCard(BROWN);
        card.setPrefWidth(400);
        card.setPrefHeight(320);
        Label title = createLabel("Quick Stock Check", 16, WHITE, true);

        // rounded cream search field with yellow border
        TextField searchField = new TextField();
        searchField.setPromptText("Search name or ID");
        searchField.setPrefHeight(35);
        searchField.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-background-radius: 20;" +
            "-fx-border-color: " + YELLOW + ";" +
            "-fx-border-radius: 20;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;" +
            "-fx-text-fill: " + DARK_BROWN + ";" +
            "-fx-padding: 8 15;"
        );

        // search results and default message
        VBox results = new VBox(10);
        Label instruction = createLabel("Search for a product to check its stock.", 12, WHITE, false);
        instruction.setWrapText(true);
        results.getChildren().add(instruction);

        // scrollable search results with brown background
        ScrollPane scrollPane = new ScrollPane(results);
        scrollPane.setFitToWidth(true);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-background: " + BROWN + ";" +
            "-fx-border-color: transparent;" +
            "-fx-base: #D8B66B;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        // updated search results whenever the clerk types
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            updateStockResults(inventory, results, newValue);
        });

        card.getChildren().addAll(title, searchField, createDivider(), scrollPane);
        return card;
    }

    // stock search results
    private static void updateStockResults(Inventory inventory, VBox results, String keyword) {
        results.getChildren().clear();

        // default message for an empty search
        if (keyword.trim().isEmpty()) {
            Label instruction = createLabel("Search for a product to check its stock.", 12, WHITE, false);
            instruction.setWrapText(true);
            results.getChildren().add(instruction);
            return;
        }

        // matching products by name or ID, disregarding case
        ArrayList<Product> matches = new ArrayList<>();
        for (Product product : inventory.getAllProducts()) {
            String name = product.getName().toLowerCase();
            String id = product.getProductId().toLowerCase();
            String search = keyword.trim().toLowerCase();
            if (name.contains(search) || id.contains(search)) {
                matches.add(product);
            }
        }

        // no matching products
        if (matches.isEmpty()) {
            results.getChildren().add(createLabel("No matching products.", 12, WHITE, false));
            return;
        }

        // available stock excluding expired batches
        for (Product product : matches) {
            int stock = inventory.getTotalStock(product.getProductId());
            results.getChildren().add(createStockResult(product, stock));
        }
    }

    // individual stock result
    private static HBox createStockResult(Product product, int stock) {
        HBox result = new HBox(10);
        result.setAlignment(Pos.CENTER_LEFT);

        // product name in bold white text
        Label name = createLabel(product.getName(), 16, WHITE, true);
        name.setWrapText(true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // stock indicator based on available quantity
        String stockText;
        if (stock == 0) {
            stockText = "Out of stock";
        }else if (stock <= 5) {
            stockText = stock + " left";
        }else {
            stockText = stock + " available";
        }

        // stock status badge
        Label stockLabel = StatusBadge.create(stockText);
        stockLabel.setMinWidth(Region.USE_PREF_SIZE);

        // product name on the left, stock badge on the right
        result.getChildren().addAll(name, spacer, stockLabel);
        return result;
    }

    // rounded card style, also used in the manager dashboard
    static VBox createCard(String background) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(24));
        card.setAlignment(Pos.TOP_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
            "-fx-background-color: " + background + ";" +
            "-fx-background-radius: 20;"
        );
        return card;
    }

    // label style, also used in the manager dashboard
    static Label createLabel(String text, int size, String color, boolean bold) {
        Label label = new Label(text);
        if (bold) {
            label.setFont(Font.font(FONT, FontWeight.BOLD, size));
        } else {
            label.setFont(Font.font(FONT, FontWeight.NORMAL, size));
        }
        label.setTextFill(Color.web(color));
        return label;
    }

    // thin brown divider, also used in the manager dashboard
    static Region createDivider() {
        Region line = new Region();
        line.setMinHeight(1);
        line.setPrefHeight(1);
        line.setMaxHeight(1);
        line.setStyle("-fx-background-color: #C6AC88;");
        return line;
    }

    // money format, also used in the manager dashboard
    static String formatMoney(double amount) {
        return String.format("PHP %,.2f", amount);
    }
}