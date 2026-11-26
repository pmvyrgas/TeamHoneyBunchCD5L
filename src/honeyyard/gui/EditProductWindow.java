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

// editing of existing product details
public class EditProductWindow {

    // edit product window
    public static void show(Window owner, Manager manager, Inventory inventory,
            Product product, String pin, Runnable onSuccess) {
        Stage dialog = new Stage();

        if (owner != null) {
            dialog.initOwner(owner);
        }

        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setResizable(false);

        // white background with rounded yellow border
        VBox root = new VBox(11);
        root.setPadding(new Insets(25));
        root.setStyle(
            "-fx-background-color: " + YELLOW + ", white;" +
            "-fx-background-insets: 0, 10;" +
            "-fx-background-radius: 22, 14;"
        );

        // heading and product id
        Label heading = new Label("Edit Product");
        heading.setFont(Font.font(FONT, FontWeight.BOLD, 21));
        heading.setTextFill(Color.web(DARK_BROWN));

        Label idLabel = new Label("Product ID: " + product.getProductId()
            + " (cannot be changed)");
        idLabel.setFont(Font.font(FONT, 12));
        idLabel.setTextFill(Color.web(BROWN));

        // existing product name
        TextField nameField = createField(product.getName());

        // default categories, same as the add product window
        ObservableList<String> categories = FXCollections.observableArrayList(
            "Honey", "Food & Drinks", "Personal Care", "Beeswax", "Wellness"
        );

        // current category is added if it is not one of the defaults
        String currentCategory = product.getCategory();
        boolean hasCurrent = false;

        for (String category : categories) {
            if (category.equalsIgnoreCase(currentCategory)) {
                hasCurrent = true;
            }
        }

        if (!hasCurrent) {
            categories.add(currentCategory);
        }

        // category dropdown with the current category selected
        ComboBox<String> categoryComboBox = new ComboBox<>(categories);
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

        for (String category : categories) {
            if (category.equalsIgnoreCase(currentCategory)) {
                categoryComboBox.getSelectionModel().select(category);
            }
        }

        // small beige new category button, same height as the dropdown
        Button newCategoryBtn = ButtonStyle.createDialogButton("+ New", BEIGE, DARK_BROWN);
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

        // new category popup from the add product window
        newCategoryBtn.setOnAction(e -> {
            String newCat = AddProductWindow.showNewCategoryDialog(dialog);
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

        // existing product description
        TextArea descriptionArea = new TextArea(product.getDescription());
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setWrapText(true);
        descriptionArea.setStyle(
            "-fx-control-inner-background: " + CREAM + ";" +
            "-fx-background-color: " + CREAM + ";" +
            "-fx-border-color: " + BEIGE + ";" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;"
        );

        // existing selling price
        TextField priceField = createField(String.valueOf(product.getSellingPrice()));

        // cancel and save buttons
        Button cancel = ButtonStyle.createDialogButton("Cancel", BEIGE, DARK_BROWN);
        Button save = ButtonStyle.createDialogButton("Save Changes", DARK_BROWN, "white");

        cancel.setCancelButton(true);
        save.setDefaultButton(true);
        cancel.setOnAction(e -> dialog.close());

        // product update
        save.setOnAction(e -> {
            try {
                // updated product details
                String name = nameField.getText();
                String category = categoryComboBox.getValue();
                String description = descriptionArea.getText();
                String priceText = priceField.getText().trim();

                // selling price validation
                if (priceText.isEmpty()) {
                    throw new IllegalArgumentException("Please enter a selling price.");
                }

                double price = Double.parseDouble(priceText);

                // confirmation of product changes
                if (!ConfirmationWindow.show(dialog, "Save Product Changes",
                        "Are you sure you want to update " + product.getName() + "?")) {
                    return;
                }

                // backend product update and data saving
                inventory.updateProduct(manager, pin, product.getProductId(),
                    name, category, description, price);
                inventory.saveData();

                dialog.close();

                // success notification and product list refresh
                javafx.application.Platform.runLater(() -> {
                    NotificationWindow.showSuccess(owner, "Product Updated",
                        product.getName() + " was updated successfully.");

                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                });

            } catch (NumberFormatException ex) {
                NotificationWindow.showError(dialog, "Cannot Update Product",
                    "Selling price must be a valid number.");
            } catch (Exception ex) {
                NotificationWindow.showError(dialog, "Cannot Update Product", ex.getMessage());
            }
        });

        // centered buttons
        HBox buttons = new HBox(10, cancel, save);
        buttons.setAlignment(Pos.CENTER);

        // product editing form
        root.getChildren().addAll(
            heading, idLabel,
            labeled("Product Name", nameField),
            labeled("Category", categoryBox),
            labeled("Description", descriptionArea),
            labeled("Selling Price (PHP)", priceField),
            buttons
        );

        // window dimensions
        Scene scene = new Scene(root, 430, 500);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();
    }

    // rounded cream text field with beige border
    private static TextField createField(String value) {
        TextField field = new TextField(value);
        field.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-border-color: " + BEIGE + ";" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-padding: 8 10;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;"
        );
        return field;
    }

    // bold brown label above the input field
    private static VBox labeled(String text, javafx.scene.Node control) {
        Label label = new Label(text);
        label.setFont(Font.font(FONT, FontWeight.BOLD, 12));
        label.setTextFill(Color.web(DARK_BROWN));
        return new VBox(4, label, control);
    }
}