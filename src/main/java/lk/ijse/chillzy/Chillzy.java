package lk.ijse.chillzy;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

public class Chillzy extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;

        Parent root = FXMLLoader.load(getClass().getResource("/views/login.fxml"));
        Scene scene = new Scene(root);
        bindToWindow(root, scene);

        stage.setTitle("Chillzy");
        stage.setScene(scene);
        stage.setResizable(true);
        stage.show();

        Platform.runLater(() -> stage.setMaximized(true));
    }

    // Replaces the scene of the main window and keeps it maximized
    public static void switchScene(Parent root) {
        Scene scene = new Scene(root);
        bindToWindow(root, scene);

        boolean wasMaximized = primaryStage.isMaximized();
        primaryStage.setScene(scene);
        primaryStage.setMaximized(true);

        Platform.runLater(() -> primaryStage.setMaximized(true));
    }

    // Makes the root fill the whole window, so the background stretches
    private static void bindToWindow(Parent root, Scene scene) {
        if (root instanceof Region) {
            Region region = (Region) root;
            region.prefWidthProperty().bind(scene.widthProperty());
            region.prefHeightProperty().bind(scene.heightProperty());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}