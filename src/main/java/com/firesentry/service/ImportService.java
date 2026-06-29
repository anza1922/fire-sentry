package com.firesentry.service;

import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.FireReport;
import com.firesentry.model.ReportStatus;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ImportService {

    private static final Logger log = LoggerFactory.getLogger(ImportService.class);
    private final FireReportDAO reportDAO = new FireReportDAO();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public ImportResult importCsv(Path file, int reporterId) throws IOException {
        List<String> errors = new ArrayList<>();
        int success = 0;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new FileInputStream(file.toFile()), StandardCharsets.UTF_8))) {
            String header = br.readLine();
            if (header == null) return new ImportResult(0, List.of("File kosong"));
            String line;
            int lineNum = 1;
            while ((line = br.readLine()) != null) {
                lineNum++;
                try {
                    String[] cols = parseCsvLine(line);
                    if (cols.length < 5) {
                        errors.add("Baris " + lineNum + ": jumlah kolom kurang");
                        continue;
                    }
                    FireReport r = new FireReport();
                    r.setLocation(cols[0].trim());
                    r.setFireCause(cols.length > 1 ? cols[1].trim() : "");
                    r.setSeverityLevel(cols.length > 2 ? cols[2].trim() : "Ringan");
                    r.setEstimatedLoss(cols.length > 3 ? new BigDecimal(cols[3].trim().replace(",", "")) : BigDecimal.ZERO);
                    r.setDescription(cols.length > 4 ? cols[4].trim() : "");
                    r.setReportDate(LocalDateTime.now());
                    r.setReporterId(reporterId);
                    r.setStatus(ReportStatus.BARU);
                    int freq = reportDAO.countReportsByLocation(r.getLocation());
                    int score = RiskCalculator.calculateScore(r.getSeverityLevel(), r.getEstimatedLoss(), freq);
                    r.setRiskScore(score);
                    r.setRiskLevel(RiskCalculator.getRiskLevel(score));
                    reportDAO.addReport(r);
                    success++;
                } catch (Exception ex) {
                    errors.add("Baris " + lineNum + ": " + ex.getMessage());
                }
            }
        }
        log.info("Import CSV: {} sukses, {} gagal dari {}", success, errors.size(), file);
        return new ImportResult(success, errors);
    }

    public ImportResult importExcel(Path file, int reporterId) throws IOException {
        List<String> errors = new ArrayList<>();
        int success = 0;
        try (Workbook wb = new XSSFWorkbook(file.toFile())) {
            Sheet sheet = wb.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                try {
                    String location = getCellStr(row.getCell(0));
                    if (location.isEmpty()) continue;
                    FireReport r = new FireReport();
                    r.setLocation(location);
                    r.setFireCause(getCellStr(row.getCell(1)));
                    r.setSeverityLevel(getCellStr(row.getCell(2), "Ringan"));
                    r.setEstimatedLoss(BigDecimal.valueOf(row.getCell(3).getNumericCellValue()));
                    r.setDescription(getCellStr(row.getCell(4)));
                    r.setReportDate(LocalDateTime.now());
                    r.setReporterId(reporterId);
                    r.setStatus(ReportStatus.BARU);
                    int freq = reportDAO.countReportsByLocation(r.getLocation());
                    int score = RiskCalculator.calculateScore(r.getSeverityLevel(), r.getEstimatedLoss(), freq);
                    r.setRiskScore(score);
                    r.setRiskLevel(RiskCalculator.getRiskLevel(score));
                    reportDAO.addReport(r);
                    success++;
                } catch (Exception ex) {
                    errors.add("Baris " + (i + 1) + ": " + ex.getMessage());
                }
            }
        } catch (org.apache.poi.openxml4j.exceptions.InvalidFormatException e) {
            throw new IOException("Format Excel tidak valid: " + e.getMessage(), e);
        }
        log.info("Import Excel: {} sukses, {} gagal", success, errors.size());
        return new ImportResult(success, errors);
    }

    private String getCellStr(Cell cell) { return getCellStr(cell, ""); }

    private String getCellStr(Cell cell, String def) {
        if (cell == null) return def;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            default -> def;
        };
    }

    private String[] parseCsvLine(String line) {
        List<String> cols = new ArrayList<>();
        boolean inQuote = false;
        StringBuilder cur = new StringBuilder();
        for (char c : line.toCharArray()) {
            if (c == '"') { inQuote = !inQuote; continue; }
            if (c == ',' && !inQuote) { cols.add(cur.toString().trim()); cur = new StringBuilder(); continue; }
            cur.append(c);
        }
        cols.add(cur.toString().trim());
        return cols.toArray(new String[0]);
    }

    public record ImportResult(int success, List<String> errors) {
        public String summary() {
            return success + " laporan berhasil diimport" + (errors.isEmpty() ? "" : ", " + errors.size() + " gagal");
        }
    }
}
