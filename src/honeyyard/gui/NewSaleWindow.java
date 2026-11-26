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
import javafx.stage.StageStyle;
import javafx.stage.Modality;

public class NewSaleWindow {
    // shared backend objects
    private Clerk clerk;
    private Inventory inventory;
    private TransactionRecords records;
    private CashWallet wallet;
    private Transaction transaction;

    // window components
    private Stage window;
    private TilePane productGrid;
    private FlowPane categoryBar;
    private VBox cartItems;
    private TextField searchField;
    private TextField paymentField;
    private TextField customerField;
    private Label itemCountLabel;
    private Label totalLabel;
    private Label changeLabel;
    private Label paymentNotice;
    private Button checkoutButton;

    private String selectedCategory = "All";

    // constructor
    private NewSaleWindow(Clerk clerk, Inventory inventory, TransactionRecords records, CashWallet wallet) {
        this.clerk = clerk;
        this.inventory = inventory;
        this.records = records;
        this.wallet = wallet;

        // empty pending transaction
        transaction = clerk.startNewTransaction();
    }

    // open new sale window
    public static void show(Stage owner, Clerk clerk, Inventory inventory, TransactionRecords records, CashWallet wallet) {
        NewSaleWindow newSale = new NewSaleWindow(clerk, inventory, records, wallet);
        newSale.createWindow(owner);
        
    	// receipt opens after the sale window closes
        if (Transaction.COMPLETED.equals(newSale.transaction.getStatus())) {
            ReceiptWindow.show(owner, clerk, newSale.transaction, inventory, records, wallet);
        }
    }

    // window layout
    private void createWindow(Stage owner) {
        window = new Stage();
        window.initOwner(owner);
        window.initModality(Modality.WINDOW_MODAL);
        window.initStyle(StageStyle.TRANSPARENT);
        window.setResizable(false);

        // yellow background with rounded corners
        VBox root = new VBox(14);
        root.setPadding(new Insets(20));
        root.setStyle(
            "-fx-background-color: " + YELLOW + ";" +
            "-fx-background-radius: 22;" +
            "-fx-font-family: '" + FONT + "';"
        );

        // header at the top
        HBox header = createHeader();

        // products on the left, cart on the right
        HBox content = new HBox(18);
        VBox products = createProductSection();
        VBox cart = createCartSection();
        HBox.setHgrow(products, Priority.ALWAYS);
        VBox.setVgrow(content, Priority.ALWAYS);
        content.getChildren().addAll(products, cart);
        root.getChildren().addAll(header, content);

        // initial products and empty cart
        refreshProducts();
        refreshCart();

        // window dimensions
        Scene scene = new Scene(root, 960, 660);
        scene.setFill(Color.TRANSPARENT);
        window.setScene(scene);
        window.centerOnScreen();
        window.showAndWait();
    }

    // header
    private HBox createHeader() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        // title and username on the left
        Label title = createLabel("New Sale", 25, DARK_BROWN, true);
        Label username = createLabel(clerk.getUsername(), 15, DARK_BROWN, false);
        username.setFont(Font.font(FONT, FontPosture.ITALIC, 15));
        VBox titleBox = new VBox(2);
        titleBox.getChildren().addAll(title, username);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // rounded cream search field
        searchField = new TextField();
        searchField.setPromptText("Search name or ID");
        searchField.setPrefWidth(280);
        searchField.setPrefHeight(42);
        searchField.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-background-radius: 20;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 14px;" +
            "-fx-text-fill: " + DARK_BROWN + ";" +
            "-fx-padding: 10 15;"
        );

        // search results while typing
        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            refreshProducts();
        });

        // close button
        Button closeButton = ButtonStyle.createCloseButton();
        closeButton.setOnAction(e -> cancelSale());
        closeButton.setCancelButton(true);

        header.getChildren().addAll(titleBox, spacer, searchField, closeButton);
        return header;
    }

    // product section
    private VBox createProductSection() {
        VBox section = new VBox(12);
        section.setPrefWidth(600);
        section.setMinWidth(0);

        // category filters
        categoryBar = new FlowPane(7, 7);
        categoryBar.setAlignment(Pos.CENTER_LEFT);
        refreshCategories();

        // product grid with three columns
        productGrid = new TilePane();
        productGrid.setPrefColumns(3);
        productGrid.setHgap(10);
        productGrid.setVgap(10);
        productGrid.setAlignment(Pos.TOP_LEFT);
        productGrid.setTileAlignment(Pos.CENTER);

        // scrollable product grid
        ScrollPane productScroll = new ScrollPane(productGrid);
        productScroll.setFitToWidth(true);
        productScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        productScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        productScroll.setStyle("-fx-background-color: transparent; -fx-background: " + YELLOW + ";");

        VBox.setVgrow(productScroll, Priority.ALWAYS);
        section.getChildren().addAll(categoryBar, productScroll);
        return section;
    }

    // category filters
    private void refreshCategories() {
        categoryBar.getChildren().clear();
        ArrayList<String> categories = new ArrayList<>();
        categories.add("All");

        // unique categories from the inventory
        for (Product product : inventory.getAllProducts()) {
            String category = product.getCategory();
            if (!categories.contains(category)) {
                categories.add(category);
            }
        }

        // category buttons
        for (String category : categories) {
            String background;
            String textColor;

            // selected category in orange, other categories in brown
            if (category.equals(selectedCategory)) {
                background = DARK_BROWN;
                textColor = "white";
            } else {
                background = LIGHT_BROWN;
                textColor = DARK_BROWN;
            }

            Button button = ButtonStyle.createCompactButton(category, background, textColor);
            button.setMinHeight(28);
            button.setOnAction(e -> {
                selectedCategory = category;
                refreshProducts();
                refreshCategories();
            });
            categoryBar.getChildren().add(button);
        }
    }

    // display products
    private void refreshProducts() {
        productGrid.getChildren().clear();
        String keyword = searchField.getText().trim().toLowerCase();

        // products matching the category and search keyword
        for (Product product : inventory.getAllProducts()) {
            boolean matchesCategory = selectedCategory.equals("All") ||
                product.getCategory().equalsIgnoreCase(selectedCategory);

            boolean matchesSearch = product.getName().toLowerCase().contains(keyword) ||
                product.getProductId().toLowerCase().contains(keyword);

            if (matchesCategory && matchesSearch) {
                productGrid.getChildren().add(createProductCard(product));
            }
        }

        // no matching products
        if (productGrid.getChildren().isEmpty()) {
            Label empty = createLabel("No products found.", 13, DARK_BROWN, false);
            productGrid.getChildren().add(empty);
        }
    }

    // product card
    private VBox createProductCard(Product product) {
        // available stock excluding quantity already in the cart
        int stock = inventory.getTotalStock(product.getProductId());
        int cartQuantity = getCartQuantity(product.getProductId());
        int remaining = stock - cartQuantity;

        // card dimensions
        VBox card = new VBox(5);
        card.setPadding(new Insets(11));
        card.setPrefSize(175, 155);
        card.setMinSize(175, 155);
        card.setMaxWidth(250);

        // cream card, gray when unavailable
        String background = CREAM;
        if (remaining <= 0) {
            background = "#E5DFCF";
        }

        card.setStyle(
            "-fx-background-color: " + background + ";" +
            "-fx-background-radius: 16;"
        );

        // uppercase product name and orange description
        Label name = createLabel(product.getName().toUpperCase(), 12, DARK_BROWN, true);
        name.setWrapText(true);
        name.setMinHeight(Region.USE_PREF_SIZE);

        
        Label description = createLabel(product.getDescription(), 11, "#A65B00", true);
        description.setWrapText(true);
        description.setMaxWidth(143);
        description.setMinHeight(Region.USE_PREF_SIZE);

        // stock status
        String stockText;
        if (stock <= 0) {
            stockText = "Out of stock";
        } else if (remaining <= 0) {
            stockText = "All in cart";
        } else {
            stockText = remaining + " left";
        }

        // rounded yellow stock label
        Label stockLabel = createLabel(stockText, 10, DARK_BROWN, false);
        stockLabel.setPadding(new Insets(3, 10, 3, 10));
        stockLabel.setStyle(
            "-fx-background-color: " + YELLOW + ";" +
            "-fx-background-radius: 20;"
        );

        Region verticalSpace = new Region();
        VBox.setVgrow(verticalSpace, Priority.ALWAYS);

        // price on the left, add button on the right
        HBox bottom = new HBox(5);
        bottom.setAlignment(Pos.CENTER_LEFT);
        Label price = createLabel(formatPrice(product.getSellingPrice()), 16, DARK_BROWN, true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // orange add button, disabled when unavailable
        Button addButton = createCircleButton("+");
        addButton.setDisable(remaining <= 0);
        addButton.setOnAction(e -> addProduct(product));
        bottom.getChildren().addAll(price, spacer, addButton);

        card.getChildren().addAll(name, description, stockLabel, verticalSpace, bottom);
        return card;
    }

    // add product to cart
    private void addProduct(Product product) {
        try {
            // backend checks stock and combines duplicate products
            transaction.addItem(product, 1, inventory);
            refreshCart();
            refreshProducts();
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage());
        }
    }

    // quantity of a product in the cart
    private int getCartQuantity(String productId) {
        for (TransactionItem item : transaction.getItems()) {
            if (item.getProduct().getProductId().equals(productId)) {
                return item.getQuantity();
            }
        }
        return 0;
    }

    // cart section
    private VBox createCartSection() {
        // white cart with rounded corners
        VBox cart = new VBox(10);
        cart.setPadding(new Insets(15));
        cart.setPrefWidth(290);
        cart.setMinWidth(290);
        cart.setMaxWidth(290);
        cart.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 20;"
        );

        // cart title on the left, item count on the right
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = createLabel("Cart", 20, BROWN, true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        itemCountLabel = createLabel("0 items", 12, DARK_BROWN, false);
        header.getChildren().addAll(title, spacer, itemCountLabel);

        // scrollable cart items
        cartItems = new VBox(8);
        ScrollPane cartScroll = new ScrollPane(cartItems);
        cartScroll.setFitToWidth(true);
        cartScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        cartScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        cartScroll.setMinHeight(65);
        cartScroll.setPrefHeight(220);
        cartScroll.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-background: " + WHITE + ";" +
            "-fx-border-color: transparent;"
        );
        VBox.setVgrow(cartScroll, Priority.ALWAYS);

        // total amount in bold brown text
        totalLabel = createLabel("PHP 0.00", 20, DARK_BROWN, true);
        HBox totalRow = createAmountRow("Total", totalLabel);

        // optional customer name, blank sales are saved as walk-in
        Label customerTitle = createLabel("Customer name (optional)", 12, DARK_BROWN, true);
        customerField = new TextField();
        customerField.setPromptText("Walk-in");
        customerField.setPrefHeight(38);
        customerField.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 14;" +
            "-fx-border-color: " + YELLOW + ";" +
            "-fx-border-radius: 14;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;" +
            "-fx-text-fill: " + DARK_BROWN + ";" +
            "-fx-padding: 8 12;"
        );

        // amount received
        Label paymentTitle = createLabel("Amount received", 12, DARK_BROWN, true);

        // rounded white payment field with yellow border
        paymentField = new TextField();
        paymentField.setPromptText("0.00");
        paymentField.setPrefHeight(38);
        paymentField.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 14;" +
            "-fx-border-color: " + YELLOW + ";" +
            "-fx-border-radius: 14;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 15px;" +
            "-fx-text-fill: " + DARK_BROWN + ";" +
            "-fx-padding: 8 12;"
        );

        // numeric payment with up to two decimal places
        paymentField.setTextFormatter(new TextFormatter<String>(change -> {
            if (change.getControlNewText().matches("[0-9]*(\\.[0-9]{0,2})?")) {
                return change;
            }
            return null;
        }));

        // payment notice in red text
        paymentNotice = createLabel("", 11, "#A63226", true);
        paymentNotice.setWrapText(true);
        paymentNotice.setVisible(false);
        paymentNotice.managedProperty().bind(paymentNotice.visibleProperty());

        // change in a rounded yellow box
        changeLabel = createLabel("PHP 0.00", 14, DARK_BROWN, true);
        HBox changeRow = createAmountRow("Change", changeLabel);
        changeRow.setPadding(new Insets(10));
        changeRow.setStyle(
            "-fx-background-color: " + YELLOW + ";" +
            "-fx-background-radius: 14;"
        );

        // cancel and checkout buttons
        HBox buttons = new HBox(8);
        Button cancelButton = ButtonStyle.createCompactButton("Cancel", CREAM, DARK_BROWN);
        cancelButton.setPrefHeight(38);
        cancelButton.setPrefWidth(85);
        cancelButton.setOnAction(e -> cancelSale());

        checkoutButton = ButtonStyle.createCompactButton("Checkout", BROWN, "white");
        checkoutButton.setPrefHeight(38);
        checkoutButton.setMaxWidth(Double.MAX_VALUE);
        checkoutButton.setDisable(true);
        checkoutButton.setOnAction(e -> checkout());
        HBox.setHgrow(checkoutButton, Priority.ALWAYS);
        buttons.getChildren().addAll(cancelButton, checkoutButton);

        // updated change and payment notice while typing
        paymentField.textProperty().addListener((obs, oldValue, newValue) -> {
            updatePayment();
        });

        cart.getChildren().addAll(
            header, createDivider(), cartScroll,
            createDivider(), totalRow, customerTitle, customerField,
            paymentTitle, paymentField, paymentNotice, changeRow, buttons
        );
        return cart;
    }

    // refresh cart
    private void refreshCart() {
        cartItems.getChildren().clear();

        // empty cart message
        if (transaction.getItems().isEmpty()) {
            Label empty = createLabel("Your cart is empty.", 13, BROWN, false);
            Label instruction = createLabel("Select a product to start.", 11, BROWN, false);
            VBox emptyBox = new VBox(5);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setPadding(new Insets(20, 0, 20, 0));
            emptyBox.getChildren().addAll(empty, instruction);
            cartItems.getChildren().add(emptyBox);
        } else {
            // cart items with dividers
            for (TransactionItem item : transaction.getItems()) {
                cartItems.getChildren().addAll(createCartRow(item), createDivider());
            }
        }

        updateCartSummary();
    }

    // cart item row
    private VBox createCartRow(TransactionItem item) {
        VBox row = new VBox(5);
        Product product = item.getProduct();

        // product name on the left, subtotal on the right
        HBox top = new HBox(5);
        top.setAlignment(Pos.CENTER_LEFT);
        Label name = createLabel(product.getName(), 13, DARK_BROWN, true);
        name.setWrapText(true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label subtotal = createLabel(String.format("%,.2f", item.calculateSubtotal()), 13, DARK_BROWN, true);
        top.getChildren().addAll(name, spacer, subtotal);

        // unit price in smaller italic text
        Label price = createLabel(formatMoney(item.getUnitPrice()) + " each", 10, DARK_BROWN, false);
        price.setFont(Font.font(FONT, FontPosture.ITALIC, 10));

        // quantity controls
        HBox controls = new HBox(7);
        controls.setAlignment(Pos.CENTER_LEFT);
        Button minus = createQuantityButton("-");
        Button plus = createQuantityButton("+");

        // editable cream quantity field
        TextField quantity = new TextField(String.valueOf(item.getQuantity()));
        quantity.setPrefWidth(48);
        quantity.setMinWidth(48);
        quantity.setMaxWidth(48);
        quantity.setAlignment(Pos.CENTER);
        quantity.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-background-radius: 8; -fx-padding: 3;" +
            "-fx-font-family: '" + FONT + "'; -fx-font-size: 12px;"
        );

        // remove button
        Button remove = createQuantityButton("×");
        remove.setTooltip(new Tooltip("Remove item"));
        remove.setOnAction(e -> changeQuantity(item, -item.getQuantity()));

        // increase and decrease quantity
        minus.setOnAction(e -> changeQuantity(item, -1));
        plus.setOnAction(e -> changeQuantity(item, 1));

        // disabled plus button at the stock limit
        int available = inventory.getTotalStock(product.getProductId());
        plus.setDisable(item.getQuantity() >= available);

        // orange rounded quantity controls
        HBox quantityBox = new HBox(5);
        quantityBox.setAlignment(Pos.CENTER);
        quantityBox.setPadding(new Insets(2, 5, 2, 5));
        quantityBox.setStyle(
            "-fx-background-color: " + ORANGE + ";" +
            "-fx-background-radius: 20;"
        );
        quantityBox.getChildren().addAll(minus, quantity, plus);

        Region controlSpace = new Region();
        HBox.setHgrow(controlSpace, Priority.ALWAYS);
        controls.getChildren().addAll(price, controlSpace, quantityBox, remove);

        // product description
        Label variant = createLabel(product.getDescription(), 11, DARK_BROWN, false);
        variant.setWrapText(true);

        // stock notice below the quantity controls
        Label stockNotice = createLabel("", 10, DARK_BROWN, false);
        stockNotice.setWrapText(true);
        updateStockNotice(stockNotice, item, available);
        row.getChildren().addAll(top, variant, controls, stockNotice);

        // quantity updates while typing
        quantity.textProperty().addListener((obs, oldValue, newValue) -> {
            try {
                int newQuantity = Integer.parseInt(newValue.trim());

                // backend validates the new quantity
                if (newQuantity != item.getQuantity()) {
                    transaction.updateItemQuantity(product.getProductId(), newQuantity, inventory);
                }

                // updated subtotal, stock notice and cart summary
                subtotal.setText(String.format("%,.2f", item.calculateSubtotal()));
                int currentStock = inventory.getTotalStock(product.getProductId());
                plus.setDisable(item.getQuantity() >= currentStock);
                updateStockNotice(stockNotice, item, currentStock);
                updateCartSummary();
                refreshProducts();
            } catch (NumberFormatException e) {
                stockNotice.setText("Enter a whole-number quantity. Kept " + item.getQuantity() + " in cart.");
                stockNotice.setTextFill(Color.web("#A63226"));
            } catch (IllegalArgumentException | IllegalStateException e) {
                stockNotice.setText(e.getMessage() + " Kept " + item.getQuantity() + " in cart.");
                stockNotice.setTextFill(Color.web("#A63226"));
            }
        });

        // last valid quantity when editing ends
        quantity.setOnAction(e -> {
            quantity.setText(String.valueOf(item.getQuantity()));
            e.consume();
        });

        quantity.focusedProperty().addListener((obs, oldValue, focused) -> {
            if (!focused) {
                quantity.setText(String.valueOf(item.getQuantity()));
            }
        });

        return row;
    }

    // stock notice for each cart item
    private void updateStockNotice(Label notice, TransactionItem item, int available) {
        if (item.getQuantity() >= available) {
            notice.setText("Stock limit reached: only " + available + " units available.");
            notice.setTextFill(Color.web("#A63226"));
        } else {
            notice.setText((available - item.getQuantity()) + " more units available");
            notice.setTextFill(Color.web(DARK_BROWN));
        }
    }

    // cart item count, total amount and payment
    private void updateCartSummary() {
        int totalQuantity = 0;
        for (TransactionItem item : transaction.getItems()) {
            totalQuantity += item.getQuantity();
        }
        itemCountLabel.setText(totalQuantity + " items");
        totalLabel.setText(formatMoney(transaction.getTotalAmount()));
        updatePayment();
    }

    // update quantity
    private void changeQuantity(TransactionItem item, int difference) {
        String productId = item.getProduct().getProductId();
        int newQuantity = item.getQuantity() + difference;

        try {
            // remove item if quantity reaches zero
            if (newQuantity <= 0) {
                transaction.removeItem(productId);
            } else {
                transaction.updateItemQuantity(productId, newQuantity, inventory);
            }

            refreshCart();
            refreshProducts();
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage());
        }
    }

    // payment and change
    private void updatePayment() {
        double total = transaction.getTotalAmount();

        // default payment state
        checkoutButton.setDisable(true);
        changeLabel.setText("—");
        paymentNotice.setVisible(true);

        // empty cart
        if (transaction.getItems().isEmpty()) {
            paymentNotice.setText("Add a product to proceed.");
            return;
        }

        // empty payment field
        if (paymentField.getText().trim().isEmpty()) {
            paymentNotice.setText("Enter the amount received.");
            return;
        }

        // payment validation and corresponding notice
        try {
            double payment = Double.parseDouble(paymentField.getText());

            if (!Double.isFinite(payment) || payment < 0) {
                paymentNotice.setText("Enter a valid payment amount.");
            } else if (payment < total) {
                paymentNotice.setText("Insufficient payment. " + formatMoney(total - payment) + " more needed.");
            } else {
                // valid payment, calculated change and enabled checkout
                changeLabel.setText(formatMoney(payment - total));
                paymentNotice.setVisible(false);
                checkoutButton.setDisable(false);
            }
        } catch (NumberFormatException e) {
            paymentNotice.setText("Enter a valid payment amount.");
        }
    }

    // checkout
    private void checkout() {
        try {
            double payment = Double.parseDouble(paymentField.getText());

            if (!Double.isFinite(payment)) {
                throw new IllegalArgumentException("Please enter a valid payment.");
            }

            // customer name saved before checkout, blank becomes walk-in
            transaction.setCustomerName(customerField.getText());

            // backend checkout, stock deduction, transaction and wallet records
            clerk.processCheckout(transaction, payment, inventory, records, wallet);
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage());
            return;
        }

        window.close();
    }

    // cancel sale
    private void cancelSale() {
        // empty cart
        if (transaction.getItems().isEmpty()) {
            window.close();
            return;
        }

        // cancellation confirmation
        if (ConfirmationWindow.show(window, "Discard this sale?", "The items in your cart will be cleared.")) {
            window.close();
        }
    }

    // amount row
    private HBox createAmountRow(String text, Label amount) {
        HBox row = new HBox(5);
        row.setAlignment(Pos.CENTER_LEFT);

        // title on the left, amount on the right
        Label title = createLabel(text, 13, DARK_BROWN, false);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        row.getChildren().addAll(title, spacer, amount);
        return row;
    }

    // label style
    private Label createLabel(String text, int size, String color, boolean bold) {
        Label label = new Label(text);
        if (bold) {
            label.setFont(Font.font(FONT, FontWeight.BOLD, size));
        } else {
            label.setFont(Font.font(FONT, FontWeight.NORMAL, size));
        }
        label.setTextFill(Color.web(color));
        return label;
    }

    // circular orange add button, white text
    private Button createCircleButton(String text) {
        Button button = new Button(text);
        button.setPrefSize(30, 30);
        button.setMinSize(30, 30);
        button.setMaxSize(30, 30);
        button.setStyle(
            "-fx-background-color: " + ORANGE + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 50;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 19px;" +
            "-fx-font-weight: bold;" +
            "-fx-alignment: center;" +
            "-fx-padding: 0 0 3 0;" +
            "-fx-cursor: hand;"
        );
        return button;
    }

    // transparent quantity button, brown text
    private Button createQuantityButton(String text) {
        Button button = new Button(text);
        button.setPrefSize(20, 22);
        button.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + DARK_BROWN + ";" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 14px;" +
            "-fx-alignment: center;" +
            "-fx-padding: 0 0 3 0;" +
            "-fx-cursor: hand;"
        );
        return button;
    }

    // thin brown divider
    private Region createDivider() {
        Region line = new Region();
        line.setMinHeight(1);
        line.setPrefHeight(1);
        line.setMaxHeight(1);
        line.setStyle("-fx-background-color: #DCCBAF;");
        return line;
    }

    // money format
    private String formatMoney(double amount) {
        return String.format("PHP %,.2f", amount);
    }

    // product price without unnecessary decimal places
    private String formatPrice(double amount) {
        if (amount == Math.floor(amount)) {
            return String.format("PHP %,.0f", amount);
        }
        return formatMoney(amount);
    }

    // error notification
    private void showError(String message) {
        NotificationWindow.showError(window, "New Sale", message);
    }
}