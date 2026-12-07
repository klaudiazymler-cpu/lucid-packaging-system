package com.opakowania.demo.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.opakowania.demo.api.CalculateProductsRequest.ProductItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class PdfReportService {

    @Value("${company.name:}")
    private String companyName;

    @Value("${company.address:}")
    private String companyAddress;

    @Value("${company.vat-id:}")
    private String companyVatId;

    @Value("${company.lucid-id:}")
    private String companyLucidId;

    @Value("${company.reclay-id:}")
    private String companyReclayId;

    public byte[] generatePackagingReport(
            String orderId,
            List<ProductItem> items,
            Map<String, Double> weightsByMaterial,
            double totalWeight
    ) {
        return generatePackagingReport(orderId, items, weightsByMaterial, totalWeight, "de");
    }

    public byte[] generatePackagingReport(
            String orderId,
            List<ProductItem> items,
            Map<String, Double> weightsByMaterial,
            double totalWeight,
            String lang
    ) {
        String normalizedLang = normalizeLang(lang);
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            String encoding = "pl".equals(normalizedLang) ? BaseFont.CP1250 : BaseFont.CP1252;
            BaseFont baseHelvetica = BaseFont.createFont(BaseFont.HELVETICA, encoding, BaseFont.NOT_EMBEDDED);
            BaseFont baseHelveticaBold = BaseFont.createFont(BaseFont.HELVETICA_BOLD, encoding, BaseFont.NOT_EMBEDDED);

            Font titleFont = new Font(baseHelveticaBold, 16, Font.NORMAL, Color.DARK_GRAY);
            Font sectionFont = new Font(baseHelveticaBold, 9, Font.NORMAL, Color.DARK_GRAY);
            Font infoFont = new Font(baseHelvetica, 9, Font.NORMAL, Color.DARK_GRAY);
            Font tableHeaderFont = new Font(baseHelveticaBold, 10, Font.NORMAL, Color.BLACK);
            Font tableBodyFont = new Font(baseHelvetica, 9, Font.NORMAL, Color.BLACK);
            Font totalFont = new Font(baseHelveticaBold, 10, Font.NORMAL, Color.BLACK);

            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{50f, 50f});
            headerTable.getDefaultCell().setBorder(Rectangle.NO_BORDER);

            String titleText = switch (normalizedLang) {
                case "pl" -> "Raport Masy Opakowań\n(LUCID / VerpackG)";
                case "en" -> "Packaging Mass Report\n(LUCID / VerpackG)";
                default -> "Verpackungsmengen-Bericht\n(LUCID / VerpackG)";
            };

            Paragraph titlePara = new Paragraph(titleText, titleFont);
            PdfPCell titleCell = new PdfPCell(titlePara);
            titleCell.setBorder(Rectangle.NO_BORDER);
            titleCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            headerTable.addCell(titleCell);

            PdfPCell logoCell = new PdfPCell();
            logoCell.setBorder(Rectangle.NO_BORDER);
            logoCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

            try {
                ClassPathResource logoResource = new ClassPathResource("logo.png");
                if (logoResource.exists()) {
                    try (InputStream is = logoResource.getInputStream()) {
                        byte[] logoBytes = is.readAllBytes();
                        Image logo = Image.getInstance(logoBytes);
                        logo.scaleToFit(260, 110);
                        logo.setAlignment(Element.ALIGN_RIGHT);
                        logoCell.addElement(logo);
                    }
                }
            } catch (Exception ignored) {
            }
            headerTable.addCell(logoCell);
            headerTable.setSpacingAfter(15);
            document.add(headerTable);

            PdfPTable metaTable = new PdfPTable(2);
            metaTable.setWidthPercentage(100);
            metaTable.setWidths(new float[]{55f, 45f});
            metaTable.getDefaultCell().setBorder(Rectangle.NO_BORDER);

            String producerHeader = switch (normalizedLang) {
                case "pl" -> "Wprowadzający opakowania (Podmiot):\n";
                case "en" -> "Producer / Distributor:\n";
                default -> "Inverkehrbringer (Hersteller):\n";
            };
            String vatLabel = switch (normalizedLang) {
                case "pl" -> "NIP / USt-IdNr.: ";
                case "en" -> "VAT ID: ";
                default -> "USt-IdNr.: ";
            };
            String lucidLabel = switch (normalizedLang) {
                case "pl" -> "Nr rej. LUCID: ";
                case "en" -> "LUCID Reg. No.: ";
                default -> "LUCID-Reg.-Nr.: ";
            };
            String reclayLabel = switch (normalizedLang) {
                case "pl" -> "Nr umowy Reclay: ";
                case "en" -> "Reclay Contract No.: ";
                default -> "Reclay Vertrags-Nr.: ";
            };

            Paragraph companyDetails = new Paragraph();
            companyDetails.add(new Phrase(producerHeader, sectionFont));
            companyDetails.add(new Phrase(companyName + "\n", infoFont));
            companyDetails.add(new Phrase(companyAddress + "\n", infoFont));
            companyDetails.add(new Phrase(vatLabel + companyVatId + "\n", infoFont));
            companyDetails.add(new Phrase(lucidLabel + companyLucidId + "\n", infoFont));
            if (companyReclayId != null && !companyReclayId.isBlank()) {
                companyDetails.add(new Phrase(reclayLabel + companyReclayId, infoFont));
            }
            PdfPCell leftCell = new PdfPCell(companyDetails);
            leftCell.setBorder(Rectangle.NO_BORDER);
            metaTable.addCell(leftCell);

            int totalQuantity = items.stream().mapToInt(ProductItem::quantity).sum();
            String currentDate = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            String reportHeader = switch (normalizedLang) {
                case "pl" -> "Dane raportu:\n";
                case "en" -> "Report Details:\n";
                default -> "Berichtsangaben:\n";
            };
            String refLabel = switch (normalizedLang) {
                case "pl" -> "ID referencyjne: ";
                case "en" -> "Reference ID: ";
                default -> "Referenz-ID: ";
            };
            String dateLabel = switch (normalizedLang) {
                case "pl" -> "Data wygenerowania: ";
                case "en" -> "Generated on: ";
                default -> "Erstellungsdatum: ";
            };
            String qtyLabel = switch (normalizedLang) {
                case "pl" -> "Łączna liczba sztuk: " + totalQuantity + " szt.\n";
                case "en" -> "Total quantity: " + totalQuantity + " pcs\n";
                default -> "Gesamtstückzahl: " + totalQuantity + " Stk.\n";
            };
            String statusLabel = switch (normalizedLang) {
                case "pl" -> "Status: Zakończony / Zweryfikowany";
                case "en" -> "Status: Completed / Verified";
                default -> "Status: Abgeschlossen / Geprüft";
            };

            Paragraph reportDetails = new Paragraph();
            reportDetails.add(new Phrase(reportHeader, sectionFont));
            reportDetails.add(new Phrase(refLabel + orderId + "\n", infoFont));
            reportDetails.add(new Phrase(dateLabel + currentDate + "\n", infoFont));
            reportDetails.add(new Phrase(qtyLabel, infoFont));
            reportDetails.add(new Phrase(statusLabel, infoFont));
            PdfPCell rightCell = new PdfPCell(reportDetails);
            rightCell.setBorder(Rectangle.NO_BORDER);
            metaTable.addCell(rightCell);

            metaTable.setSpacingAfter(15);
            document.add(metaTable);

            String sec1Title = switch (normalizedLang) {
                case "pl" -> "1. Uwzględnione pozycje / produkty";
                case "en" -> "1. Included Items / Products";
                default -> "1. Enthaltene Artikel / Packstücke";
            };
            String colSku = switch (normalizedLang) {
                case "pl" -> "Nazwa produktu / SKU";
                case "en" -> "Product Identifier / SKU";
                default -> "Artikelbezeichnung / SKU";
            };
            String colQty = switch (normalizedLang) {
                case "pl" -> "Ilość [szt.]";
                case "en" -> "Quantity [pcs]";
                default -> "Menge [Stk.]";
            };

            Paragraph itemsHeader = new Paragraph(sec1Title, new Font(baseHelveticaBold, 11, Font.NORMAL, Color.DARK_GRAY));
            itemsHeader.setSpacingAfter(6);
            document.add(itemsHeader);

            PdfPTable itemsTable = new PdfPTable(2);
            itemsTable.setWidthPercentage(100);
            itemsTable.setWidths(new float[]{70f, 30f});

            addTableHeader(itemsTable, colSku, tableHeaderFont);
            addTableHeader(itemsTable, colQty, tableHeaderFont);

            for (ProductItem item : items) {
                itemsTable.addCell(createCell(item.productIdentifier(), Element.ALIGN_LEFT, tableBodyFont));
                itemsTable.addCell(createCell(String.valueOf(item.quantity()), Element.ALIGN_RIGHT, tableBodyFont));
            }
            itemsTable.setSpacingAfter(15);
            document.add(itemsTable);

            String sec2Title = switch (normalizedLang) {
                case "pl" -> "2. Masy opakowań według frakcji materiałowej";
                case "en" -> "2. Packaging Mass by Material Fraction";
                default -> "2. Verpackungsmassen nach Fraktion";
            };
            String colFraction = switch (normalizedLang) {
                case "pl" -> "Frakcja materiałowa";
                case "en" -> "Material Fraction";
                default -> "Materialfraktion";
            };
            String colGrams = switch (normalizedLang) {
                case "pl" -> "Masa [g]";
                case "en" -> "Mass [g]";
                default -> "Masse [g]";
            };
            String colKg = switch (normalizedLang) {
                case "pl" -> "Masa [kg]";
                case "en" -> "Mass [kg]";
                default -> "Masse [kg]";
            };
            String totalLabel = switch (normalizedLang) {
                case "pl" -> "RAZEM";
                case "en" -> "TOTAL";
                default -> "GESAMT";
            };

            Paragraph summaryHeader = new Paragraph(sec2Title, new Font(baseHelveticaBold, 11, Font.NORMAL, Color.DARK_GRAY));
            summaryHeader.setSpacingAfter(6);
            document.add(summaryHeader);

            PdfPTable weightsTable = new PdfPTable(3);
            weightsTable.setWidthPercentage(100);
            weightsTable.setWidths(new float[]{40f, 30f, 30f});

            addTableHeader(weightsTable, colFraction, tableHeaderFont);
            addTableHeader(weightsTable, colGrams, tableHeaderFont);
            addTableHeader(weightsTable, colKg, tableHeaderFont);

            weightsByMaterial.forEach((material, weightInGrams) -> {
                double weightInKg = weightInGrams / 1000.0;
                weightsTable.addCell(createCell(translateMaterial(material, normalizedLang), Element.ALIGN_LEFT, tableBodyFont));
                weightsTable.addCell(createCell(String.format("%.2f", weightInGrams), Element.ALIGN_RIGHT, tableBodyFont));
                weightsTable.addCell(createCell(String.format("%.4f", weightInKg), Element.ALIGN_RIGHT, tableBodyFont));
            });

            PdfPCell totalLabelCell = new PdfPCell(new Phrase(totalLabel, totalFont));
            totalLabelCell.setBackgroundColor(new Color(240, 240, 240));
            weightsTable.addCell(totalLabelCell);

            PdfPCell totalGramsCell = new PdfPCell(new Phrase(String.format("%.2f", totalWeight), totalFont));
            totalGramsCell.setBackgroundColor(new Color(240, 240, 240));
            totalGramsCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            weightsTable.addCell(totalGramsCell);

            PdfPCell totalKgCell = new PdfPCell(new Phrase(String.format("%.4f", totalWeight / 1000.0), totalFont));
            totalKgCell.setBackgroundColor(new Color(240, 240, 240));
            totalKgCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            weightsTable.addCell(totalKgCell);

            document.add(weightsTable);
            document.close();

        } catch (Exception e) {
            throw new RuntimeException("Error generating PDF report", e);
        }

        return out.toByteArray();
    }

    private String normalizeLang(String lang) {
        if (lang == null) return "de";
        return switch (lang.trim().toLowerCase()) {
            case "pl" -> "pl";
            case "en" -> "en";
            default -> "de";
        };
    }

    private String translateMaterial(String material, String lang) {
        if (material == null) {
            return switch (lang) {
                case "pl" -> "Nieznany";
                case "en" -> "Unknown";
                default -> "Unbekannt";
            };
        }
        return switch (material.trim().toUpperCase()) {
            case "PLASTIC", "PLASTIK" -> switch (lang) {
                case "pl" -> "Tworzywa sztuczne (Plastik)";
                case "en" -> "Plastics";
                default -> "Kunststoffe";
            };
            case "PAPER", "PAPIER" -> switch (lang) {
                case "pl" -> "Papier, tektura, karton (PPK)";
                case "en" -> "Paper, Cardboard, Carton (PPK)";
                default -> "Papier, Pappe, Karton (PPK)";
            };
            case "GLASS", "SZKLO" -> switch (lang) {
                case "pl" -> "Szkło";
                case "en" -> "Glass";
                default -> "Glas";
            };
            case "METAL", "ALUMINUM", "ALUMINIUM" -> switch (lang) {
                case "pl" -> "Metale (Aluminium / Stal)";
                case "en" -> "Metals (Aluminum / Steel)";
                default -> "Metalle (Aluminium / Weißblech)";
            };
            default -> material;
        };
    }

    private void addTableHeader(PdfPTable table, String headerTitle, Font font) {
        PdfPCell header = new PdfPCell();
        header.setBackgroundColor(new Color(220, 220, 220));
        header.setPadding(5);
        header.setPhrase(new Phrase(headerTitle, font));
        header.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(header);
    }

    private PdfPCell createCell(String text, int alignment, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5);
        cell.setHorizontalAlignment(alignment);
        return cell;
    }
}
