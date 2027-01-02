package com.nishtha.incident_management.report;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class IncidentReportExportService {

    public byte[] exportToCsv(List<IncidentReportResponse> incidents) {

        StringBuilder csv = new StringBuilder();

        csv.append("Incident ID,Title,Status,Priority,Severity,Category,")
                .append("Department,Assigned Team,Created At,Resolved At,")
                .append("Resolution Notes\n");

        for (IncidentReportResponse incident : incidents) {

            csv.append(incident.incidentId()).append(",");
            csv.append(escapeCsv(incident.title())).append(",");
            csv.append(escapeCsv(incident.status())).append(",");
            csv.append(escapeCsv(incident.priority())).append(",");
            csv.append(escapeCsv(incident.severity())).append(",");
            csv.append(escapeCsv(incident.category())).append(",");
            csv.append(escapeCsv(incident.department())).append(",");
            csv.append(escapeCsv(incident.assignedTeam())).append(",");
            csv.append(escapeCsv(
                    incident.createdAt() != null
                            ? incident.createdAt().toString() : ""
            )).append(",");
            csv.append(escapeCsv(
                    incident.resolvedAt() != null
                            ? incident.resolvedAt().toString() : ""
            )).append(",");
            csv.append(escapeCsv(incident.resolutionNotes()));

            csv.append("\n");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportToPdf(List<IncidentReportResponse> incidents)
            throws IOException {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            PDType1Font regularFont =
                    new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            PDType1Font boldFont =
                    new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDPageContentStream contentStream =
                    new PDPageContentStream(document, page);

            float y = 790;

            contentStream.beginText();
            contentStream.setFont(boldFont, 18);
            contentStream.newLineAtOffset(50, y);
            contentStream.showText("Incident Management Report");
            contentStream.endText();

            y -= 35;

            List<String> lines = new ArrayList<>();

            lines.add("Total incidents in report: " + incidents.size());
            lines.add("----------------------------------------");

            for (IncidentReportResponse incident : incidents) {

                lines.add("Incident ID: " + incident.incidentId());
                lines.add("Title: " + safeText(incident.title()));
                lines.add("Status: " + safeText(incident.status()));
                lines.add("Priority: " + safeText(incident.priority()));
                lines.add("Severity: " + safeText(incident.severity()));
                lines.add("Category: " + safeText(incident.category()));
                lines.add("Department: " + safeText(incident.department()));
                lines.add("Assigned Team: " + safeText(incident.assignedTeam()));

                lines.add("Created At: " +
                        safeText(incident.createdAt() != null
                                ? incident.createdAt().toString() : ""));

                lines.add("Resolved At: " +
                        safeText(incident.resolvedAt() != null
                                ? incident.resolvedAt().toString() : ""));

                lines.add("Resolution Notes: " +
                        safeText(incident.resolutionNotes()));

                lines.add("----------------------------------------");
            }

            for (String line : lines) {

                List<String> wrappedLines = wrapText(line, 90);

                for (String wrappedLine : wrappedLines) {

                    if (y < 50) {

                        contentStream.close();

                        page = new PDPage(PDRectangle.A4);
                        document.addPage(page);

                        contentStream =
                                new PDPageContentStream(document, page);

                        y = 790;
                    }

                    contentStream.beginText();
                    contentStream.setFont(regularFont, 9);
                    contentStream.newLineAtOffset(50, y);
                    contentStream.showText(wrappedLine);
                    contentStream.endText();

                    y -= 14;
                }
            }

            contentStream.close();

            document.save(outputStream);

            return outputStream.toByteArray();
        }
    }

    private String escapeCsv(String value) {

        if (value == null) {
            return "";
        }

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String safeText(String value) {

        if (value == null || value.isBlank()) {
            return "N/A";
        }

        return value.replaceAll("[^\\x20-\\x7E]", "?");
    }

    private List<String> wrapText(String text, int maxLength) {

        List<String> result = new ArrayList<>();

        if (text.length() <= maxLength) {
            result.add(text);
            return result;
        }

        for (int i = 0; i < text.length(); i += maxLength) {

            result.add(
                    text.substring(
                            i,
                            Math.min(i + maxLength, text.length())
                    )
            );
        }

        return result;
    }
}