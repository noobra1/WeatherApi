package com.model;

public class Weather {
    public final String city;
    public final String country;
    public final String localTime;     // e.g., "2025-08-25 12:45"
    public final String conditionText; // e.g., "Partly cloudy"
    public final double tempC;         // current temp °C
    public final double feelsLikeC;    // feels like °C
    public final int humidity;         // %
    public final int cloud;            // %
    public final double precipMm;      // mm
    public final Integer aqiUS;        // 1..6 (EPA index) or null if unavailable

    public Weather(String city, String country, String localTime, String conditionText,
                   double tempC, double feelsLikeC, int humidity, int cloud, double precipMm, Integer aqiUS) {
        this.city = city;
        this.country = country;
        this.localTime = localTime;
        this.conditionText = conditionText;
        this.tempC = tempC;
        this.feelsLikeC = feelsLikeC;
        this.humidity = humidity;
        this.cloud = cloud;
        this.precipMm = precipMm;
        this.aqiUS = aqiUS;
    }
}