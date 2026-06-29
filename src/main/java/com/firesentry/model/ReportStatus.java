package com.firesentry.model;

public final class ReportStatus {

    public static final String BARU = "BARU";
    public static final String DIPROSES = "DIPROSES";
    public static final String SELESAI = "SELESAI";

    public static final String[] WORKFLOW = {BARU, DIPROSES, SELESAI};

    private ReportStatus() {
    }
}
