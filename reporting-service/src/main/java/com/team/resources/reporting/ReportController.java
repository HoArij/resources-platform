package com.team.resources.reporting;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.ByteArrayOutputStream;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    public record Row(String name, double hours, double cost) {}

    private final ResourceApi resources;
    private final AllocationApi allocations;

    public ReportController(ResourceApi resources, AllocationApi allocations) {
        this.resources = resources;
        this.allocations = allocations;
    }

    @GetMapping("/dashboard")
    public List<Row> dashboard(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        var all = allocations.list();
        return resources.list().stream().map(r -> {
            double hours = 0;
            for (var a : all) {
                if (!a.resourceId().equals(r.id())) continue;
                for (var d = from; !d.isAfter(to); d = d.plusDays(1)) {
                    if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
                    if (!d.isBefore(a.startDate()) && !d.isAfter(a.endDate())) {
                        hours += r.capacityHoursPerDay() * a.percentage() / 100;
                    }
                }
            }
            return new Row(r.name(), hours, hours * r.unitCost());
        }).toList();
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> excel(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to)
            throws Exception {
        var out = new ByteArrayOutputStream();
        try (var book = new XSSFWorkbook()) {
            var sheet = book.createSheet("Rapport");
            var head = sheet.createRow(0);
            head.createCell(0).setCellValue("Ressource");
            head.createCell(1).setCellValue("Heures");
            head.createCell(2).setCellValue("Coût");
            for (var r : dashboard(from, to)) {
                var line = sheet.createRow(sheet.getLastRowNum() + 1);
                line.createCell(0).setCellValue(r.name());
                line.createCell(1).setCellValue(r.hours());
                line.createCell(2).setCellValue(r.cost());
            }
            book.write(out);
        }
        return file("rapport.xlsx", out.toByteArray());
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> pdf(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        var out = new ByteArrayOutputStream();
        var doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();
        doc.add(new Paragraph("Rapport du " + from + " au " + to));
        var table = new PdfPTable(3);
        table.setSpacingBefore(12);
        for (var h : List.of("Ressource", "Heures", "Coût")) table.addCell(h);
        for (var r : dashboard(from, to)) {
            table.addCell(r.name());
            table.addCell(String.valueOf(r.hours()));
            table.addCell(String.valueOf(r.cost()));
        }
        doc.add(table);
        doc.close();
        return file("rapport.pdf", out.toByteArray());
    }

    private ResponseEntity<byte[]> file(String name, byte[] bytes) {
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=" + name)
                .header("Content-Type", "application/octet-stream")
                .body(bytes);
    }
}