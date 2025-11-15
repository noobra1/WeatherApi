package com.model;

import java.time.LocalDate;

public class HistoryDay {
    public final LocalDate date;
    public final double avgC;
    public final String conditionText;

    public HistoryDay(LocalDate date, double avgC, String conditionText) {
        this.date = date;
        this.avgC = avgC;
        this.conditionText = conditionText;
    }
}