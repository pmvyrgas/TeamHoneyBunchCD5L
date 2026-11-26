package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import java.io.InputStream;

import honeyyard.Manager;
import honeyyard.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

// shared navigation bar for the clerk and manager
public class NavigationBar {

    // stores the navigation buttons
    private static Button[] buttons;

    // clerk navigation bar
    public static HBox createNavigationBar(User user, String activePage, Runnable onDashboard, Runnable onProducts, Runnable onMySales, Runnable onLogout) {

        // clerk pages and corresponding actions
        String[] pages = {"Dashboard", "Products", "My Sales"};
        Runnable[] actions = {onDashboard, onProducts, onMySales};

        return createBar(user, activePage, pages, actions, onLogout);
    }

    // manager navigation bar
    public static HBox createManagerNavigationBar(Manager manager, String activePage, Runnable onDashboard, Runnable onInventory, Runnable onSales, Runnable onCashFlow, Runnable onClerks, Runnable onLogout) {

        // manager pages and corresponding actions
        String[] pages = {"Dashboard", "Inventory", "Sales", "Cash Flow", "Clerks"};
        Runnable[] actions = {onDashboard, onInventory, onSales, onCashFlow, onClerks};

        return createBar(manager, activePage, pages, actions, onLogout);
    }

    // shared navigation layout
    private static HBox createBar(User user, String activePage, String[] pages, Runnable[] actions, Runnable onLogout) {

        // yellow navigation bar
        HBox navigationBar = new HBox(16);
        navigationBar.setAlignment(Pos.CENTER_LEFT);
        navigationBar.setPadding(new Insets(8, 20, 8, 20));
        navigationBar.setPrefHeight(50);
        navigationBar.setStyle("-fx-background-color: " + YELLOW + ";");

        // logo on the left
        ImageView logo = createLogo();

        // horizontal navigation buttons beside the logo
        HBox navigationTabs = new HBox(8);
        navigationTabs.setAlignment(Pos.CENTER_LEFT);

        buttons = new Button[pages.length];

        // navigation button for each page
        for (int i = 0; i < pages.length; i++) {
            buttons[i] = createNavButton(pages[i], activePage);
            navigationTabs.getChildren().add(buttons[i]);
        }

        // corresponding action for each navigation button
        for (int i = 0; i < buttons.length; i++) {

            Button selectedButton = buttons[i];
            Runnable selectedAction = actions[i];

            selectedButton.setOnAction(e -> {

                // highlight the selected button and open its page
                setActivePage(selectedButton.getText());
                selectedAction.run();
            });
        }

        // space between navigation buttons and account details
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // account details on the right
        HBox accountBox = createAccountBox(user);

        // rounded brown logout button, white text
        Button logoutButton = new Button("Log Out");
        logoutButton.setPrefSize(90, 30);
        logoutButton.setStyle(
            "-fx-background-color: " + BROWN + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 30;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 14px;" +
            "-fx-font-weight: bold;" +
            "-fx-cursor: hand;"
        );

        // logout confirmation
        logoutButton.setOnAction(e -> {
            if (ConfirmationWindow.show(logoutButton.getScene().getWindow(), "Log Out?", "Are you sure you want to log out?")) {
                onLogout.run();
            }
        });

        // complete navigation bar
        navigationBar.getChildren().addAll(logo, navigationTabs, spacer, accountBox, logoutButton);

        return navigationBar;
    }

    // update the highlight based on the current page
    public static void setActivePage(String page) {

        for (Button button : buttons) {

            if (button.getText().equalsIgnoreCase(page)) {
                styleNavButton(button, true);
            } else {
                styleNavButton(button, false);
            }
        }
    }

    // brown logo
    private static ImageView createLogo() {

        ImageView logoView = new ImageView();

        // load logo
        InputStream logoFile = NavigationBar.class.getResourceAsStream("/honeyyard/source/logo-brown.png");

        if (logoFile != null) {
            logoView.setImage(new Image(logoFile));
        } else {
            System.out.println("Navigation logo not found.");
        }

        // logo dimensions
        logoView.setFitWidth(45);
        logoView.setFitHeight(45);
        logoView.setPreserveRatio(true);
        logoView.setSmooth(true);

        return logoView;
    }

    // navigation button
    private static Button createNavButton(String pageName, String activePage) {

        Button button = new Button(pageName);
        button.setPrefHeight(30);

        // initial highlight based on the current page
        boolean isActive = pageName.equalsIgnoreCase(activePage);
        styleNavButton(button, isActive);

        return button;
    }

    // navigation button style
    private static void styleNavButton(Button button, boolean isActive) {

        String background;
        String textColor;

        // active button: brown background, white text
        // inactive button: transparent background, brown text
        if (isActive) {
            background = BROWN;
            textColor = "white";
        } else {
            background = "transparent";
            textColor = DARK_BROWN;
        }

        // rounded buttons with bold text
        button.setStyle(
            "-fx-background-color: " + background + ";" +
            "-fx-text-fill: " + textColor + ";" +
            "-fx-background-radius: 30;" +
            "-fx-font-family: '" + FONT + "';" +
            "-fx-font-size: 14px;" +
            "-fx-font-weight: bold;" +
            "-fx-padding: 6 15;" +
            "-fx-cursor: hand;"
        );
    }

    // account details of the logged-in user
    private static HBox createAccountBox(User user) {

        HBox accountBox = new HBox(8);
        accountBox.setAlignment(Pos.CENTER_LEFT);

        // first letter of the username
        String initial = user.getUsername().substring(0, 1).toUpperCase();

        // cream circular profile icon with a brown initial
        Circle circle = new Circle(15);
        circle.setFill(Color.web(CREAM));

        Label initialLabel = new Label(initial);
        initialLabel.setFont(Font.font(FONT, FontWeight.BOLD, 14));
        initialLabel.setTextFill(Color.web(BROWN));

        StackPane avatar = new StackPane(circle, initialLabel);

        // username in bold dark brown text
        Label username = new Label(user.getUsername());
        username.setFont(Font.font(FONT, FontWeight.BOLD, 14));
        username.setTextFill(Color.web(DARK_BROWN));

        // user role based on the object type
        String role;

        if (user instanceof Manager) {
            role = "Manager";
        } else {
            role = "Clerk";
        }

        // role in smaller brown text
        Label roleLabel = new Label(role);
        roleLabel.setFont(Font.font(FONT, 12));
        roleLabel.setTextFill(Color.web(BROWN));

        // username on top, role below
        VBox details = new VBox(0);
        details.setAlignment(Pos.CENTER_LEFT);
        details.getChildren().addAll(username, roleLabel);

        // profile icon on the left, username and role on the right
        accountBox.getChildren().addAll(avatar, details);

        return accountBox;
    }
}