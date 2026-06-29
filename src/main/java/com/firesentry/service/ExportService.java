package com.firesentry.service;

import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.FireReport;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;

public class ExportService {

    private static final Logger log = LoggerFactory.getLogger(ExportService.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final FireReportDAO reportDAO = new FireReportDAO();
    private final PhotoStorageService photoStorage = new PhotoStorageService();

    public Path exportCsv(List<FireReport> reports, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        Path file = targetDir.resolve("laporan_kebakaran_" + timestamp() + ".csv");
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write('\ufeff');
            w.write("ID,Lokasi,Tanggal,Pelapor,Penyebab,Keparahan,Kerugian,Skor,Level Risiko,Status,Latitude,Longitude,Foto\n");
            for (FireReport r : reports) {
                w.write(String.join(",",
                        csv(r.getId()),
                        csv(r.getLocation()),
                        csv(formatDate(r)),
                        csv(r.getReporterName()),
                        csv(r.getFireCause()),
                        csv(r.getSeverityLevel()),
                        csv(r.getEstimatedLoss()),
                        csv(r.getRiskScore()),
                        csv(r.getRiskLevel()),
                        csv(r.getStatus()),
                        csv(r.getLatitude()),
                        csv(r.getLongitude()),
                        csv(r.getPhotoPath())
                ));
                w.write("\n");
            }
        }
        log.info("CSV exported: {} laporan ke {}", reports.size(), file);
        return file;
    }

    public Path exportPdf(List<FireReport> reports, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        Path file = targetDir.resolve("laporan_kebakaran_" + timestamp() + ".pdf");

        try (PdfWriter writer = new PdfWriter(file.toFile());
             PdfDocument pdf = new PdfDocument(writer);
             Document doc = new Document(pdf)) {

            doc.add(new Paragraph("Fire Sentry - Laporan Kebakaran")
                    .setFontSize(18).setBold());
            doc.add(new Paragraph("Dicetak: " + LocalDateTime.now().format(DATE_FORMAT) +
                    " | Total: " + reports.size() + " laporan")
                    .setFontSize(10));
            doc.add(new Paragraph(" "));

            Table table = new Table(UnitValue.createPercentArray(new float[]{5, 15, 12, 10, 12, 8, 10, 8, 10, 10}));
            table.setWidth(UnitValue.createPercentValue(100));

            String[] headers = {"ID", "Lokasi", "Tanggal", "Pelapor", "Penyebab", "Keparahan", "Kerugian", "Skor", "Risiko", "Status"};
            for (String h : headers) {
                table.addHeaderCell(new Cell().add(new Paragraph(h).setBold().setFontSize(8)));
            }

            for (FireReport r : reports) {
                table.addCell(new Cell().add(new Paragraph(String.valueOf(r.getId())).setFontSize(8)));
                table.addCell(new Cell().add(new Paragraph(nullToEmpty(r.getLocation())).setFontSize(8)));
                table.addCell(new Cell().add(new Paragraph(formatDate(r)).setFontSize(8)));
                table.addCell(new Cell().add(new Paragraph(nullToEmpty(r.getReporterName())).setFontSize(8)));
                table.addCell(new Cell().add(new Paragraph(nullToEmpty(r.getFireCause())).setFontSize(8)));
                table.addCell(new Cell().add(new Paragraph(nullToEmpty(r.getSeverityLevel())).setFontSize(8)));
                table.addCell(new Cell().add(new Paragraph(r.getEstimatedLoss() != null
                        ? String.format("%,.0f", r.getEstimatedLoss()) : "-").setFontSize(8)));
                table.addCell(new Cell().add(new Paragraph(String.valueOf(r.getRiskScore())).setFontSize(8)));
                table.addCell(new Cell().add(new Paragraph(nullToEmpty(r.getRiskLevel())).setFontSize(8)));
                table.addCell(new Cell().add(new Paragraph(nullToEmpty(r.getStatus())).setFontSize(8)));
            }
            doc.add(table);
        }
        log.info("PDF exported: {} laporan ke {}", reports.size(), file);
        return file;
    }

    public Path exportXlsx(List<FireReport> reports, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        Path file = targetDir.resolve("laporan_kebakaran_" + timestamp() + ".xlsx");
        try (Workbook wb = new XSSFWorkbook(); OutputStream os = Files.newOutputStream(file)) {
            Sheet sheet = wb.createSheet("Laporan Kebakaran");
            String[] headers = {"ID", "Lokasi", "Tanggal", "Pelapor", "Penyebab", "Keparahan",
                    "Kerugian", "Skor", "Risiko", "Status", "Latitude", "Longitude"};
            Row headerRow = sheet.createRow(0);
            CellStyle headerStyle = wb.createCellStyle();
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            for (int i = 0; i < headers.length; i++) {
                org.apache.poi.ss.usermodel.Cell c = headerRow.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(headerStyle);
            }
            int rowNum = 1;
            for (FireReport r : reports) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(r.getId());
                row.createCell(1).setCellValue(nullToEmpty(r.getLocation()));
                row.createCell(2).setCellValue(formatDate(r));
                row.createCell(3).setCellValue(nullToEmpty(r.getReporterName()));
                row.createCell(4).setCellValue(nullToEmpty(r.getFireCause()));
                row.createCell(5).setCellValue(nullToEmpty(r.getSeverityLevel()));
                row.createCell(6).setCellValue(r.getEstimatedLoss() != null ? r.getEstimatedLoss().doubleValue() : 0);
                row.createCell(7).setCellValue(r.getRiskScore());
                row.createCell(8).setCellValue(nullToEmpty(r.getRiskLevel()));
                row.createCell(9).setCellValue(nullToEmpty(r.getStatus()));
                if (r.getLatitude() != null) row.createCell(10).setCellValue(r.getLatitude());
                if (r.getLongitude() != null) row.createCell(11).setCellValue(r.getLongitude());
            }
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
        }
        log.info("XLSX exported: {} laporan ke {}", reports.size(), file);
        return file;
    }

    public Path exportHtml(List<FireReport> reports, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        Path file = targetDir.resolve("laporan_kebakaran_" + timestamp() + ".html");
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
        html.append("<title>Fire Sentry - Laporan Kebakaran</title>");
        html.append("<style>");
        html.append("body{font-family:Segoe UI,Arial,sans-serif;margin:24px;color:#212529;}");
        html.append("h1{color:#b71c1c;margin-bottom:4px;}");
        html.append(".meta{color:#6c757d;font-size:12px;margin-bottom:20px;}");
        html.append("table{border-collapse:collapse;width:100%;margin-bottom:32px;}");
        html.append("th,td{border:1px solid #dee2e6;padding:8px 10px;font-size:12px;vertical-align:top;}");
        html.append("th{background:#f8f9fa;font-weight:600;}");
        html.append("tr:nth-child(even){background:#fafafa;}");
        html.append(".badge{display:inline-block;padding:2px 8px;border-radius:4px;font-weight:700;font-size:11px;color:#fff;}");
        html.append(".RENDAH{background:#2e7d32;}.SEDANG{background:#f57c00;}");
        html.append(".TINGGI{background:#ff6f00;}.SANGATTTINGGI{background:#c62828;}");
        html.append(".foto{max-width:120px;max-height:90px;border-radius:4px;border:1px solid #dee2e6;}");
        html.append("@media print{.no-print{display:none;}}");
        html.append("</style></head><body>");
        html.append("<h1>&#128293; Fire Sentry — Laporan Kebakaran</h1>");
        html.append("<p class='meta'>Dicetak: ").append(LocalDateTime.now().format(DATE_FORMAT))
                .append(" &nbsp;|&nbsp; Total laporan: ").append(reports.size()).append("</p>");
        html.append("<table><tr>");
        html.append("<th>ID</th><th>Lokasi</th><th>Tanggal</th><th>Pelapor</th>");
        html.append("<th>Penyebab</th><th>Keparahan</th><th>Kerugian (Rp)</th>");
        html.append("<th>Skor</th><th>Level Risiko</th><th>Status</th><th>Foto</th>");
        html.append("</tr>");

        for (FireReport r : reports) {
            String levelClass = r.getRiskLevel() != null
                    ? r.getRiskLevel().replace(" ", "T") : "";
            html.append("<tr>");
            html.append("<td>").append(r.getId()).append("</td>");
            html.append("<td>").append(escape(r.getLocation())).append("</td>");
            html.append("<td>").append(escape(formatDate(r))).append("</td>");
            html.append("<td>").append(escape(r.getReporterName())).append("</td>");
            html.append("<td>").append(escape(r.getFireCause())).append("</td>");
            html.append("<td>").append(escape(r.getSeverityLevel())).append("</td>");
            html.append("<td>").append(r.getEstimatedLoss() != null
                    ? String.format("%,.0f", r.getEstimatedLoss()) : "-").append("</td>");
            html.append("<td>").append(r.getRiskScore()).append("</td>");
            html.append("<td><span class='badge ").append(levelClass).append("'>")
                    .append(escape(r.getRiskLevel())).append("</span></td>");
            html.append("<td>").append(escape(r.getStatus())).append("</td>");

            html.append("<td>");
            if (r.getPhotoPath() != null && !r.getPhotoPath().isBlank()) {
                try {
                    Path photoPath = photoStorage.resolvePhoto(r.getPhotoPath());
                    if (photoPath != null && photoPath.toFile().exists()) {
                        byte[] photoBytes = Files.readAllBytes(photoPath);
                        String ext = photoPath.getFileName().toString().toLowerCase();
                        String mime = ext.endsWith(".png") ? "image/png" : "image/jpeg";
                        String b64 = Base64.getEncoder().encodeToString(photoBytes);
                        html.append("<img class='foto' src='data:").append(mime)
                                .append(";base64,").append(b64).append("' alt='foto'/>");
                    } else {
                        html.append("<span style='color:#6c757d'>-</span>");
                    }
                } catch (IOException ex) {
                    html.append("<span style='color:#6c757d'>-</span>");
                }
            } else {
                html.append("-");
            }
            html.append("</td></tr>");
        }

        html.append("</table>");
        html.append("<p class='no-print' style='color:#6c757d;font-size:12px'>");
        html.append("<i>Tekan Ctrl+P &rarr; Save as PDF untuk menyimpan sebagai PDF.</i></p>");
        html.append("</body></html>");
        Files.writeString(file, html.toString(), StandardCharsets.UTF_8);
        return file;
    }

    public List<FireReport> loadAllForExport(boolean admin, int reporterId) throws Exception {
        return admin ? reportDAO.getAllReports() : reportDAO.getReportsByReporter(reporterId);
    }

    private String formatDate(FireReport r) {
        return r.getReportDate() != null ? r.getReportDate().format(DATE_FORMAT) : "-";
    }

    private String csv(Object value) {
        if (value == null) return "\"\"";
        String text = String.valueOf(value).replace("\"", "\"\"");
        return "\"" + text + "\"";
    }

    private String escape(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String nullToEmpty(String s) {
        return s != null ? s : "";
    }

    private String timestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    }
}
