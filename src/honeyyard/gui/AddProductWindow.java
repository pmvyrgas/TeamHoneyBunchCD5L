package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import honeyyard.Inventory;
import honeyyard.Manager;
import honeyyard.Product;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

public class AddProductWindow {

    // add product window
    public static void show(Window owner, Manager manager, Inventory inventory, Runnable onSuccess) {
        Stage dialog = new Stage();

        // dialog stays on top of the screen that opened it
        if (owner != null) {
            dialog.initOwner(owner);
        }

        // blocks the window behind it until closed, no default title bar so the rounded border shows
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setResizable(false);

        // white background with rounded yellow border
        VBox root = new VBox(12);
        root.setPadding(new Insets(26, 26, 40, 26));
        root.setStyle(
            "-fx-background-color: " + YELLOW + ", white;" +
            "-fx-background-insets: 0, 10;" +
            "-fx-background-radius: 22, 14;"
        );

        // heading and subtitle
        Label heading = new Label("Add New Product");
        heading.setFont(Font.font(FONT, FontWeight.BOLD, 21));
        heading.setTextFill(Color.web(DARK_BROWN));

        Label subtitle = new Label("Registers a new product with an initial stock of 0.");
        subtitle.setFont(Font.font(FONT, 13));
        subtitle.setTextFill(Color.web(BROWN));

        // automatically assigned product id
        TextField idField = createField("Automatically assigned");
        idField.setText(inventory.nextProductId());
        idField.setEditable(false);

        // product name
        TextField nameField = createField("e.g., Wildflower Honey 500g");

        // default categories
        ObservableList<String> categories = FXCollections.observableArrayList(
            "Honey", "Food & Drinks", "Personal Care", "Beeswax", "Wellness"
        );
        
        // category dropdown with the first category selected
        ComboBox<String> categoryComboBox = new ComboBox<>(categories);
        categoryComboBox.setPromptText("Select category");
        categoryComboBox.getSelectionModel().selectFirst();
        categoryComboBox.setMaxWidth(Double.MAX_VALUE);
        categoryComboBox.setPrefHeight(34);
        categoryComboBox.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-border-color: " + BEIGE + ";" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;"
        );

        // small beige new category button
        Button newCategoryBtn = ButtonStyle.createDialogButton("+ NEW", BEIGE, DARK_BROWN);
        newCategoryBtn.setPrefSize(80, 34);
        newCategoryBtn.setMinWidth(80);
        newCategoryBtn.setStyle(
            "-fx-background-color: " + BEIGE + ";" +
            "-fx-text-fill: " + DARK_BROWN + ";" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 12px;" +
            "-fx-font-weight: bold;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;"
        );
        
        // new category popup
        newCategoryBtn.setOnAction(e -> {
            String newCat = showNewCategoryDialog(dialog);
            if (newCat != null && !newCat.trim().isEmpty()) {
                String trimmed = newCat.trim();

                // existing category with the same name, case insensitive
                String existing = null;

                for (String category : categories) {
                    if (category.equalsIgnoreCase(trimmed)) {
                        existing = category;
                    }
                }

                // new category is added and selected, otherwise the existing one is selected
                if (existing == null) {
                    categories.add(trimmed);
                    categoryComboBox.getSelectionModel().select(trimmed);
                } else {
                    categoryComboBox.getSelectionModel().select(existing);
                }
            }
        });

        // dropdown on the left taking the remaining width, new category button on the right
        HBox categoryBox = new HBox(8, categoryComboBox, newCategoryBtn);
        categoryBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(categoryComboBox, Priority.ALWAYS);

        // product description
        TextArea descArea = new TextArea();
        descArea.setPromptText("Short product description...");
        descArea.setPrefRowCount(3);
        descArea.setWrapText(true);
        descArea.setStyle(
            "-fx-control-inner-background: " + CREAM + ";" +
            "-fx-background-color: " + CREAM + ";" +
            "-fx-border-color: " + BEIGE + ";" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;"
        );

        // selling price
        TextField priceField = createField("e.g., 350.00");

        // cancel and add product buttons
        Button cancelBtn = ButtonStyle.createDialogButton("Cancel", BEIGE, DARK_BROWN);
        Button addBtn = ButtonStyle.createDialogButton("Add Product", DARK_BROWN, "white");

        // esc cancels, enter adds the product
        cancelBtn.setCancelButton(true);
        addBtn.setDefaultButton(true);
        cancelBtn.setOnAction(e -> dialog.close());

        // product registration
        addBtn.setOnAction(e -> {
            try {
                // selling price validation
                String priceText = priceField.getText().trim();

                if (priceText.isEmpty()) {
                    throw new IllegalArgumentException("Please enter a selling price.");
                }

                // price text converted to a number
                double price = Double.parseDouble(priceText);

                // category validation
                String selectedCategory = categoryComboBox.getValue();

                if (selectedCategory == null || selectedCategory.isEmpty()) {
                    throw new IllegalArgumentException("Please select or enter a category.");
                }

                // new product with validated details
                Product newProduct = new Product(
                    idField.getText(),
                    nameField.getText(),
                    selectedCategory,
                    descArea.getText(),
                    price
                );

                // manager authorization
                String pin = AuthorizationWindow.show(dialog, manager, "Authorize adding this product.");

                // registration stops if the authorization window is closed
                if (pin == null) {
                    return;
                }

                // backend product registration and data saving
                inventory.addProduct(manager, pin, newProduct);
                inventory.saveData();

                // add product window closes before the success message
                dialog.close();

                // success notification and product list refresh
                javafx.application.Platform.runLater(() -> {
                    NotificationWindow.showSuccess(owner, "Product Added",
                        newProduct.getName() + " (" + newProduct.getProductId() + ") was added.");

                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                });

            } catch (NumberFormatException ex) {
                // price that is not a valid number
                NotificationWindow.showError(dialog, "Cannot Add Product",
                    "Selling price must be a valid number.");
            } catch (Exception ex) {
                // other errors from the validation or the backend
                NotificationWindow.showError(dialog, "Cannot Add Product", ex.getMessage());
            }
        });

        // centered buttons
        HBox buttons = new HBox(10, cancelBtn, addBtn);
        buttons.setAlignment(Pos.CENTER);
        buttons.setPadding(new Insets(6, 0, 0, 0));

        // product form
        root.getChildren().addAll(
            heading, subtitle,
            labeled("Product ID", idField),
            labeled("Product Name", nameField),
            labeled("Category", categoryBox),
            labeled("Description", descArea),
            labeled("Selling Price (PHP)", priceField),
            buttons
        );

        // window dimensions
        Scene scene = new Scene(root, 430, 610);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();
    }

    // new category popup, also used by the edit product window
    static String showNewCategoryDialog(Window owner) {
    	Stage dialog = new Stage();

        // popup stays on top of the add product window
        if (owner != null) {
            dialog.initOwner(owner);
        }

        // blocks the window behind it until closed, no default title bar so the rounded border shows
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setResizable(false);

        // white background with rounded yellow border
        VBox root = new VBox(12);
        root.setPadding(new Insets(24, 24, 30, 24));
        root.setStyle(
            "-fx-background-color: " + YELLOW + ", white;" +
            "-fx-background-insets: 0, 10;" +
            "-fx-background-radius: 22, 14;"
        );

        // heading and subtitle
        Label heading = new Label("Add New Category");
        heading.setFont(Font.font(FONT, FontWeight.BOLD, 18));
        heading.setTextFill(Color.web(DARK_BROWN));

        Label subtitle = new Label("Enter the name of the new product category.");
        subtitle.setFont(Font.font(FONT, 12));
        subtitle.setTextFill(Color.web(BROWN));

        // category name input
        TextField categoryInput = createField("e.g., Organic Teas");

        // cancel and save buttons
        Button cancelBtn = ButtonStyle.createDialogButton("Cancel", BEIGE, DARK_BROWN);
        Button saveBtn = ButtonStyle.createDialogButton("Save", DARK_BROWN, "white");
        
        // esc cancels, enter saves
        cancelBtn.setCancelButton(true);
        saveBtn.setDefaultButton(true);

        // entered category, stays null if the popup is cancelled
        // stored in an array so the save button's lambda can update it
        String[] result = {null};

        cancelBtn.setOnAction(e -> dialog.close());

        // category name is saved and the popup closes once text is entered
        saveBtn.setOnAction(e -> {
            String text = categoryInput.getText().trim();
            if (!text.isEmpty()) {
                result[0] = text;
                dialog.close();
            }
        });

        // centered buttons
        HBox buttons = new HBox(10, cancelBtn, saveBtn);
        buttons.setAlignment(Pos.CENTER);
        buttons.setPadding(new Insets(4, 0, 0, 0));

        // popup form
        root.getChildren().addAll(
            heading, subtitle,
            labeled("Category Name", categoryInput),
            buttons
        );

        // popup dimensions
        Scene scene = new Scene(root, 360, 260);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();

        // entered category after the popup closes
        return result[0];
    }

    // rounded cream text field with beige border
    private static TextField createField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-border-color: " + BEIGE + ";" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-padding: 8 10;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;"
        );
        return tf;
    }

    // bold brown label above the input field
    private static VBox labeled(String text, javafx.scene.Node control) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font(FONT, FontWeight.BOLD, 12));
        lbl.setTextFill(Color.web(DARK_BROWN));
        return new VBox(4, lbl, control);
    }
}
