package com.example.euribortracker.domain.model;

public enum EuriborTenor {
    ONE_MONTH("1M", "FM.M.U2.EUR.RT.MM.EURIBOR1MD_.HSTA"),
    THREE_MONTH("3M", "FM.M.U2.EUR.RT.MM.EURIBOR3MD_.HSTA"),
    SIX_MONTH("6M", "FM.M.U2.EUR.RT.MM.EURIBOR6MD_.HSTA"),
    TWELVE_MONTH("12M", "FM.M.U2.EUR.RT.MM.EURIBOR1YD_.HSTA");

    private final String displayName;
    private final String ecbSeriesKey;

    EuriborTenor(String displayName, String ecbSeriesKey) {
        this.displayName = displayName;
        this.ecbSeriesKey = ecbSeriesKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEcbSeriesKey() {
        return ecbSeriesKey;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
