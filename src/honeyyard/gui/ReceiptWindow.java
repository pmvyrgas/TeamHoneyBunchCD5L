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

import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import honeyyard.CashWallet;
import honeyyard.Clerk;
import honeyyard.Inventory;
import honeyyard.Transaction;
import honeyyard.TransactionItem;
import honeyyard.TransactionRecords;
import honeyyard.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.*;

// shared receipt window for the clerk and manager
public class ReceiptWindow {
	
    // receipt window
    public static void show(Window owner, User user, Transaction transaction, Inventory inventory, TransactionRecords records, CashWallet wallet) {
        Stage window = new Stage();
        window.initOwner(owner);
        window.initModality(Modality.WINDOW_MODAL);
        window.initStyle(StageStyle.TRANSPARENT);
        window.setResizable(false);

        // yellow background with rounded corners
        VBox root = new VBox(12);
        root.setPadding(new Insets(20));
        root.setStyle(
            "-fx-background-color: " + YELLOW + ";" +
            "-fx-background-radius: 20;"
        );

        // header with title on the left and close button on the right
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = createLabel("Receipt", 22, DARK_BROWN, true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button close = ButtonStyle.createCloseButton();
        close.setOnAction(e -> window.close());
        close.setCancelButton(true);
        header.getChildren().addAll(title, spacer, close);

        // scrollable receipt with cream background
        VBox receipt = createReceipt(transaction);
        ScrollPane scroll = new ScrollPane(receipt);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-background: " + CREAM + ";"
        );
        VBox.setVgrow(scroll, Priority.ALWAYS);

        // void transaction button
        Button voidButton = ButtonStyle.createDangerButton("Void Transaction");
        voidButton.setMaxWidth(Double.MAX_VALUE);

        // only completed transactions can be voided
        boolean canVoid = Transaction.COMPLETED.equals(transaction.getStatus());

        // clerks can only void their own transactions
        if (user instanceof Clerk &&
            !user.getUsername().equalsIgnoreCase(transaction.getClerkUsername())) {
            canVoid = false;
        }

        voidButton.setVisible(canVoid);
        voidButton.setManaged(canVoid);

        // void authorization and updated receipt
        voidButton.setOnAction(e -> {
            if (authorizeVoid(window, user, transaction, inventory, records, wallet)) {
                scroll.setContent(createReceipt(transaction));
                voidButton.setVisible(false);
                voidButton.setManaged(false);
                NotificationWindow.showSuccess(window, "Transaction Voided",
                    "Refund: " + formatMoney(transaction.getTotalAmount()));
            }
        });

        root.getChildren().addAll(header, scroll, voidButton);

        // window dimensions
        Scene scene = new Scene(root, 400, 540);
        scene.setFill(Color.TRANSPARENT);
        window.setScene(scene);
        window.centerOnScreen();
        window.showAndWait();
    }

    // receipt content
    private static VBox createReceipt(Transaction transaction) {
        // cream receipt
        VBox receipt = new VBox(10);
        receipt.setPadding(new Insets(20));
        receipt.setAlignment(Pos.TOP_CENTER);
        receipt.setStyle("-fx-background-color: " + CREAM + ";");

        // load logo
        ImageView logo = new ImageView();
        InputStream logoFile = ReceiptWindow.class.getResourceAsStream(
            "/honeyyard/source/logo-receipt.png"
        );

        if (logoFile != null) {
            logo.setImage(new Image(logoFile));
        }

        // logo dimensions
        logo.setFitWidth(190);
        logo.setFitHeight(30);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);

        // transaction information
        String date = transaction.getTransactionDate().format(
            DateTimeFormatter.ofPattern("MMMM d, yyyy | h:mm a")
        );

        Label dateLabel = createLabel(date, 12, DARK_BROWN, false);
        Label clerkLabel = createLabel("Clerk: " + transaction.getClerkUsername(), 12, DARK_BROWN, false);
        Label customerLabel = createLabel("Customer: " + transaction.getCustomerName(), 12, DARK_BROWN, false);
        Label idLabel = createLabel("Transaction ID: " + transaction.getTransactionId(), 10, BROWN, false);
        idLabel.setWrapText(true);

        receipt.getChildren().addAll(
            logo, dateLabel, clerkLabel, customerLabel, idLabel, createDivider()
        );

        // void date and authorized user
        if (transaction.getVoidDate() != null) {
            String voidDate = transaction.getVoidDate().format(
                DateTimeFormatter.ofPattern("MMMM d, yyyy | h:mm a")
            );

            Label voidDateLabel = createLabel("Voided on: " + voidDate, 11, BROWN, false);
            Label voidedByLabel = createLabel("Voided by: " + transaction.getVoidedBy(), 11, BROWN, false);
            receipt.getChildren().addAll(voidDateLabel, voidedByLabel);
        }

        // purchased items
        receipt.getChildren().add(createRow("Item", "Amount", true));

        for (TransactionItem item : transaction.getItems()) {
            String name = item.getProduct().getName();
            String quantity = item.getQuantity() + " × " + formatMoney(item.getUnitPrice());

            // product name in bold text, quantity and unit price below
            Label nameLabel = createLabel(name, 13, DARK_BROWN, true);
            nameLabel.setWrapText(true);
            Label quantityLabel = createLabel(quantity, 11, BROWN, false);
            VBox itemDetails = new VBox(3);
            itemDetails.getChildren().addAll(nameLabel, quantityLabel);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            // item subtotal in bold brown text
            Label subtotal = createLabel(formatMoney(item.calculateSubtotal()), 13, DARK_BROWN, true);

            // item details on the left, subtotal on the right
            HBox itemRow = new HBox(10);
            itemRow.setAlignment(Pos.CENTER_LEFT);
            itemRow.getChildren().addAll(itemDetails, spacer, subtotal);
            receipt.getChildren().add(itemRow);
        }

        // payment summary
        receipt.getChildren().addAll(
            createDivider(),
            createRow("Total", formatMoney(transaction.getTotalAmount()), true),
            createRow("Amount received", formatMoney(transaction.getAmountPaid()), false),
            createRow("Change", formatMoney(transaction.getChange()), false),
            createDivider()
        );

        // transaction status badge
        Label status = StatusBadge.create(transaction.getStatus());
        receipt.getChildren().add(status);

        // refund amount in red text for voided transactions
        if (transaction.isVoided()) {
            Label refund = createLabel(
                "Refund: " + formatMoney(transaction.getTotalAmount()),
                12, "#992417", false
            );
            receipt.getChildren().add(refund);
        }

        return receipt;
    }

    // void authorization
    private static boolean authorizeVoid(Window owner, User user, Transaction transaction, Inventory inventory, TransactionRecords records, CashWallet wallet) {
        // pin authorization with refund amount
        String pin = AuthorizationWindow.show(owner, user,
            "Void transaction - Refund: " + formatMoney(transaction.getTotalAmount()));

        if (pin == null) {
            return false;
        }

        try {
            // backend void authorization, refund and stock restoration
            user.authorizeVoid(pin, transaction.getTransactionId(), inventory, records, wallet);
            return true;
        } catch (SecurityException | IllegalArgumentException | IllegalStateException ex) {
            NotificationWindow.showError(owner, "Unable to Void", ex.getMessage());
            return false;
        }
    }

    // receipt row
    private static HBox createRow(String text, String amount, boolean bold) {
        // title on the left, amount on the right
        Label title = createLabel(text, 13, DARK_BROWN, bold);
        Label value = createLabel(amount, 13, DARK_BROWN, bold);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().addAll(title, spacer, value);
        return row;
    }

    // label style
    private static Label createLabel(String text, int size, String color, boolean bold) {
        Label label = new Label(text);
        if (bold) {
            label.setFont(Font.font(FONT, FontWeight.BOLD, size));
        } else {
            label.setFont(Font.font(FONT, size));
        }
        label.setTextFill(Color.web(color));
        return label;
    }

    // thin brown divider
    private static Region createDivider() {
        Region line = new Region();
        line.setMinHeight(1);
        line.setPrefHeight(1);
        line.setStyle("-fx-background-color: #DCCBAF;");
        return line;
    }

    // money format
    private static String formatMoney(double amount) {
        return String.format("PHP %,.2f", amount);
    }
}