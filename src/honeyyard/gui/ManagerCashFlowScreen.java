package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

import honeyyard.CashEntry;
import honeyyard.CashWallet;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

// cash flow screen with the wallet balance, today's sales and refunds, and all cash entries
public class ManagerCashFlowScreen {

    // cash flow screen
    public static VBox createContent(CashWallet wallet) {
        VBox content = new VBox(18);
        content.setPadding(new Insets(30, 40, 30, 40));
        content.setStyle("-fx-background-color: " + CREAM + ";");

        // title and subtitle, same sizes as the sales screen
        Label title = MySalesScreen.createLabel("Cash Flow", 40, DARK_BROWN, true);
        Label subtitle = MySalesScreen.createLabel(
            "Monitor the shared cash wallet balance, daily sales, and refunds.",
            14, BROWN, false
        );
        VBox heading = new VBox(4, title, subtitle);

        // summary cards: cash balance, today's sales, today's refunds
        HBox summaryRow = createSummaryRow(wallet);

        // search field for reference ID, same style as the sales screen
        TextField searchField = ManagerSalesScreen.createSearchField("Search reference ID");

        // date picker for filtering by date
        DatePicker dateFilter = new DatePicker();
        dateFilter.setPromptText("Filter by date");
        dateFilter.setPrefWidth(170);
        ManagerSalesScreen.styleDatePicker(dateFilter);

        // small clear date link under the date picker, shown only when a date is picked
        Button clearDateBtn = ManagerSalesScreen.createClearDateLink();
        VBox dateBox = new VBox(dateFilter, clearDateBtn);

        // yellow type filter dropdown
        ComboBox<String> typeFilter = new ComboBox<>();
        typeFilter.getItems().addAll("All", "Sale", "Refund");
        typeFilter.setValue("All");
        ManagerSalesScreen.styleFilter(typeFilter);

        // filter bar
        HBox filters = new HBox(10, searchField, dateBox, typeFilter);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.setPadding(new Insets(0, 0, 6, 0));

        // white list for the cash entry rows
        VBox entriesList = new VBox(0);
        entriesList.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 18;"
        );

        // scrollable list with hidden scrollbars
        ScrollPane scroll = new ScrollPane(entriesList);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-background: " + WHITE + ";" +
            "-fx-border-color: transparent;"
        );
        VBox.setVgrow(scroll, Priority.ALWAYS);

        // table header and the scrollable list, same spacing as the sales screen
        VBox table = new VBox(10, createTableHeader(), scroll);
        VBox.setVgrow(table, Priority.ALWAYS);

        // cash entries list refresh
        Runnable refreshList = () -> displayEntries(
            entriesList,
            wallet,
            searchField.getText(),
            dateFilter.getValue(),
            typeFilter.getValue()
        );

        // search and filter actions
        searchField.textProperty().addListener((obs, oldVal, newVal) -> refreshList.run());
        typeFilter.setOnAction(e -> refreshList.run());

        // clear date link shown only when a date is picked
        dateFilter.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasDate = newVal != null;
            clearDateBtn.setVisible(hasDate);

            // unmanaged nodes are not sized by the layout, so the link sizes itself to fit its text
            clearDateBtn.autosize();
            refreshList.run();
        });
        clearDateBtn.setOnAction(e -> dateFilter.setValue(null));

        // all cash entries on first load
        refreshList.run();

        content.getChildren().addAll(heading, summaryRow, filters, table);
        return content;
    }

    // cash balance, today's sales, and today's refunds cards
    private static HBox createSummaryRow(CashWallet wallet) {
        HBox row = new HBox(16);

        double todaySalesTotal = 0.0;
        int todaySalesCount = 0;
        double todayRefundsTotal = 0.0;
        int todayRefundsCount = 0;
        LocalDate today = LocalDate.now();

        // today's sale and refund totals
        for (CashEntry entry : wallet.getCashEntries()) {
            if (entry.getDateTime() != null && entry.getDateTime().toLocalDate().equals(today)) {
                if ("SALE".equalsIgnoreCase(entry.getType())) {
                    todaySalesTotal += entry.getAmount();
                    todaySalesCount++;
                } else if ("REFUND".equalsIgnoreCase(entry.getType())) {
                    todayRefundsTotal += entry.getAmount();
                    todayRefundsCount++;
                }
            }
        }

        // singular or plural notes for the sales and refunds cards
        String salesNote;

        if (todaySalesCount == 1) {
            salesNote = "1 sale recorded today";
        } else {
            salesNote = todaySalesCount + " sales recorded today";
        }

        String refundsNote;

        if (todayRefundsCount == 1) {
            refundsNote = "1 refund recorded today";
        } else {
            refundsNote = todayRefundsCount + " refunds recorded today";
        }

        // white bordered cash balance card, same as the sales screen's refunded card
        VBox balanceCard = ManagerSalesScreen.createSummaryCard(
            "Cash Balance",
            MySalesScreen.formatMoney(wallet.getBalance()),
            "Shared cash wallet",
            WHITE
        );
        ManagerSalesScreen.styleBorderedCard(balanceCard);

        // yellow today's sales card
        VBox salesCard = ManagerSalesScreen.createSummaryCard(
            "Today's Sales",
            MySalesScreen.formatMoney(todaySalesTotal),
            salesNote,
            YELLOW
        );

        // orange today's refunds card
        VBox refundsCard = ManagerSalesScreen.createSummaryCard(
            "Today's Refunds",
            MySalesScreen.formatMoney(todayRefundsTotal),
            refundsNote,
            ORANGE
        );

        // cards expand with the window
        HBox.setHgrow(balanceCard, Priority.ALWAYS);
        HBox.setHgrow(salesCard, Priority.ALWAYS);
        HBox.setHgrow(refundsCard, Priority.ALWAYS);

        row.getChildren().addAll(balanceCard, salesCard, refundsCard);
        return row;
    }

    // rounded brown table header
    private static HBox createTableHeader() {
        HBox header = new HBox(12);
        header.setPadding(new Insets(12, 18, 12, 18));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle(
            "-fx-background-color: " + BROWN + ";" +
            "-fx-background-radius: 12;"
        );

        // amount column on the far right
        Label amountHeader = MySalesScreen.createColumn("Amount", 160, "white", true);
        amountHeader.setAlignment(Pos.CENTER_RIGHT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // column names and widths
        header.getChildren().addAll(
            MySalesScreen.createColumn("Date and Time", 190, "white", true),
            MySalesScreen.createColumn("Transaction Type", 150, "white", true),
            MySalesScreen.createColumn("Customer", 160, "white", true),
            MySalesScreen.createColumn("Reference ID", 160, "white", true),
            
            spacer,
            amountHeader
        );
        return header;
    }

    // cash entries matching the filters, newest first
    private static void displayEntries(VBox container, CashWallet wallet,
            String query, LocalDate selectedDate, String selectedType) {

        container.getChildren().clear();

        // search text, empty when nothing is typed
        String searchText = "";

        if (query != null) {
            searchText = query.trim().toLowerCase();
        }

        ArrayList<CashEntry> filtered = new ArrayList<>();

        for (CashEntry entry : wallet.getCashEntries()) {
            // matching reference ID
            String refId = "";

            if (entry.getReferenceId() != null) {
                refId = entry.getReferenceId().toLowerCase();
            }

            if (!searchText.isEmpty() && !refId.contains(searchText)) {
                continue;
            }

            // matching date
            if (selectedDate != null) {
                if (entry.getDateTime() == null || !entry.getDateTime().toLocalDate().equals(selectedDate)) {
                    continue;
                }
            }

            // matching type (all, sale, refund)
            if (selectedType != null && !"All".equalsIgnoreCase(selectedType)) {
                if (!selectedType.equalsIgnoreCase(entry.getType())) {
                    continue;
                }
            }

            filtered.add(entry);
        }

        // newest entries first, original sales stay visible with their refunds
        filtered.sort((first, second) -> second.getDateTime().compareTo(first.getDateTime()));

        // message when no entries match
        if (filtered.isEmpty()) {
            Label empty = MySalesScreen.createLabel("No cash entries found.", 14, BROWN, false);
            VBox emptyBox = new VBox(empty);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setPadding(new Insets(50));
            container.getChildren().add(emptyBox);
            return;
        }

        // entry rows with dividers between them
        for (int i = 0; i < filtered.size(); i++) {
            container.getChildren().add(createEntryRow(filtered.get(i)));
            if (i < filtered.size() - 1) {
                container.getChildren().add(MySalesScreen.createDivider());
            }
        }
    }

    // cash entry row with + for sales and - for refunds
    private static HBox createEntryRow(CashEntry entry) {
        HBox row = new HBox(12);
        row.setPadding(new Insets(14, 18, 14, 18));
        row.setAlignment(Pos.CENTER_LEFT);

        // date and time, dash when missing
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a");
        String formattedDate = "—";

        if (entry.getDateTime() != null) {
            formattedDate = entry.getDateTime().format(formatter);
        }

        Label dateLabel = MySalesScreen.createColumn(formattedDate, 190, DARK_BROWN, true);

        // sale or refund badge
        HBox typeBox = new HBox(StatusBadge.create(entry.getType()));
        typeBox.setPrefWidth(150);
        typeBox.setMinWidth(150);
        typeBox.setAlignment(Pos.CENTER_LEFT);

        // reference ID, dash when missing
        String refText = "—";

        if (entry.getReferenceId() != null) {
            refText = entry.getReferenceId();
        }

        Label customerLabel = MySalesScreen.createColumn(entry.getCustomerName(), 160, DARK_BROWN, false);
        Label refLabel = MySalesScreen.createColumn(refText, 160, DARK_BROWN, true);

        Tooltip.install(refLabel, new Tooltip(refText));
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // + in green for sales, - in red for refunds
        boolean isRefund = "REFUND".equalsIgnoreCase(entry.getType());
        String sign;
        String amountColor;

        if (isRefund) {
            sign = "-";
            amountColor = RED;
        } else {
            sign = "+";
            amountColor = GREEN;
        }

        String signedAmount = sign + MySalesScreen.formatMoney(Math.abs(entry.getAmount()));

        Label amountLabel = MySalesScreen.createColumn(signedAmount, 160, amountColor, true);
        amountLabel.setAlignment(Pos.CENTER_RIGHT);

        row.getChildren().addAll(dateLabel, typeBox, customerLabel, refLabel, spacer, amountLabel);
        return row;
    }
}