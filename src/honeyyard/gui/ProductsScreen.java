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

import java.util.ArrayList;
import honeyyard.Inventory;
import honeyyard.Manager;
import honeyyard.Product;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Window;

// shared product catalogue for clerks and managers
public class ProductsScreen {

    // clerk product catalogue
    public static VBox createContent(Inventory inventory) {
        return buildContent(null, null, inventory, false);
    }

    // manager inventory management
    public static VBox createManagerContent(Window owner, Manager manager, Inventory inventory) {
        return buildContent(owner, manager, inventory, true);
    }

    // shared product catalogue layout
    private static VBox buildContent(Window owner, Manager manager, Inventory inventory, boolean managerMode) {
        // cream background
        VBox content = new VBox(18);
        content.setPadding(new Insets(30, 40, 30, 40));
        content.setStyle("-fx-background-color: " + CREAM + ";");

        // title and subtitle based on user role
        Label title;
        Label subtitle;

        if (managerMode) {
            title = createLabel("Inventory Management", 40, DARK_BROWN, true);
            subtitle = createLabel("Manage products, update details, and record new deliveries.", 14, BROWN, false);
        } else {
            title = createLabel("Products", 40, DARK_BROWN, true);
            subtitle = createLabel("Browse products and check available stock.", 14, BROWN, false);
        }

        // heading on the left
        VBox heading = new VBox(4, title, subtitle);
        HBox headingRow = new HBox(15);
        headingRow.setAlignment(Pos.CENTER_LEFT);
        Region headingSpace = new Region();
        HBox.setHgrow(headingSpace, Priority.ALWAYS);
        headingRow.getChildren().addAll(heading, headingSpace);

        // white search field with brown border
        TextField searchField = new TextField();
        searchField.setPromptText("Search product name or ID");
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

        // category dropdown
        ComboBox<String> categoryFilter = new ComboBox<>();
        categoryFilter.setPrefWidth(200);
        styleFilter(categoryFilter);
        refreshCategories(categoryFilter, inventory, "All Categories");

        // stock status dropdown
        ComboBox<String> stockFilter = new ComboBox<>();
        stockFilter.getItems().addAll(
            "All Statuses", "In Stock", "Low Stock", "Out of Stock"
        );
        stockFilter.setValue("All Statuses");
        stockFilter.setPrefWidth(180);
        styleFilter(stockFilter);

        // search field and filters
        HBox filters = new HBox(10, searchField, categoryFilter, stockFilter);
        filters.setAlignment(Pos.CENTER_LEFT);

        // product count
        Label productCount = createLabel("", 13, BROWN, false);

        // product list white bg
        VBox productRows = new VBox(0);
        productRows.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 18;"
        );

        // scrollable product list
        ScrollPane scrollPane = new ScrollPane(productRows);
        scrollPane.setFitToWidth(true);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-background: " + WHITE + ";" +
            "-fx-border-color: transparent;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        // product list refresh
        Runnable refreshProducts = () -> displayProducts(
            owner, manager, inventory, managerMode, productRows,
            productCount, searchField, categoryFilter, stockFilter
        );

        // add product button on the right for managers
        if (managerMode) {
            Button addProduct = ButtonStyle.createDashboardButton(
                "+ Add Product", YELLOW, DARK_BROWN
            );

            addProduct.setOnAction(e -> AddProductWindow.show(
                owner, manager, inventory, () -> {
                    refreshCategories(categoryFilter, inventory, categoryFilter.getValue());
                    refreshProducts.run();
                }
            ));

            headingRow.getChildren().add(addProduct);
        }

        // search and filter actions
        searchField.textProperty().addListener((obs, oldValue, newValue) -> refreshProducts.run());
        categoryFilter.setOnAction(e -> refreshProducts.run());
        stockFilter.setOnAction(e -> refreshProducts.run());

        content.getChildren().addAll(headingRow, filters, productCount, createTableHeader(managerMode), scrollPane);
        refreshProducts.run();
        return content;
    }

    // unique product categories
    private static void refreshCategories(ComboBox<String> categoryFilter, Inventory inventory, String selectedCategory) {
        ArrayList<String> categories = new ArrayList<>();
        categories.add("All Categories");

        for (Product product : inventory.getAllProducts()) {
            if (!categories.contains(product.getCategory())) {
                categories.add(product.getCategory());
            }
        }

        // updated category choices
        if (!categoryFilter.getItems().equals(categories)) {
            categoryFilter.getItems().setAll(categories);
        }

        // previously selected category
        if (selectedCategory != null && categories.contains(selectedCategory)) {
            categoryFilter.setValue(selectedCategory);
        } else {
            categoryFilter.setValue("All Categories");
        }
    }

    // table header
    private static HBox createTableHeader(boolean managerMode) {
        // rounded brown header with white text
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 15, 12, 15));
        header.setStyle(
            "-fx-background-color: " + BROWN + ";" +
            "-fx-background-radius: 12;"
        );

        // column names and widths
        Label id = createLabel("Product ID", 13, "white", true);
        id.setPrefWidth(85);

        Label product = createLabel("Product", 13, "white", true);
        product.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(product, Priority.ALWAYS);

        Label category = createLabel("Category", 13, "white", true);
        category.setPrefWidth(115);

        Label price = createLabel("Price", 13, "white", true);
        price.setPrefWidth(100);

        Label stock = createLabel("Stock", 13, "white", true);
        stock.setPrefWidth(55);

        Label status = createLabel("Status", 13, "white", true);
        status.setPrefWidth(105);

        header.getChildren().addAll(id, product, category, price, stock, status);

        // last column based on user role
        if (managerMode) {
            Label actions = createLabel("Actions", 13, "white", true);
            actions.setPrefWidth(235);
            header.getChildren().add(actions);
        } else {
            Label details = createLabel("Details", 13, "white", true);
            details.setPrefWidth(100);
            header.getChildren().add(details);
        }

        return header;
    }

    // display products
    private static void displayProducts(Window owner, Manager manager, Inventory inventory,
            boolean managerMode, VBox productRows, Label productCount,
            TextField searchField, ComboBox<String> categoryFilter, ComboBox<String> stockFilter) {

        productRows.getChildren().clear();
        ArrayList<Product> products = inventory.getAllProducts();

        // current search keyword and filters
        String search = searchField.getText().trim().toLowerCase();
        String selectedCategory = categoryFilter.getValue();
        String selectedStatus = stockFilter.getValue();
        int count = 0;

        // product list refresh after inventory changes
        Runnable refreshProducts = () -> {
            refreshCategories(categoryFilter, inventory, categoryFilter.getValue());
            displayProducts(owner, manager, inventory, managerMode, productRows,
                productCount, searchField, categoryFilter, stockFilter);
        };

        for (Product product : products) {
            // matching product name or ID
            String name = product.getName().toLowerCase();
            String id = product.getProductId().toLowerCase();

            if (!name.contains(search) && !id.contains(search)) {
                continue;
            }

            // matching category
            if (selectedCategory != null && !selectedCategory.equals("All Categories")
                    && !product.getCategory().equalsIgnoreCase(selectedCategory)) {
                continue;
            }

            // available stock and stock status
            int stock = inventory.getTotalStock(product.getProductId());
            String status = getStockStatus(stock);

            if (selectedStatus != null && !selectedStatus.equals("All Statuses")
                    && !status.equals(selectedStatus)) {
                continue;
            }

            // matching product row
            productRows.getChildren().addAll(
                createProductRow(owner, manager, inventory, product, stock,
                    status, managerMode, refreshProducts),
                createDivider()
            );
            count++;
        }

        // product count
        if (count == 1) {
            productCount.setText("1 product");
        } else {
            productCount.setText(count + " products");
        }

        // no matching products
        if (count == 0) {
            Label empty = createLabel("No matching products found.", 14, BROWN, false);
            VBox emptyBox = new VBox(empty);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setPadding(new Insets(50));
            productRows.getChildren().add(emptyBox);
        }
    }

    // product row
    private static HBox createProductRow(Window owner, Manager manager, Inventory inventory,
            Product product, int stock, String status, boolean managerMode, Runnable refreshProducts) {

        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(15));

        // product ID
        Label id = createLabel(product.getProductId(), 13, DARK_BROWN, false);
        id.setPrefWidth(85);

        // product name in bold text, description below in smaller text
        Label name = createLabel(product.getName(), 13, DARK_BROWN, true);
        name.setWrapText(true);
        Label description = createLabel(product.getDescription(), 11, BROWN, false);
        description.setWrapText(true);
        VBox productDetails = new VBox(3, name, description);
        productDetails.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(productDetails, Priority.ALWAYS);

        // product category
        Label category = createLabel(product.getCategory(), 13, DARK_BROWN, false);
        category.setPrefWidth(115);
        category.setWrapText(true);

        // selling price in bold text
        Label price = createLabel(
            String.format("PHP %,.2f", product.getSellingPrice()), 13, DARK_BROWN, true
        );
        price.setPrefWidth(100);

        // available stock
        Label quantity = createLabel(String.valueOf(stock), 13, DARK_BROWN, true);
        quantity.setPrefWidth(55);

        // stock status badge
        Label badge = StatusBadge.create(status);
        HBox statusBox = new HBox(badge);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        statusBox.setPrefWidth(105);

        row.getChildren().addAll(id, productDetails, category, price, quantity, statusBox);

        // brown batches button
        Button batches = ButtonStyle.createCompactButton("Batches", BROWN, "white");
        batches.setOnAction(e -> {
            ProductBatchesWindow.show(row.getScene().getWindow(), inventory, product);
        });

        // manager inventory actions
        if (managerMode) {
            Button edit = ButtonStyle.createCompactButton("Edit", "#EADFC9", DARK_BROWN);
            Button restock = ButtonStyle.createCompactButton("Restock", YELLOW, DARK_BROWN);

            // edit product authorization
            edit.setOnAction(e -> {
                String pin = AuthorizationWindow.show(owner, manager, "Authorize editing this product.");

                if (pin != null) {
                    EditProductWindow.show(owner, manager, inventory, product, pin, refreshProducts);
                }
            });

            // restock authorization
            restock.setOnAction(e -> {
                String pin = AuthorizationWindow.show(owner, manager, "Authorize recording a new delivery.");

                if (pin != null) {
                    RestockWindow.show(owner, manager, inventory, product, pin, refreshProducts);
                }
            });

            // edit, restock and batches buttons
            HBox actions = new HBox(6, edit, restock, batches);
            actions.setAlignment(Pos.CENTER_LEFT);
            actions.setPrefWidth(235);
            row.getChildren().add(actions);
        } else {
            // clerk read-only batch details
            row.getChildren().add(batches);
        }

        return row;
    }

    // stock status
    private static String getStockStatus(int stock) {
        if (stock == 0) {
            return "Out of Stock";
        } else if (stock <= 5) {
            return "Low Stock";
        }

        return "In Stock";
    }

    // yellow rounded dropdown
    private static void styleFilter(ComboBox<String> filter) {
        filter.setPrefHeight(36);
        filter.setStyle(
            "-fx-background-color: " + YELLOW + ";" +
            "-fx-background-radius: 20;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-cursor: hand;"
        );
    }

    // label style
    private static Label createLabel(String text, int size, String color, boolean bold) {
        Label label = new Label(text);

        if (bold) {
            label.setFont(Font.font(FONT, FontWeight.BOLD, size));
        } else {
            label.setFont(Font.font(FONT, FontWeight.NORMAL, size));
        }

        label.setTextFill(Color.web(color));
        return label;
    }

    // thin brown divider
    private static Region createDivider() {
        Region divider = new Region();
        divider.setMinHeight(1);
        divider.setPrefHeight(1);
        divider.setMaxHeight(1);
        divider.setStyle("-fx-background-color: #DCCBAF;");
        return divider;
    }
}