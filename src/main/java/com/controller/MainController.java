package com.controller;

import com.model.ForecastDay;
import com.model.Weather;
import com.service.WeatherAPI;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import javafx.scene.control.Tooltip;
import javafx.scene.control.ProgressIndicator;
import java.net.http.HttpTimeoutException;
import java.net.ConnectException;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.XYChart;

public class MainController {
    // top
    @FXML private TextField cityField;
    @FXML private Button    searchButton;
    @FXML private Button    toggleThemeButton;
    @FXML private Label     statusLabel;

    // center
    @FXML private Label     cityLabel;
    @FXML private Label     timeLabel;
    @FXML private ImageView weatherIcon;
    @FXML private Label     temperatureLabel;
    @FXML private Label     feelsLikeLabel;
    @FXML private Label     conditionLabel;

    // right
    @FXML private Label     humidityLabel;
    @FXML private Label     cloudLabel;
    @FXML private Label     precipLabel;
    @FXML private Label     aqiLabel;

    // bottom
    @FXML private TabPane   tabPane;
    @FXML private Label     day1Label, day1TempLabel, day2Label, day2TempLabel, day3Label, day3TempLabel;
    @FXML private VBox      historyBox;

    private boolean dark = false;
    private static final String LIGHT = "/css/light-theme.css";
    private static final String DARK  = "/css/dark-theme.css";
    private ProgressIndicator spinner;

    @FXML
    private void initialize() {
        set(statusLabel, "Ready.");
        set(cityLabel, "—"); set(timeLabel, "—");
        set(temperatureLabel, "—°C"); set(feelsLikeLabel, "Feels like —°C"); set(conditionLabel, "Condition: —");
        set(humidityLabel, "Humidity: —"); set(cloudLabel, "Cloud: —"); set(precipLabel, "Precipitation: —"); set(aqiLabel, "AQI: —");
        set(day1Label, "Day 1"); set(day2Label, "Day 2"); set(day3Label, "Day 3");
        set(day1TempLabel, "—°C"); set(day2TempLabel, "—°C"); set(day3TempLabel, "—°C");

        if (searchButton != null)  searchButton.setOnAction(e -> onSearch());
        if (toggleThemeButton != null) toggleThemeButton.setOnAction(e -> toggleTheme());
        if (cityField != null)     cityField.setOnAction(e -> onSearch());
        if (aqiLabel != null) {
            aqiLabel.setTooltip(new Tooltip(
                    "US EPA AQI: 1=Good, 2=Moderate, 3=Unhealthy for Sensitive Groups,\n" +
                            "4=Unhealthy, 5=Very Unhealthy, 6=Hazardous"
            ));
        }
    }

    // In onSearch(), add the history future and include it in allOf/join:
    private void onSearch() {
        String q = (cityField != null && cityField.getText() != null) ? cityField.getText().trim() : "";
        if (q.isEmpty()) { set(statusLabel, "Enter a city first."); return; }

        setLoading(true, "Loading…");

        var currentF  = com.service.WeatherAPI.fetchCurrent(q);
        var forecastF = com.service.WeatherAPI.fetchForecast3(q);
        var historyF  = com.service.WeatherAPI.fetchHistory7(q);

        // Track when all three have finished to clear loading state
        java.util.concurrent.atomic.AtomicInteger pending = new java.util.concurrent.atomic.AtomicInteger(3);
        Runnable doneOne = () -> {
            if (pending.decrementAndGet() == 0) setLoading(false, null);
        };

        // Current — update regardless of others
        currentF.whenComplete((w, err) -> javafx.application.Platform.runLater(() -> {
            if (err == null && w != null) {
                updateUI(w);
            } else {
                // keep previous values; show friendly status but don't break other panels
                set(statusLabel, "Current: " + friendlyMessage(err));
            }
            doneOne.run();
        }));

        // Forecast — update regardless of history/current
        forecastF.whenComplete((days, err) -> javafx.application.Platform.runLater(() -> {
            if (err == null && days != null) {
                updateForecast(days);
            } else {
                // keep previous forecast visible if any; otherwise show placeholders
                updateForecast(java.util.Collections.emptyList());
                set(statusLabel, "Forecast: " + friendlyMessage(err));
            }
            doneOne.run();
        }));

        // History / chart — update, but never block others
        historyF.whenComplete((hist, err) -> javafx.application.Platform.runLater(() -> {
            if (err == null && hist != null) {
                updateHistory(hist);
            } else {
                // leave previous chart/rows if any, or show a small note
                if (historyBox != null) {
                    historyBox.getChildren().setAll(new javafx.scene.control.Label("No history ("
                            + friendlyMessage(err) + ")"));
                }
            }
            doneOne.run();
        }));
    }

    private void updateUI(Weather w) {
        set(cityLabel, w.city + (w.country.isEmpty() ? "" : ", " + w.country));
        set(timeLabel, w.localTime);
        set(temperatureLabel, Double.isNaN(w.tempC) ? "—°C" : String.format("%.0f°C", w.tempC));
        set(feelsLikeLabel, Double.isNaN(w.feelsLikeC) ? "Feels like —°C" : String.format("Feels like %.0f°C", w.feelsLikeC));
        set(conditionLabel, (w.conditionText == null || w.conditionText.isBlank()) ? "Condition: —" : "Condition: " + w.conditionText);
        set(humidityLabel, (w.humidity < 0) ? "Humidity: —" : "Humidity: " + w.humidity + "%");
        set(cloudLabel, (w.cloud < 0) ? "Cloud: —" : "Cloud: " + w.cloud + "%");
        set(precipLabel, Double.isNaN(w.precipMm) ? "Precipitation: —" : String.format("Precipitation: %.1f mm", w.precipMm));
        set(aqiLabel, (w.aqiUS == null) ? "AQI: —" : ("AQI: " + w.aqiUS + " (US EPA)"));
    }

    private void updateForecast(List<ForecastDay> days) {
        if (days == null || days.isEmpty()) {
            set(day1Label, "—"); set(day1TempLabel, "—°C");
            set(day2Label, "—"); set(day2TempLabel, "—°C");
            set(day3Label, "—"); set(day3TempLabel, "—°C");
            return;
        }
        DateTimeFormatter dow = DateTimeFormatter.ofPattern("EEE");
        if (days.size() >= 1 && days.get(0) != null) {
            ForecastDay d = days.get(0);
            set(day1Label, d.date.format(dow));
            set(day1TempLabel, fmtRange(d.maxC, d.minC));
        }
        if (days.size() >= 2 && days.get(1) != null) {
            ForecastDay d = days.get(1);
            set(day2Label, d.date.format(dow));
            set(day2TempLabel, fmtRange(d.maxC, d.minC));
        }
        if (days.size() >= 3 && days.get(2) != null) {
            ForecastDay d = days.get(2);
            set(day3Label, d.date.format(dow));
            set(day3TempLabel, fmtRange(d.maxC, d.minC));
        }
        System.out.println("[Forecast] Updated labels"); // TEMP LOG
    }

    private String fmtRange(double maxC, double minC) {
        String hi = Double.isNaN(maxC) ? "—" : String.format("%.0f", maxC);
        String lo = Double.isNaN(minC) ? "—" : String.format("%.0f", minC);
        return hi + "° / " + lo + "°";
    }

    private void toggleTheme() {
        Scene scene = (searchButton != null) ? searchButton.getScene() : null;
        if (scene == null) return;
        if (!dark) {
            scene.getStylesheets().remove(LIGHT);
            if (!scene.getStylesheets().contains(DARK)) scene.getStylesheets().add(DARK);
            dark = true; set(statusLabel, "Theme: Dark");
        } else {
            scene.getStylesheets().remove(DARK);
            if (!scene.getStylesheets().contains(LIGHT)) scene.getStylesheets().add(LIGHT);
            dark = false; set(statusLabel, "Theme: Light");
        }
    }

    private void updateHistory(java.util.List<com.model.HistoryDay> hist) {
        if (historyBox == null) return;
        historyBox.getChildren().clear();

        if (hist == null || hist.isEmpty()) {
            historyBox.getChildren().add(new javafx.scene.control.Label("No history data."));
            return;
        }

        // 1) Chart on top
        historyBox.getChildren().add(buildHistoryChart(hist));

        // 2) Rows below (what you already had)
        var fmt = java.time.format.DateTimeFormatter.ofPattern("MMM d");
        for (var h : hist) {
            String dateStr = h.date.format(fmt);
            String tempStr = Double.isNaN(h.avgC) ? "—°C" : String.format("%.0f°C", h.avgC);
            String condStr = (h.conditionText == null || h.conditionText.isBlank()) ? "" : "  (" + h.conditionText + ")";
            var row = new javafx.scene.control.Label(dateStr + " — " + tempStr + condStr);
            row.getStyleClass().add("history-row");
            historyBox.getChildren().add(row);
        }
    }

    private void setLoading(boolean loading, String message) {
        if (statusLabel != null) {
            statusLabel.setText(message == null ? (loading ? "Loading…" : "Ready.") : message);
            if (loading) {
                if (spinner == null) {
                    spinner = new ProgressIndicator();
                    spinner.setPrefSize(16, 16);
                    spinner.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
                }
                statusLabel.setGraphic(spinner);
            } else {
                statusLabel.setGraphic(null);
            }
        }
        if (searchButton != null) searchButton.setDisable(loading);
        if (cityField != null)    cityField.setDisable(loading);
        if (tabPane != null)      tabPane.setDisable(loading);
    }
    private String friendlyMessage(Throwable raw) {
        if (raw == null) return "Unknown error";
        Throwable e = (raw.getCause() != null) ? raw.getCause() : raw;
        String msg = e.getMessage() == null ? "" : e.getMessage();

        // Network issues
        if (e instanceof ConnectException) return "Network error — check your internet connection.";
        if (e instanceof HttpTimeoutException) return "Request timed out — try again.";

        // WeatherAPI messages we bubbled up (e.g., “No matching location found.”)
        if (msg.contains("No matching location")) return "City not found.";
        if (msg.contains("API key") && msg.contains("invalid")) return "Your API key looks invalid.";
        if (msg.toLowerCase().contains("limit") || msg.toLowerCase().contains("quota"))
            return "Rate limit reached. Try again later.";

        // Status code hints inside the message
        if (msg.contains("HTTP 401")) return "Unauthorized (check API key).";
        if (msg.contains("HTTP 403")) return "Access denied (key or plan).";
        if (msg.contains("HTTP 404")) return "City not found.";
        if (msg.contains("HTTP 429")) return "Too many requests — slow down.";
        if (msg.contains("HTTP 5"))   return "Weather service is having trouble. Try again.";

        // Default
        return msg.isBlank() ? "Something went wrong." : msg;
    }

    private LineChart<String, Number> buildHistoryChart(java.util.List<com.model.HistoryDay> hist) {
        // Axes
        CategoryAxis x = new CategoryAxis();
        NumberAxis   y = new NumberAxis();
        x.setLabel(null);
        y.setLabel("°C");

        // Chart
        LineChart<String, Number> chart = new LineChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);          // show dots on points
        chart.setVerticalGridLinesVisible(false);
        chart.setHorizontalGridLinesVisible(true);
        chart.setPrefHeight(240);              // good compact height
        javafx.scene.layout.VBox.setVgrow(chart, javafx.scene.layout.Priority.NEVER); //
        chart.getStyleClass().add("history-chart");

        // Series
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("MMM d");

        // Ensure ascending by date (older → newer)
        java.util.List<com.model.HistoryDay> days = new java.util.ArrayList<>(hist);
        days.sort(java.util.Comparator.comparing(h -> h.date));

        for (var h : days) {
            if (!Double.isNaN(h.avgC)) {
                s.getData().add(new XYChart.Data<>(h.date.format(fmt), h.avgC));
            }
        }

        chart.getData().setAll(s);
        return chart;
    }

    private void set(Label l, String t) { if (l != null) l.setText(t); }
}