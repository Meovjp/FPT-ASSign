package com.devteria.profile.controller;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.devteria.profile.dto.report.ReportFormat;
import com.devteria.profile.dto.report.UserProfileReportColumn;
import com.devteria.profile.service.ReportService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/user-profile")
    public ResponseEntity<ByteArrayResource> exportUserProfileReport(
            @RequestParam(defaultValue = "PDF") ReportFormat format,
            @RequestParam(required = false) List<String> columns,
            @RequestParam(defaultValue = "false") boolean preview)
    {
        Set<UserProfileReportColumn> selectedColumns = parseColumns(columns);

        byte[] fileBytes = reportService.exportUserProfileReport(format, selectedColumns);

        String filename = "user-profile-report." + format.name().toLowerCase();

        // Logic xác định xem trực tiếp hay tải về
        ContentDisposition contentDisposition = preview && format == ReportFormat.PDF
                ? ContentDisposition.inline().filename(filename).build() // Xem trực tiếp
                : ContentDisposition.attachment().filename(filename).build(); // Tải về
        MediaType mediaType = format == ReportFormat.PDF
                ? MediaType.APPLICATION_PDF
                : MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(filename)
                                .build()
                                .toString())
                .contentType(mediaType)
                .body(new ByteArrayResource(fileBytes));
    }

    private Set<UserProfileReportColumn> parseColumns(List<String> columns) {
        if (columns == null || columns.isEmpty()) {
            return EnumSet.noneOf(UserProfileReportColumn.class);
        }

        Set<UserProfileReportColumn> result = EnumSet.noneOf(UserProfileReportColumn.class);
        for (String raw : columns) {
            if (raw == null || raw.isBlank()) continue;
            try {
                result.add(UserProfileReportColumn.valueOf(raw.trim().toUpperCase()));
            } catch (IllegalArgumentException ignored) {
                // ignore unknown values
            }
        }
        return result;
    }
}
