package com.firesentry.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ReportFilter {

    private String keyword = "";
    private String riskLevel = "Semua";
    private String status = "Semua";
    private Integer reporterId;
    private LocalDate dateFrom;
    private LocalDate dateTo;
    private BigDecimal lossMin;
    private BigDecimal lossMax;

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getReporterId() { return reporterId; }
    public void setReporterId(Integer reporterId) { this.reporterId = reporterId; }

    public LocalDate getDateFrom() { return dateFrom; }
    public void setDateFrom(LocalDate dateFrom) { this.dateFrom = dateFrom; }

    public LocalDate getDateTo() { return dateTo; }
    public void setDateTo(LocalDate dateTo) { this.dateTo = dateTo; }

    public BigDecimal getLossMin() { return lossMin; }
    public void setLossMin(BigDecimal lossMin) { this.lossMin = lossMin; }

    public BigDecimal getLossMax() { return lossMax; }
    public void setLossMax(BigDecimal lossMax) { this.lossMax = lossMax; }

    public boolean hasRiskFilter() {
        return riskLevel != null && !riskLevel.isBlank() && !"Semua".equalsIgnoreCase(riskLevel);
    }

    public boolean hasStatusFilter() {
        return status != null && !status.isBlank() && !"Semua".equalsIgnoreCase(status);
    }

    public boolean hasKeyword() {
        return keyword != null && !keyword.isBlank();
    }

    public boolean hasDateFrom() { return dateFrom != null; }
    public boolean hasDateTo()   { return dateTo  != null; }
    public boolean hasLossMin() { return lossMin != null; }
    public boolean hasLossMax() { return lossMax != null; }
}
