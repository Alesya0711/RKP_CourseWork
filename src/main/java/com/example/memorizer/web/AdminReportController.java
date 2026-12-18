package com.example.memorizer.web;

import com.example.memorizer.dto.ActivityRow;
import com.example.memorizer.dto.StatsFilter;
import com.example.memorizer.report.ExcelReportWriter;
import com.example.memorizer.report.PdfReportWriter;
import com.example.memorizer.service.AdminReportService;
import com.example.memorizer.service.ReportService;
import com.example.memorizer.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/** Отчёт администратора об активности пользователей (доступен только роли ADMIN). */
@Controller
@RequestMapping("/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {

    private final StatsService statsService;
    private final AdminReportService adminReportService;
    private final ReportService reportService;
    private final ExcelReportWriter excelWriter;
    private final PdfReportWriter pdfWriter;

    @GetMapping
    public String page(@ModelAttribute("filter") StatsFilter filter, Model model) {
        StatsFilter normalized = statsService.normalize(filter);
        model.addAttribute("filter", normalized);
        model.addAttribute("rows", adminReportService.activity(normalized.getFrom(), normalized.getTo()));
        return "admin-reports";
    }

    @GetMapping("/export/xlsx")
    public ResponseEntity<byte[]> exportExcel(@ModelAttribute StatsFilter filter) {
        StatsFilter f = statsService.normalize(filter);
        byte[] body = excelWriter.write(build(f));
        return FileResponses.attachment(body, fileName(f, "xlsx"), FileResponses.XLSX);
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf(@ModelAttribute StatsFilter filter) {
        StatsFilter f = statsService.normalize(filter);
        byte[] body = pdfWriter.write(build(f));
        return FileResponses.attachment(body, fileName(f, "pdf"), FileResponses.PDF);
    }

    private com.example.memorizer.report.ReportData build(StatsFilter f) {
        List<ActivityRow> rows = adminReportService.activity(f.getFrom(), f.getTo());
        return reportService.activityReport(f.getFrom(), f.getTo(), rows);
    }

    private String fileName(StatsFilter f, String extension) {
        return "activity_" + f.getFrom() + "_" + f.getTo() + "." + extension;
    }
}
