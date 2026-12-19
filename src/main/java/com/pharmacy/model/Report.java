package com.pharmacy.model;

import com.pharmacy.enums.ReportType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Report {
    private int reportId;
    private com.pharmacy.enums.ReportType reportType;
    private java.time.LocalDateTime generatedDate;
    private java.time.LocalDate startDate;
    private java.time.LocalDate endDate;
    private int userId;

    public Report() {
    }

    public Report(int reportId, com.pharmacy.enums.ReportType reportType, java.time.LocalDateTime generatedDate, java.time.LocalDate startDate, java.time.LocalDate endDate, int userId) {
        this.reportId = reportId;
        this.reportType = reportType;
        this.generatedDate = generatedDate;
        this.startDate = startDate;
        this.endDate = endDate;
        this.userId = userId;
    }

    public int getReportId() {
        return reportId;
    }

    public void setReportId(int reportId) {
        this.reportId = reportId;
    }

    public com.pharmacy.enums.ReportType getReportType() {
        return reportType;
    }

    public void setReportType(com.pharmacy.enums.ReportType reportType) {
        this.reportType = reportType;
    }

    public java.time.LocalDateTime getGeneratedDate() {
        return generatedDate;
    }

    public void setGeneratedDate(java.time.LocalDateTime generatedDate) {
        this.generatedDate = generatedDate;
    }

    public java.time.LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(java.time.LocalDate startDate) {
        this.startDate = startDate;
    }

    public java.time.LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(java.time.LocalDate endDate) {
        this.endDate = endDate;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }
}