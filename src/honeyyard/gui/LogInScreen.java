package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.ArrayList;

import honeyyard.CashWallet;
import honeyyard.Clerk;
import honeyyard.Inventory;
import honeyyard.Manager;
import honeyyard.TransactionRecords;
import honeyyard.User;

// shared login screen for both the clerk and manager
public class LogInScreen {

    public static Scene createScene(Stage stage, Inventory inventory,
            TransactionRecords transactionRecords, CashWallet cashWallet,
            ArrayList<User> users) {

        // honey yellow background
        StackPane root = new StackPane();
        root.setStyle(
                "-fx-background-color: " + YELLOW + ";" +
                "-fx-font-family: '" + FONT + "';"
                );

        // white rounded box with the logo and login fields
        VBox logInBox = new VBox();
        logInBox.setMaxWidth(380);
        logInBox.setMaxHeight(450);
        logInBox.setPadding(new Insets(38, 42, 38, 42));
        logInBox.setAlignment(Pos.TOP_CENTER);
        logInBox.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 24;");

        // soft shadow behind the login box
        DropShadow shadow = new DropShadow();
        shadow.setRadius(18);
        shadow.setOffsetY(6);
        shadow.setColor(Color.rgb(0, 0, 0, 0.14));
        logInBox.setEffect(shadow);

        // logo with space below it
        Node logoNode = createLogoNode();
        VBox.setMargin(logoNode, new Insets(0, 0, 28, 0));

        // username label and input field
        VBox userBox = new VBox(6);
        userBox.setAlignment(Pos.CENTER_LEFT);

        Label userLabel = new Label("Username");
        userLabel.setFont(Font.font(FONT, FontWeight.BOLD, 13));
        userLabel.setTextFill(Color.web(DARK_TEXT));

        TextField usernameField = new TextField();
        usernameField.setPrefHeight(65);
        usernameField.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: " + LIGHT_GRAY + ";" +
            "-fx-border-radius: 10;" +
            "-fx-background-radius: 10;" +
            "-fx-padding: 0 12 0 12;" +
            "-fx-font-family: '" + FONT + "';"
            );

        userBox.getChildren().addAll(userLabel, usernameField);
        VBox.setMargin(userBox, new Insets(0, 0, 16, 0));

        // password label and input field
        VBox passwordBox = new VBox(6);
        passwordBox.setAlignment(Pos.CENTER_LEFT);

        Label passwordLabel = new Label("Password");
        passwordLabel.setFont(Font.font(FONT, FontWeight.BOLD, 13));
        passwordLabel.setTextFill(Color.web(DARK_TEXT));

        // password field hides the typed characters
        PasswordField passwordField = new PasswordField();
        passwordField.setPrefHeight(65);
        passwordField.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: " + LIGHT_GRAY + ";" +
            "-fx-border-radius: 10;" +
            "-fx-background-radius: 10;" +
            "-fx-padding: 0 12 0 12;" +
            "-fx-font-family: '" + FONT + "';"
            );

        passwordBox.getChildren().addAll(passwordLabel, passwordField);
        VBox.setMargin(passwordBox, new Insets(0, 0, 32, 0));

        // login button
        Button loginButton = new Button("Log In");
        loginButton.setPrefWidth(230);
        loginButton.setPrefHeight(70);
        loginButton.setDefaultButton(true); // pressing enter also logs in

        String defaultBtnStyle =
            "-fx-background-color: " + YELLOW + ";" +
            "-fx-text-fill: " + DARK_TEXT + ";" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 15px;" +
            "-fx-background-radius: 12;" +
            "-fx-cursor: hand;";

        String hoverBtnStyle =
            "-fx-background-color: " + DARK_YELLOW + ";" +
            "-fx-text-fill: " + DARK_TEXT + ";" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 15px;" +
            "-fx-background-radius: 12;" +
            "-fx-cursor: hand;";

        // darker yellow on hover
        loginButton.setStyle(defaultBtnStyle);
        loginButton.setOnMouseEntered(e -> loginButton.setStyle(hoverBtnStyle));
        loginButton.setOnMouseExited(e -> loginButton.setStyle(defaultBtnStyle));

        // login process
        loginButton.setOnAction(e -> {

            String enteredUsername = usernameField.getText().trim();
            String enteredPassword = passwordField.getText();

            // empty field check
            if (enteredUsername.isEmpty() || enteredPassword.isEmpty()) {
                NotificationWindow.showInfo(stage, "Missing Input",
                        "Please enter both username and password.");
                return;
            }

            // finds the account in the list of users
            User matchedUser = findUserByUsername(users, enteredUsername);

            // invalid username or password
            if (matchedUser == null || !matchedUser.checkPassword(enteredPassword)) {
                NotificationWindow.showError(stage, "Login Failed",
                        "Invalid username or password.");
                return;
            }

            // opens the clerk or manager dashboard based on the user's role
            // both dashboards get the same backend objects so they share the same records
            if (matchedUser instanceof Clerk) {

                Clerk clerk = (Clerk) matchedUser;

                NotificationWindow.showSuccess(stage, "Login Success",
                        "Welcome Clerk: " + clerk.getUsername());

                stage.setScene(ClerkDashboard.createScene(stage, clerk,
                        inventory, transactionRecords, cashWallet, users));

            } else if (matchedUser instanceof Manager) {

                Manager manager = (Manager) matchedUser;

                NotificationWindow.showSuccess(stage, "Login Success",
                        "Welcome Manager: " + manager.getUsername());

                stage.setScene(ManagerDashboard.createScene(stage, manager,
                        inventory, transactionRecords, cashWallet, users));
            }

            // resize and center the window for the dashboard
            stage.sizeToScene();
            stage.centerOnScreen();
        });

        // login box contents from top to bottom
        logInBox.getChildren().addAll(logoNode, userBox, passwordBox, loginButton);
        root.getChildren().add(logInBox);

        return new Scene(root, 900, 620);
    }

    // yellow login logo
    private static Node createLogoNode() {

        Image logo = new Image(
                LogInScreen.class.getResourceAsStream("/honeyyard/source/logo-yellow.png")
                );

        ImageView logoView = new ImageView(logo);

        // logo size
        logoView.setFitWidth(160);
        logoView.setFitHeight(160);
        logoView.setPreserveRatio(true);
        logoView.setSmooth(true);

        return logoView;
    }

    // finds the user by username, case insensitive
    private static User findUserByUsername(ArrayList<User> users, String username) {

        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                return u;
            }
        }

        return null;
    }
}