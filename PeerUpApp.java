package com.peerup;

import com.peerup.data.PeerUpData;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;

public class PeerUpApp extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        URL layout = getClass().getResource("/com/peerup/view/main.fxml");
        if (layout == null) {
            throw new IllegalStateException("Cannot find /com/peerup/view/main.fxml on the classpath.");
        }

        FXMLLoader loader = new FXMLLoader(layout);
        Parent root = loader.load();
        Scene scene = new Scene(root, 430, 850);

        URL css = getClass().getResource("/com/peerup/view/peerup.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        stage.setOnCloseRequest(event -> PeerUpData.save());
        stage.setTitle("PeerUp • UNO-R");
        stage.setMinWidth(390);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
