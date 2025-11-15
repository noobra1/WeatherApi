package com.model;

import java.time.LocalDate;

public class ForecastDay {
    public final LocalDate date;
    public final double maxC;
    public final double minC;
    public final double avgC;
    public final String conditionText;

    public ForecastDay(LocalDate date, double maxC, double minC, double avgC, String conditionText) {
        this.date = date;
        this.maxC = maxC;
        this.minC = minC;
        this.avgC = avgC;
        this.conditionText = conditionText;
    }
}