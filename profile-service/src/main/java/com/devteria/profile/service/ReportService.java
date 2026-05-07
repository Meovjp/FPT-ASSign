package com.devteria.profile.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.devteria.profile.dto.report.ProfileReportDTO;
import com.devteria.profile.dto.report.ReportFormat;
import com.devteria.profile.dto.report.UserProfileReportColumn;
import com.devteria.profile.dto.report.UserReportDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;
import org.springframework.util.StreamUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private static final String REPORT_PATH = "jasper/reports/user-profile/user-profile-report.jrxml";

    private final ReportDataService reportDataService;
    private final AtomicReference<JasperReport> compiledReportCache = new AtomicReference<>();

    /**
     * Wrapper giữ tương thích với controller hiện tại.
     * buildUserProfileReport(...).
     */
    public byte[] exportUserProfileReport(ReportFormat format, Set<UserProfileReportColumn> selectedColumns) {
        try {
            JasperPrint jasperPrint = buildUserProfileReport(selectedColumns);

            return switch (format) {
                case PDF -> net.sf.jasperreports.engine.JasperExportManager.exportReportToPdf(jasperPrint);
                case XLSX -> exportXlsx(jasperPrint);
            };
        } catch (Exception ex) {
            log.error("Failed to export Jasper report", ex);
            throw new RuntimeException("Failed to export Jasper report", ex);
        }
    }

    /**
     *  load JRXML, build params, fill JasperPrint.
     */
    public JasperPrint buildUserProfileReport(Set<UserProfileReportColumn> selectedColumns) {
        try {
            JasperReport report = loadAndCompileReport();
            Map<String, Object> parameters = buildReportParameters(selectedColumns);

            return JasperFillManager.fillReport(report, parameters, new JREmptyDataSource(1));
        } catch (Exception ex) {
            log.error("Failed to build JasperPrint for user profile report", ex);
            throw new RuntimeException("Failed to build JasperPrint for user profile report", ex);
        }
    }

    private Map<String, Object> buildReportParameters(Set<UserProfileReportColumn> selectedColumns) {
        Map<String, Object> params = new HashMap<>();

        List<UserReportDTO> userRows = reportDataService.fetchUserRows();
        List<ProfileReportDTO> profileRows = reportDataService.fetchProfileRows();

//                //params.put("REPORT_TITLE", "User & Profile Report");
//                //params.put("SUBTITLE", "Exported from MySQL data");

        params.put("USER_LIST", userRows);
        params.put("PROFILE_LIST", profileRows);
        try {
            ClassPathResource logoResource =
                    new ClassPathResource("jasper/reports/user-profile/exim.jpg");

            byte[] logoBytes = StreamUtils.copyToByteArray(logoResource.getInputStream());
            params.put("LOGO_PATH", new ByteArrayInputStream(logoBytes));
        } catch (IOException e) {
            throw new RuntimeException("Cannot load logo image", e);
        }
        applyColumnVisibility(params, selectedColumns);
        return params;
    }

    private void applyColumnVisibility(Map<String, Object> params, Set<UserProfileReportColumn> selectedColumns) {
        Set<UserProfileReportColumn> effectiveColumns = (selectedColumns == null || selectedColumns.isEmpty())
                ? EnumSet.allOf(UserProfileReportColumn.class)
                : EnumSet.copyOf(selectedColumns);

        for (UserProfileReportColumn column : UserProfileReportColumn.values()) {
            params.put(column.getParameterName(), effectiveColumns.contains(column));
        }
    }

    private JasperReport loadAndCompileReport() throws IOException, JRException {
        JasperReport cached = compiledReportCache.get();
        if (cached != null) {
            return cached;
        }

        synchronized (compiledReportCache) {
            cached = compiledReportCache.get();
            if (cached != null) {
                return cached;
            }

            try (InputStream inputStream = new ClassPathResource(REPORT_PATH).getInputStream()) {
                JasperReport compiled = JasperCompileManager.compileReport(inputStream);
                compiledReportCache.set(compiled);
                return compiled;
            }
        }
    }

    private byte[] exportXlsx(JasperPrint jasperPrint) throws JRException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        JRXlsxExporter exporter = new JRXlsxExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputStream));

        SimpleXlsxReportConfiguration configuration = new SimpleXlsxReportConfiguration();
        configuration.setDetectCellType(true);
        configuration.setOnePagePerSheet(false);
        configuration.setIgnorePageMargins(true);
        configuration.setWhitePageBackground(false);
        configuration.setRemoveEmptySpaceBetweenRows(true);
        configuration.setRemoveEmptySpaceBetweenColumns(true);

        exporter.setConfiguration(configuration);
        exporter.exportReport();

        return outputStream.toByteArray();
    }
}
