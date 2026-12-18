package com.example.memorizer.web;

import com.example.memorizer.dto.StatsFilter;
import com.example.memorizer.dto.StatsReport;
import com.example.memorizer.report.ExcelReportWriter;
import com.example.memorizer.report.PdfReportWriter;
import com.example.memorizer.service.ReportService;
import com.example.memorizer.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

/** Статистика обучения и выгрузка отчётов пользователя. */
@Controller
@RequestMapping("/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;
    private final ReportService reportService;
    private final ExcelReportWriter excelWriter;
    private final PdfReportWriter pdfWriter;
    private final CurrentUserResolver current;

    @GetMapping
    public String stats(@ModelAttribute("filter") StatsFilter filter, Authentication auth, Model model) {
        StatsReport report = statsService.build(current.id(auth), filter);
        model.addAttribute("filter", statsService.normalize(filter));
        model.addAttribute("report", report);
        return "stats";
    }

    @GetMapping("/export/xlsx")
    public ResponseEntity<byte[]> exportExcel(@ModelAttribute StatsFilter filter, Authentication auth) {
        StatsReport report = statsService.build(current.id(auth), filter);
        byte[] body = excelWriter.write(reportService.userReport(auth.getName(), report));
        return FileResponses.attachment(body, fileName(report, "xlsx"), FileResponses.XLSX);
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf(@ModelAttribute StatsFilter filter, Authentication auth) {
        StatsReport report = statsService.build(current.id(auth), filter);
        byte[] body = pdfWriter.write(reportService.userReport(auth.getName(), report));
        return FileResponses.attachment(body, fileName(report, "pdf"), FileResponses.PDF);
    }

    private String fileName(StatsReport report, String extension) {
        return "report_" + report.getFrom() + "_" + report.getTo() + "." + extension;
    }
}
