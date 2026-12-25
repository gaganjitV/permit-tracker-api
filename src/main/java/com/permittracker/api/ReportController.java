package com.permittracker.api;

import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.ApplicationType;
import com.permittracker.domain.Reports;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff only (see SecurityConfig). */
@RestController
@RequestMapping("/reports")
public class ReportController {

    private final Reports reports;

    public ReportController(Reports reports) {
        this.reports = reports;
    }

    @GetMapping("/by-status")
    public Map<ApplicationStatus, Long> byStatus() {
        return reports.countByStatus();
    }

    @GetMapping("/by-type")
    public Map<ApplicationType, Long> byType() {
        return reports.countByType();
    }

    @GetMapping("/by-clerk")
    public List<ClerkLine> byClerk() {
        return reports.decisionsByClerk().stream()
                .map(line -> new ClerkLine(line.clerk(), line.decisions(), line.averageTime().toSeconds()))
                .toList();
    }

    @GetMapping("/processing-time")
    public ProcessingTime processingTime() {
        return new ProcessingTime(reports.averageProcessingTime().map(Duration::toSeconds).orElse(null));
    }

    public record ClerkLine(String clerk, long decisions, long averageSeconds) {
    }

    /** averageSeconds is null when nothing has been decided yet. */
    public record ProcessingTime(Long averageSeconds) {
    }
}
