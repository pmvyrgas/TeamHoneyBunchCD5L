package honeyyard.gui;

import static honeyyard.gui.Theme.*;

import honeyyard.Clerk;
import honeyyard.Transaction;
import honeyyard.TransactionItem;
import honeyyard.TransactionRecords;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

// sales overview window of a single clerk, opened from the clerks screen
public class ClerkOverviewWindow {

    // clerk overview window
    public static void show(Window owner, Clerk clerk, TransactionRecords transactionRecords) {
        Stage dialog = new Stage();

        // dialog stays on top of the clerks screen
        if (owner != null) {
            dialog.initOwner(owner);
        }

        // blocks the window behind it until closed
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setResizable(false);

        // white background with rounded yellow border
        VBox root = new VBox(15);
        root.setPadding(new Insets(26));
        root.setStyle(
            "-fx-background-color: " + YELLOW + ", white;" +
            "-fx-background-insets: 0, 10;" +
            "-fx-background-radius: 22, 14;"
        );

        // heading and subtitle
        Label heading = new Label("Clerk Overview: " + clerk.getUsername());
        heading.setFont(Font.font(FONT, FontWeight.BOLD, 24));
        heading.setTextFill(Color.web(DARK_BROWN));

        Label subtitle = new Label("Overall performance and transaction history summary.");
        subtitle.setFont(Font.font(FONT, 14));
        subtitle.setTextFill(Color.web(BROWN));

        // all transactions of the clerk, both completed and voided
        List<Transaction> allTransactions = transactionRecords.getTransactionByClerk(clerk.getUsername());
        
        // sales and void totals
        double totalSales = 0.0;
        int completedTransactionsCount = 0;
        int totalUnitsSold = 0;
        int voidedCount = 0;
        double totalRefundedAmount = 0.0;

        // today's sales and voids, same logic as the dashboards
        double todaySales = 0.0;
        int todayCount = 0;
        int voidedToday = 0;
        double refundedToday = 0.0;
        LocalDate today = LocalDate.now();

        for (Transaction tx : allTransactions) {
            if (Transaction.COMPLETED.equals(tx.getStatus()) && tx.getTransactionDate().toLocalDate().equals(today)) {
                todaySales += tx.getTotalAmount();
                todayCount++;
            }

            if (tx.isVoided() && tx.getVoidDate() != null && tx.getVoidDate().toLocalDate().equals(today)) {
                voidedToday++;
                refundedToday += tx.getTotalAmount();
            }
        }

        // overall totals, voided transactions count as refunds and completed ones count as sales
        for (Transaction tx : allTransactions) {
            if (tx.isVoided()) {
                voidedCount++;
                totalRefundedAmount += tx.getTotalAmount();
            } else if (Transaction.COMPLETED.equals(tx.getStatus())) {
                completedTransactionsCount++;
                totalSales += tx.getTotalAmount();
                for (TransactionItem item : tx.getItems()) {
                    totalUnitsSold += item.getQuantity();
                }
            }
        }

        // three column grid of summary boxes
        GridPane statsGrid = new GridPane();
        statsGrid.setHgap(15);
        statsGrid.setVgap(10);
        statsGrid.setPadding(new Insets(5, 0, 5, 0));
        
        // today's statistics
        statsGrid.add(createStatBox("Today's Sales", MySalesScreen.formatMoney(todaySales), YELLOW, DARK_BROWN), 0, 0);
        statsGrid.add(createStatBox("Transactions Today", String.valueOf(todayCount), YELLOW, DARK_BROWN), 1, 0);
        statsGrid.add(createStatBox("Voided Today", voidedToday + " (" + MySalesScreen.formatMoney(refundedToday) + ")", ORANGE, DARK_BROWN), 2, 0);

        // overall statistics
        statsGrid.add(createStatBox("Overall Total Sales", MySalesScreen.formatMoney(totalSales), BROWN, "white"), 0, 1);
        statsGrid.add(createStatBox("Total Transactions", String.valueOf(completedTransactionsCount), BROWN, "white"), 1, 1);
        statsGrid.add(createStatBox("Units Sold", String.valueOf(totalUnitsSold), BROWN, "white"), 2, 1);
        statsGrid.add(createStatBox("Voided Transactions", String.valueOf(voidedCount), BROWN, "white"), 0, 2);
        statsGrid.add(createStatBox("Total Refunded (Void)", MySalesScreen.formatMoney(totalRefundedAmount), BROWN, "white"), 1, 2);

        // transaction history title
        Label historyTitle = new Label("Overall Transaction History");
        historyTitle.setFont(Font.font(FONT, FontWeight.BOLD, 16));
        historyTitle.setTextFill(Color.web(DARK_BROWN));

        // cream list of transactions
        VBox historyList = new VBox(10);
        historyList.setPadding(new Insets(8));
        historyList.setStyle("-fx-background-color: " + CREAM + "; -fx-background-radius: 8;");

        // message when the clerk has no transactions yet
        if (allTransactions.isEmpty()) {
            Label emptyLbl = new Label("No transactions recorded yet.");
            emptyLbl.setFont(Font.font(FONT, 14));
            emptyLbl.setTextFill(Color.web(DARK_BROWN));
            historyList.getChildren().add(emptyLbl);
        } else {
            // white box for each transaction
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a");
            for (Transaction tx : allTransactions) {
                VBox transactionBox = new VBox(6);
                transactionBox.setPadding(new Insets(10, 12, 10, 12));
                transactionBox.setStyle(
                    "-fx-background-color: white;" +
                    "-fx-border-color: " + BEIGE + ";" +
                    "-fx-border-radius: 8;" +
                    "-fx-background-radius: 8;"
                );

                // transaction ID on the left, status badge on the right
                HBox topRow = new HBox();
                topRow.setAlignment(Pos.CENTER_LEFT);

                Label idLabel = new Label("ID: " + tx.getTransactionId());
                idLabel.setFont(Font.font(FONT, FontWeight.BOLD, 14));
                idLabel.setTextFill(Color.web(DARK_BROWN));

                HBox spacer = new HBox();
                HBox.setHgrow(spacer, Priority.ALWAYS);

                Label statusLabel = StatusBadge.create(tx.getStatus());

                topRow.getChildren().addAll(idLabel, spacer, statusLabel);

                // date, total amount, and number of different products in the sale
                Label dateLabel = new Label("Date: " + tx.getTransactionDate().format(formatter));
                dateLabel.setFont(Font.font(FONT, 14));
                dateLabel.setTextFill(Color.web(DARK_BROWN));

                Label amountLabel = new Label("Total Amount: " + MySalesScreen.formatMoney(tx.getTotalAmount()) +
                    " (" + tx.getItems().size() + " items)");
                amountLabel.setFont(Font.font(FONT, FontWeight.BOLD, 15));
                amountLabel.setTextFill(Color.web(DARK_BROWN));

                transactionBox.getChildren().addAll(topRow, dateLabel, amountLabel);
                historyList.getChildren().add(transactionBox);
            }
        }

        // scrollable transaction history with hidden scrollbars
        ScrollPane historyScroll = new ScrollPane(historyList);
        historyScroll.setPrefHeight(300);
        VBox.setVgrow(historyScroll, Priority.ALWAYS);
        historyScroll.setFitToWidth(true);
        historyScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        historyScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        historyScroll.setStyle(
            "-fx-background: " + CREAM + ";" +
            "-fx-background-color: " + CREAM + ";" +
            "-fx-border-color: " + BEIGE + ";" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;"
        );

        // close button, enter also closes
        Button closeBtn = ButtonStyle.createDialogButton("Close", DARK_BROWN, "white");
        closeBtn.setDefaultButton(true);
        closeBtn.setOnAction(e -> dialog.close());

        // centered close button at the bottom
        VBox buttonsBox = new VBox(closeBtn);
        buttonsBox.setAlignment(Pos.CENTER);
        buttonsBox.setPadding(new Insets(5, 0, 0, 0));

        // overview layout
        root.getChildren().addAll(heading, subtitle, statsGrid, historyTitle, historyScroll, buttonsBox);

        // window dimensions
        Scene scene = new Scene(root, 860, 800);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();
        
        // no auto-focus highlight when the window opens
        javafx.application.Platform.runLater(root::requestFocus);

        dialog.showAndWait();
    }

    // summary box with its background and text color
    private static VBox createStatBox(String labelText, String valueText, String background, String textColor) {
        VBox box = new VBox(4);
        box.setPadding(new Insets(12, 14, 12, 14));
        box.setStyle(
            "-fx-background-color: " + background + ";" +
            "-fx-background-radius: 10;"
        );
        box.setMinWidth(245);

        // label on top in smaller text, value below in bold
        Label lbl = new Label(labelText);
        lbl.setFont(Font.font(FONT, 14));
        lbl.setTextFill(Color.web(textColor));

        Label val = new Label(valueText);
        val.setFont(Font.font(FONT, FontWeight.BOLD, 20));
        val.setTextFill(Color.web(textColor));

        box.getChildren().addAll(lbl, val);
        return box;
    }
}