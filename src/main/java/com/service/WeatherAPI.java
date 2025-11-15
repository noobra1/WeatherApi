package com.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.model.ForecastDay;
import com.model.Weather;
import com.util.ConfigLoader;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

// ADD with other imports at top:
import com.model.HistoryDay;
import java.time.LocalDate;
import java.util.concurrent.Executors;

public final class WeatherAPI {
    private static final Gson GSON = new Gson();
    private WeatherAPI() {}

    /** Current weather for a city (AQI enabled). */
    public static CompletableFuture<Weather> fetchCurrent(String cityQuery) {
        String key  = ConfigLoader.getApiKey();
        String base = ConfigLoader.getBaseUrl();
        String q    = URLEncoder.encode(cityQuery, StandardCharsets.UTF_8);
        String url  = String.format("%s/current.json?key=%s&q=%s&aqi=yes", base, key, q);
        return Network.getAsync(url).thenApply(WeatherAPI::parseCurrentResponse);
    }

    private static Weather parseCurrentResponse(HttpResponse<String> resp) {
        int code = resp.statusCode();
        if (code < 200 || code >= 300) {
            try {
                JsonObject errRoot = GSON.fromJson(resp.body(), JsonObject.class);
                if (errRoot != null && errRoot.has("error")) {
                    JsonObject err = errRoot.getAsJsonObject("error");
                    String msg = err.has("message") ? err.get("message").getAsString() : ("HTTP " + code);
                    throw new RuntimeException("API error: " + msg + " (HTTP " + code + ")");
                }
            } catch (Exception ignore) {}
            throw new RuntimeException("API error: HTTP " + code + " - " + resp.body());
        }

        JsonObject root = GSON.fromJson(resp.body(), JsonObject.class);
        if (root == null || !root.has("location") || !root.has("current")) {
            throw new RuntimeException("Unexpected response structure");
        }

        JsonObject loc = root.getAsJsonObject("location");
        JsonObject cur = root.getAsJsonObject("current");

        String city    = loc.has("name") ? loc.get("name").getAsString() : "";
        String country = loc.has("country") ? loc.get("country").getAsString() : "";
        String time    = loc.has("localtime") ? loc.get("localtime").getAsString() : "";

        String condText = cur.has("condition") && cur.getAsJsonObject("condition").has("text")
                ? cur.getAsJsonObject("condition").get("text").getAsString()
                : "";

        double tempC      = cur.has("temp_c") ? cur.get("temp_c").getAsDouble() : Double.NaN;
        double feelsLikeC = cur.has("feelslike_c") ? cur.get("feelslike_c").getAsDouble() : Double.NaN;
        int humidity      = cur.has("humidity") ? cur.get("humidity").getAsInt() : -1;
        int cloud         = cur.has("cloud") ? cur.get("cloud").getAsInt() : -1;
        double precipMm   = cur.has("precip_mm") ? cur.get("precip_mm").getAsDouble() : Double.NaN;

        Integer aqiUS = null;
        if (cur.has("air_quality") && cur.getAsJsonObject("air_quality").has("us-epa-index")) {
            aqiUS = cur.getAsJsonObject("air_quality").get("us-epa-index").getAsInt();
        }

        return new Weather(city, country, time, condText, tempC, feelsLikeC, humidity, cloud, precipMm, aqiUS);
    }

    /** 3‑day forecast for a city. */
    public static CompletableFuture<List<ForecastDay>> fetchForecast3(String cityQuery) {
        String key  = ConfigLoader.getApiKey();
        String base = ConfigLoader.getBaseUrl();
        String q    = URLEncoder.encode(cityQuery, StandardCharsets.UTF_8);
        // simpler URL
        String url  = String.format("%s/forecast.json?key=%s&q=%s&days=3", base, key, q);

        System.out.println("[Forecast] URL: " + url); // TEMP LOG
        return Network.getAsync(url).thenApply(WeatherAPI::parseForecast3Response);
    }

    private static List<ForecastDay> parseForecast3Response(HttpResponse<String> resp) {
        int code = resp.statusCode();
        if (code < 200 || code >= 300) {
            try {
                JsonObject errRoot = GSON.fromJson(resp.body(), JsonObject.class);
                if (errRoot != null && errRoot.has("error")) {
                    JsonObject err = errRoot.getAsJsonObject("error");
                    String msg = err.has("message") ? err.get("message").getAsString() : ("HTTP " + code);
                    throw new RuntimeException("API error: " + msg + " (HTTP " + code + ")");
                }
            } catch (Exception ignore) {}
            throw new RuntimeException("API error: HTTP " + code + " - " + resp.body());
        }

        JsonObject root = GSON.fromJson(resp.body(), JsonObject.class);
        if (root == null || !root.has("forecast")) {
            throw new RuntimeException("Unexpected forecast response");
        }
        var f = root.getAsJsonObject("forecast");
        if (!f.has("forecastday")) throw new RuntimeException("No forecast days found");

        var arr = f.getAsJsonArray("forecastday");
        List<ForecastDay> out = new ArrayList<>(Math.min(3, arr.size()));
        for (int i = 0; i < Math.min(3, arr.size()); i++) {
            var fd = arr.get(i).getAsJsonObject();
            LocalDate date = LocalDate.parse(fd.get("date").getAsString());
            var day = fd.getAsJsonObject("day");
            double maxC = day.has("maxtemp_c") ? day.get("maxtemp_c").getAsDouble() : Double.NaN;
            double minC = day.has("mintemp_c") ? day.get("mintemp_c").getAsDouble() : Double.NaN;
            double avgC = day.has("avgtemp_c")  ? day.get("avgtemp_c").getAsDouble()  : Double.NaN;
            String cond = day.has("condition") && day.getAsJsonObject("condition").has("text")
                    ? day.getAsJsonObject("condition").get("text").getAsString() : "";
            out.add(new ForecastDay(date, maxC, minC, avgC, cond));
        }
        System.out.println("[Forecast] Parsed days: " + out.size()); // TEMP LOG
        return out;
    }
    public static CompletableFuture<HistoryDay> fetchHistoryDay(String cityQuery, LocalDate date) {
        String key  = ConfigLoader.getApiKey();
        String base = ConfigLoader.getBaseUrl();
        String q    = URLEncoder.encode(cityQuery, StandardCharsets.UTF_8);
        String url  = String.format("%s/history.json?key=%s&q=%s&dt=%s", base, key, q, date);

        return Network.getAsync(url).thenApply(resp -> {
            int code = resp.statusCode();
            if (code < 200 || code >= 300) {
                try {
                    JsonObject errRoot = GSON.fromJson(resp.body(), JsonObject.class);
                    if (errRoot != null && errRoot.has("error")) {
                        JsonObject err = errRoot.getAsJsonObject("error");
                        String msg = err.has("message") ? err.get("message").getAsString() : ("HTTP " + code);
                        throw new RuntimeException("API error: " + msg + " (HTTP " + code + ")");
                    }
                } catch (Exception ignore) {}
                throw new RuntimeException("API error: HTTP " + code + " - " + resp.body());
            }

            JsonObject root = GSON.fromJson(resp.body(), JsonObject.class);
            if (root == null || !root.has("forecast")) {
                throw new RuntimeException("Unexpected history response");
            }
            var forecast = root.getAsJsonObject("forecast");
            var daysArr = forecast.getAsJsonArray("forecastday");
            if (daysArr == null || daysArr.size() == 0) {
                throw new RuntimeException("No history data for " + date);
            }
            var d0 = daysArr.get(0).getAsJsonObject();
            var day = d0.getAsJsonObject("day");
            double avgC = day.has("avgtemp_c") ? day.get("avgtemp_c").getAsDouble() : Double.NaN;
            String cond = day.has("condition") && day.getAsJsonObject("condition").has("text")
                    ? day.getAsJsonObject("condition").get("text").getAsString() : "";

            LocalDate parsedDate = LocalDate.parse(d0.get("date").getAsString());
            return new HistoryDay(parsedDate, avgC, cond);
        });
    }

    /** Fetch last 7 calendar days (today - 1 .. today - 7) in parallel. */
    public static CompletableFuture<java.util.List<HistoryDay>> fetchHistory7(String cityQuery) {
        LocalDate today = LocalDate.now(); // OK for student app; could adjust to location later.
        java.util.List<CompletableFuture<HistoryDay>> futures = new java.util.ArrayList<>(7);

        for (int i = 1; i <= 7; i++) {
            LocalDate d = today.minusDays(i);
            futures.add(fetchHistoryDay(cityQuery, d));
        }

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> {
                    java.util.List<HistoryDay> result = new java.util.ArrayList<>(7);
                    for (CompletableFuture<HistoryDay> f : futures) {
                        try { result.add(f.join()); }
                        catch (Exception e) {
                            // If one day fails (rate limit/intermittent) we skip it gracefully.
                            // You can log e.getMessage() if you want.
                        }
                    }
                    // sort ascending by date
                    result.sort(java.util.Comparator.comparing(h -> h.date));
                    return result;
                });
    }

}