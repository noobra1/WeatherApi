package com.weatherapp;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/main.fxml"));
        Scene scene = new Scene(root, 900, 600);

        // light theme
        scene.getStylesheets().add(
                getClass().getResource("/css/light-theme.css").toExternalForm()
        );

        // Config sanity (console)
        try {
            String key = com.util.ConfigLoader.getApiKey();
            String masked = key.length() <= 6 ? "*****"
                    : key.substring(0, 3) + "*****" + key.substring(key.length() - 3);
            System.out.println("[Config] API_KEY loaded: " + masked);
            System.out.println("[Config] BASE_URL: " + com.util.ConfigLoader.getBaseUrl());
        } catch (Exception ex) {
            System.out.println("[Config] ERROR: " + ex.getMessage());
        }

        // Async GET sanity (non‑blocking)
        String testUrl = "https://httpbin.org/get";
        System.out.println("[HTTP] Calling " + testUrl);
        com.service.PingService.ping(testUrl)
                .whenComplete((body, err) -> {
                    if (err != null) {
                        System.out.println("[HTTP] Error: " + err.getClass().getSimpleName() + " - " + err.getMessage());
                    } else {
                        System.out.println("[HTTP] Success (length=" + (body == null ? 0 : body.length()) + ")");
                    }
                });

        stage.setTitle("Weather App");
        stage.setScene(scene);
        stage.show();
    }
    public static void main(String[] args) { launch(args); }
}