package honeyyard.gui;

import static honeyyard.gui.Theme.*;

import honeyyard.MainApp;
import honeyyard.Clerk;
import honeyyard.Inventory;
import honeyyard.Manager;
import honeyyard.Transaction;
import honeyyard.TransactionRecords;
import honeyyard.User;
import honeyyard.UserRecords;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

// clerk management screen with all registered clerks
public class ClerksScreen {

    // clerk management screen
    public static VBox createView(Manager manager, Inventory inventory, TransactionRecords transactionRecords, Runnable onRefresh) {
        VBox root = new VBox(18);
        root.setPadding(new Insets(30, 40, 30, 40));
        root.setStyle("-fx-background-color: " + CREAM + ";");

        // title and subtitle, same sizes as the other screens
        Label titleLabel = MySalesScreen.createLabel("Clerks Management", 40, DARK_BROWN, true);
        Label subtitleLabel = MySalesScreen.createLabel("View clerk performance and manage clerk accounts.", 14, BROWN, false);
        VBox titleBox = new VBox(4, titleLabel, subtitleLabel);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        // white list for the clerk rows
        VBox clerkList = new VBox(0);
        clerkList.setStyle(
            "-fx-background-color: " + WHITE + ";" +
            "-fx-background-radius: 18;"
        );

        // clerk list refresh after a new clerk is added
        Runnable refreshClerks = () -> displayClerks(clerkList, transactionRecords);

        // add new clerk button on the right, opens the registration form
        Button addClerkBtn = ButtonStyle.createDashboardButton("+ Add New Clerk", YELLOW, DARK_BROWN);
        addClerkBtn.setOnAction(e -> {
            showAddClerkDialog(root.getScene().getWindow(), manager, refreshClerks);
        });

        // title on the left, add button on the right
        HBox headerBox = new HBox(15, titleBox, addClerkBtn);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        // scrollable clerk list with hidden scrollbars
        ScrollPane scrollPane = new ScrollPane(clerkList);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-background: " + WHITE + ";" +
            "-fx-border-color: transparent;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        // table header and the scrollable list, same spacing as the sales screen
        VBox table = new VBox(10, createTableHeader(), scrollPane);
        VBox.setVgrow(table, Priority.ALWAYS);

        // clerk rows on first load
        refreshClerks.run();

        // screen layout from top to bottom
        root.getChildren().addAll(headerBox, table);
        return root;
    }

    // rounded brown table header
    private static HBox createTableHeader() {
        HBox header = new HBox(12);
        header.setPadding(new Insets(12, 15, 12, 15));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle(
            "-fx-background-color: " + BROWN + ";" +
            "-fx-background-radius: 12;"
        );

        // clerk column takes the remaining width
        Label clerkHeader = MySalesScreen.createColumn("Clerk", 200, "white", true);
        clerkHeader.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(clerkHeader, Priority.ALWAYS);

        // column names and widths, matching the clerk rows
        header.getChildren().addAll(
            clerkHeader,
            MySalesScreen.createColumn("Completed Sales", 160, "white", true),
            MySalesScreen.createColumn("Total Sales", 160, "white", true),
            MySalesScreen.createColumn("Action", 140, "white", true)
        );
        return header;
    }

    // row for each registered clerk
    private static void displayClerks(VBox clerkList, TransactionRecords transactionRecords) {
        clerkList.getChildren().clear();

        // shared user records from the main app
        UserRecords userRecords = MainApp.getUserRecords();
        List<User> allUsers = userRecords.getUsers();

        // user records setup when no accounts are loaded yet
        if (allUsers == null || allUsers.isEmpty()) {
            userRecords.initializeUsers();
            allUsers = userRecords.getUsers();
        }

        // registered clerks only
        ArrayList<Clerk> clerks = new ArrayList<>();

        for (User user : allUsers) {
            if (user instanceof Clerk) {
                clerks.add((Clerk) user);
            }
        }

        // message when there are no clerk accounts
        if (clerks.isEmpty()) {
            Label empty = MySalesScreen.createLabel("No clerk accounts found.", 14, BROWN, false);
            VBox emptyBox = new VBox(empty);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setPadding(new Insets(50));
            clerkList.getChildren().add(emptyBox);
            return;
        }

        // clerk rows with dividers between them
        for (int i = 0; i < clerks.size(); i++) {
            clerkList.getChildren().add(createClerkRow(clerks.get(i), transactionRecords, clerkList));

            if (i < clerks.size() - 1) {
                clerkList.getChildren().add(MySalesScreen.createDivider());
            }
        }
    }

    // clerk row with the sales summary and overview button
    private static HBox createClerkRow(Clerk clerk, TransactionRecords transactionRecords, VBox clerkList) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(15));

        // clerk username, unknown when missing
        String username = "Unknown";

        if (clerk.getUsername() != null) {
            username = clerk.getUsername();
        }

        // username in bold text, role below in smaller italic text
        Label nameLabel = MySalesScreen.createLabel(username, 13, DARK_BROWN, true);
        Label roleLabel = MySalesScreen.createLabel("Clerk", 11, BROWN, false);
        roleLabel.setFont(Font.font(FONT, FontPosture.ITALIC, 11));
        VBox nameBox = new VBox(3, nameLabel, roleLabel);
        nameBox.setPrefWidth(200);
        nameBox.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(nameBox, Priority.ALWAYS);

        // number of completed sales, voided ones are not counted
        int completedCount = 0;

        for (Transaction transaction : transactionRecords.getTransactionByClerk(username)) {
            if (Transaction.COMPLETED.equals(transaction.getStatus())) {
                completedCount++;
            }
        }

        Label completedLabel = MySalesScreen.createColumn(String.valueOf(completedCount), 160, DARK_BROWN, false);

        // total sales in bold text
        double totalSales = transactionRecords.getTotalSales(username);
        Label totalLabel = MySalesScreen.createColumn(MySalesScreen.formatMoney(totalSales), 160, DARK_BROWN, true);

        // yellow view sales button, opens the clerk's sales overview
        Button viewBtn = ButtonStyle.createCompactButton("View Sales", YELLOW, DARK_BROWN);
        viewBtn.setOnAction(e -> {
            ClerkOverviewWindow.show(clerkList.getScene().getWindow(), clerk, transactionRecords);
        });


        HBox actionBox = new HBox(viewBtn);
        actionBox.setAlignment(Pos.CENTER_LEFT);
        actionBox.setPrefWidth(140);
        actionBox.setMinWidth(140);

        // clerk details on the left, sales numbers and button on the right
        row.getChildren().addAll(nameBox, completedLabel, totalLabel, actionBox);
        return row;
    }

    // new clerk account form, manager pin is asked after the details are filled in
    private static void showAddClerkDialog(Window owner, Manager manager, Runnable onRefresh) {
        Stage dialog = new Stage();

        // dialog stays on top of the clerks screen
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
        Label heading = new Label("Add New Clerk");
        heading.setFont(Font.font(FONT, FontWeight.BOLD, 21));
        heading.setTextFill(Color.web(DARK_BROWN));

        Label subtitle = new Label("Create a new clerk account.");
        subtitle.setFont(Font.font(FONT, 13));
        subtitle.setTextFill(Color.web(BROWN));

        // account registration fields
        TextField usernameField = createField("e.g., alex");
        PasswordField passwordField = createPasswordField("Enter account password");
        PasswordField pinField = createPasswordField("Enter 6-digit clerk PIN");

        // numbers only, up to six digits, same as the authorization window
        pinField.setTextFormatter(new TextFormatter<String>(change -> {
            if (change.getControlNewText().matches("[0-9]{0,6}")) {
                return change;
            }
            return null;
        }));

        // live hint under the username and pin fields
        Label usernameHint = createHint("");
        Label pinHint = createHint("Numbers only, exactly 6 digits.");

        // cancel and create account buttons
        Button cancelBtn = ButtonStyle.createDialogButton("Cancel", BEIGE, DARK_BROWN);
        Button submitBtn = ButtonStyle.createDialogButton("Create Account", DARK_BROWN, "white");

        // esc cancels, enter creates the account
        cancelBtn.setCancelButton(true);
        submitBtn.setDefaultButton(true);
        cancelBtn.setOnAction(e -> dialog.close());

        // create account stays disabled until every field is valid
        submitBtn.setDisable(true);

        // error message in red text below the fields
        Label errorLbl = new Label();
        errorLbl.setTextFill(Color.web(RED));
        errorLbl.setFont(Font.font(FONT, 12));
        errorLbl.setWrapText(true);

        // live checks while typing, so problems show right away
        Runnable checkForm = () -> {
            String typedName = usernameField.getText().trim();
            String typedPin = pinField.getText();
            boolean usernameTaken = !typedName.isEmpty() && MainApp.getUserRecords().findUser(typedName) != null;

            // username already in use
            if (usernameTaken) {
                usernameHint.setText("Username already exists.");
                usernameHint.setTextFill(Color.web(RED));
            } else {
                usernameHint.setText("");
            }

            // pin progress, red until all six digits are entered
            int missingDigits = 6 - typedPin.length();

            if (typedPin.isEmpty()) {
                pinHint.setText("Numbers only, exactly 6 digits.");
                pinHint.setTextFill(Color.web(BROWN));
            } else if (missingDigits > 0) {
                pinHint.setText(missingDigits + " more digit(s) needed.");
                pinHint.setTextFill(Color.web(RED));
            } else {
                pinHint.setText("");
            }

            // create account is enabled only when the whole form is valid
            boolean formComplete = !typedName.isEmpty() && !usernameTaken
                && !passwordField.getText().isEmpty() && missingDigits == 0;
            submitBtn.setDisable(!formComplete);

            // previous error clears once the form changes
            errorLbl.setText("");
        };

        // form check runs whenever any of the fields change
        usernameField.textProperty().addListener((obs, oldVal, newVal) -> checkForm.run());
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> checkForm.run());
        pinField.textProperty().addListener((obs, oldVal, newVal) -> checkForm.run());

        // clerk registration
        submitBtn.setOnAction(e -> {
            // typed account details and the shared user records
            String uName = usernameField.getText().trim();
            String pass = passwordField.getText();
            String cPin = pinField.getText().trim();
            UserRecords records = MainApp.getUserRecords();

            // details are checked first so the manager is only asked for the pin when the form is complete
            if (uName.isEmpty() || pass.isEmpty() || cPin.isEmpty()) {
                errorLbl.setText("Please fill in all fields.");
                return;
            }

            // username is checked again in case it was taken while the form was open
            if (records.findUser(uName) != null) {
                errorLbl.setText("Username already exists.");
                return;
            }

            // manager authorization, same window used for other restricted actions
            String managerPin = AuthorizationWindow.show(dialog, manager, "Authorize creating this clerk account.");

            // registration stops if the authorization window is closed
            if (managerPin == null) {
                return;
            }

            try {
                // backend clerk registration and data saving
                records.addClerk(manager, managerPin, uName, pass, cPin);
                dialog.close();

                // success notification and clerk list refresh
                javafx.application.Platform.runLater(() -> {
                    NotificationWindow.showSuccess(owner, "Clerk Added", uName + " can now log in as a clerk.");

                    if (onRefresh != null) {
                        onRefresh.run();
                    }
                });

            } catch (Exception ex) {
                // backend validation errors, like a pin that is not 6 digits
                errorLbl.setText(ex.getMessage());
            }
        });

        // centered buttons
        HBox buttons = new HBox(10, cancelBtn, submitBtn);
        buttons.setAlignment(Pos.CENTER);
        buttons.setPadding(new Insets(6, 0, 0, 0));

        // registration form
        root.getChildren().addAll(
            heading, subtitle,
            labeled("Username", usernameField, usernameHint),
            labeled("Password", passwordField, null),
            labeled("Clerk PIN (6 digits)", pinField, pinHint),
            errorLbl,
            buttons
        );

        // registration dialog dimensions
        Scene scene = new Scene(root, 430, 500);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();

        // no auto-focus highlight when the popup opens
        javafx.application.Platform.runLater(root::requestFocus);

        dialog.showAndWait();
    }

    // rounded text field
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
            "-fx-font-size: 13px;" +
            "-fx-text-fill: " + DARK_BROWN + ";"
        );
        return tf;
    }

    // rounded password field
    private static PasswordField createPasswordField(String prompt) {
        PasswordField pf = new PasswordField();
        pf.setPromptText(prompt);
        pf.setStyle(
            "-fx-background-color: " + CREAM + ";" +
            "-fx-border-color: " + BEIGE + ";" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-padding: 8 10;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 13px;" +
            "-fx-text-fill: " + DARK_BROWN + ";"
        );
        return pf;
    }

    // input field with a label above it and an optional hint below it
    private static VBox labeled(String text, javafx.scene.Node control, Label hint) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font(FONT, FontWeight.BOLD, 12));
        lbl.setTextFill(Color.web(DARK_BROWN));

        VBox box = new VBox(4, lbl, control);

        if (hint != null) {
            box.getChildren().add(hint);
        }

        return box;
    }

    // small hint text below a field
    private static Label createHint(String text) {
        Label hint = new Label(text);
        hint.setFont(Font.font(FONT, 11));
        hint.setTextFill(Color.web(BROWN));
        return hint;
    }
}