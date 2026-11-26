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

import java.time.LocalDate;
import honeyyard.Inventory;
import honeyyard.Manager;
import honeyyard.Product;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

// recording of new deliveries as product batches
public class RestockWindow {

    // restock window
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
        VBox root = new VBox(13);
        root.setPadding(new Insets(25));
        root.setStyle(
            "-fx-background-color: " + YELLOW + ", white;" +
            "-fx-background-insets: 0, 10;" +
            "-fx-background-radius: 22, 14;"
        );

        // heading and product details
        Label heading = new Label("Record New Delivery");
        heading.setFont(Font.font(FONT, FontWeight.BOLD, 21));
        heading.setTextFill(Color.web(BROWN));

        Label productLabel = new Label(product.getName() + " (" + product.getProductId() + ")");
        productLabel.setFont(Font.font(FONT, 13));
        productLabel.setTextFill(Color.web(BROWN));

        // quantity received
        TextField quantityField = createField("Enter quantity received");

        // delivery date, current date by default
        DatePicker deliveryDate = new DatePicker(LocalDate.now());
        deliveryDate.setMaxWidth(Double.MAX_VALUE);

        // expiration date
        DatePicker expirationDate = new DatePicker();
        expirationDate.setPromptText("Select expiration date");
        expirationDate.setMaxWidth(Double.MAX_VALUE);

        // no expiration date checkbox
        CheckBox noExpiration = new CheckBox("No expiration date");
        noExpiration.setFont(Font.font(FONT, 12));
        noExpiration.setTextFill(Color.web(DARK_BROWN));

        // disabled expiration field for non-expiring batches
        noExpiration.setOnAction(e -> {
            if (noExpiration.isSelected()) {
                expirationDate.setValue(null);
                expirationDate.setDisable(true);
            } else {
                expirationDate.setDisable(false);
            }
        });

        // cancel and record delivery buttons
        Button cancel = ButtonStyle.createDialogButton("Cancel", "#EADFC9", DARK_BROWN);
        Button record = ButtonStyle.createDialogButton("Record Delivery", DARK_BROWN, "white");

        cancel.setCancelButton(true);
        record.setDefaultButton(true);
        cancel.setOnAction(e -> dialog.close());

        // delivery registration
        record.setOnAction(e -> {
            try {
                // quantity validation
                String quantityText = quantityField.getText().trim();

                if (quantityText.isEmpty()) {
                    throw new IllegalArgumentException("Please enter the quantity received.");
                }

                int quantity = Integer.parseInt(quantityText);

                if (quantity <= 0) {
                    throw new IllegalArgumentException("Quantity must be at least 1.");
                }

                // selected delivery and expiration dates
                LocalDate receivedDate = deliveryDate.getValue();
                LocalDate expiryDate = expirationDate.getValue();

                // delivery date validation
                if (receivedDate == null) {
                    throw new IllegalArgumentException("Please enter the delivery date.");
                }

                if (receivedDate.isAfter(LocalDate.now())) {
                    throw new IllegalArgumentException("Delivery date cannot be in the future.");
                }

                // expiration date validation
                if (noExpiration.isSelected()) {
                    expiryDate = null;
                } else {
                    if (expiryDate == null) {
                        throw new IllegalArgumentException(
                            "Please enter the expiration date or select No expiration date."
                        );
                    }

                    if (expiryDate.isBefore(receivedDate)) {
                        throw new IllegalArgumentException(
                            "Expiration date cannot be earlier than the delivery date."
                        );
                    }

                    if (expiryDate.isBefore(LocalDate.now())) {
                        throw new IllegalArgumentException(
                            "Cannot record delivery. The batch has already expired."
                        );
                    }
                }

                // delivery confirmation
                if (!ConfirmationWindow.show(dialog, "Confirm New Delivery",
                        "Record " + quantity + " units for " + product.getName() + "?")) {
                    return;
                }

                // backend batch registration and data saving
                inventory.addBatch(manager, pin, product.getProductId(),
                    quantity, receivedDate, expiryDate);
                inventory.saveData();

                dialog.close();

                // success notification and product list refresh
                javafx.application.Platform.runLater(() -> {
                    NotificationWindow.showSuccess(owner, "Delivery Recorded",
                        quantity + " units were added as a new batch for " + product.getName() + ".");

                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                });

            } catch (NumberFormatException ex) {
                NotificationWindow.showError(dialog, "Cannot Record Delivery",
                    "Quantity must be a whole number.");
            } catch (Exception ex) {
                NotificationWindow.showError(dialog, "Cannot Record Delivery", ex.getMessage());
            }
        });

        // centered buttons
        HBox buttons = new HBox(10, cancel, record);
        buttons.setAlignment(Pos.CENTER);

        // delivery form
        root.getChildren().addAll(
            heading, productLabel,
            labeled("Quantity Received", quantityField),
            labeled("Delivery Date", deliveryDate),
            labeled("Expiration Date", expirationDate),
            noExpiration, buttons
        );

        // window dimensions
        Scene scene = new Scene(root, 430, 420);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();
    }

    // rounded cream text field with beige border
    private static TextField createField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-border-color: #EADFC9;" +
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