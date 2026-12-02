package com.example.admindashboard.service;

import com.example.admindashboard.model.CompanyDetails;
import com.example.admindashboard.model.EmployeeProfile;
import com.example.admindashboard.model.Payslip;
import com.example.admindashboard.model.User;
import com.example.admindashboard.repository.CompanyDetailsRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.lowagie.text.pdf.draw.LineSeparator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.format.DateTimeFormatter;

@Service
public class PayslipPdfService {

    @Autowired
    private CompanyDetailsRepository companyDetailsRepository;

    private static final Color PRIMARY_COLOR = new Color(15, 23, 42); // Slate 900
    private static final Color ACCENT_COLOR = new Color(14, 165, 233); // Cyan 500
    private static final Color BORDER_COLOR = new Color(226, 232, 240); // Slate 200
    private static final Color BG_HEADER = new Color(248, 250, 252); // Slate 50
    private static final Color TEXT_DARK = new Color(30, 41, 59);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);

    public byte[] generatePayslipPdfBytes(Payslip slip) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        writePayslipPdf(slip, baos);
        return baos.toByteArray();
    }

    public void writePayslipPdf(Payslip slip, OutputStream outputStream) throws IOException {
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, outputStream);
        document.open();

        CompanyDetails cd = companyDetailsRepository.findAll().stream().findFirst().orElse(null);
        String companyName = (cd != null && cd.getCompanyName() != null) ? cd.getCompanyName() : "Textora Technology Pvt. Ltd.";
        String companyAddress = (cd != null) ? cd.getFullAddress() : "5a, 1A Cross Rd, Dollar Scheme Colony, 1st Stage, BTM 1st Stage, Bengaluru, Karnataka - 560068";
        String website = (cd != null && cd.getDisplayWebsite() != null) ? cd.getDisplayWebsite() : "www.textoratechnologies.com";
        String telephone = (cd != null && cd.getTelephone() != null) ? cd.getTelephone() : "+91 80 1234 5678";
        String panNo = (cd != null && cd.getPanNo() != null) ? cd.getPanNo() : "AAMCT5123G";
        String gstNo = (cd != null && cd.getGstNo() != null) ? cd.getGstNo() : "29AAMCT5123G1Z5";

        User user = slip.getUser();
        EmployeeProfile profile = user != null ? user.getEmployeeProfile() : null;

        // Fonts
        Font fontTitle = new Font(Font.HELVETICA, 16, Font.BOLD, PRIMARY_COLOR);
        Font fontSubtitle = new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED);
        Font fontSectionHeader = new Font(Font.HELVETICA, 10, Font.BOLD, PRIMARY_COLOR);
        Font fontCellBold = new Font(Font.HELVETICA, 9, Font.BOLD, TEXT_DARK);
        Font fontCellNormal = new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_DARK);
        Font fontCellMuted = new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED);
        Font fontNetPayBig = new Font(Font.HELVETICA, 14, Font.BOLD, new Color(16, 185, 129)); // Emerald 600

        // 1. Company Header Table
        PdfPTable headerTable = new PdfPTable(2);
        headerTable.setWidthPercentage(100);
        headerTable.setWidths(new float[]{65f, 35f});

        PdfPCell leftHeader = new PdfPCell();
        leftHeader.setBorder(Rectangle.NO_BORDER);
        leftHeader.addElement(new Paragraph(companyName, fontTitle));
        leftHeader.addElement(new Paragraph(companyAddress, fontSubtitle));
        leftHeader.addElement(new Paragraph("Website: " + website + " | Tel: " + telephone, fontSubtitle));
        leftHeader.addElement(new Paragraph("PAN: " + panNo + " | GSTIN: " + gstNo, fontSubtitle));
        headerTable.addCell(leftHeader);

        PdfPCell rightHeader = new PdfPCell();
        rightHeader.setBorder(Rectangle.NO_BORDER);
        rightHeader.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph slipTitle = new Paragraph("OFFICIAL PAYSLIP", new Font(Font.HELVETICA, 12, Font.BOLD, PRIMARY_COLOR));
        slipTitle.setAlignment(Element.ALIGN_RIGHT);
        Paragraph period = new Paragraph(slip.getPayMonth().toUpperCase() + " " + slip.getPayYear(), new Font(Font.HELVETICA, 11, Font.BOLD, ACCENT_COLOR));
        period.setAlignment(Element.ALIGN_RIGHT);
        Paragraph refId = new Paragraph("Ref: TXT-PAY-" + slip.getPayYear() + "-" + (slip.getId() != null ? String.format("%04d", slip.getId()) : "001"), fontSubtitle);
        refId.setAlignment(Element.ALIGN_RIGHT);

        rightHeader.addElement(slipTitle);
        rightHeader.addElement(period);
        rightHeader.addElement(refId);
        headerTable.addCell(rightHeader);

        document.add(headerTable);
        document.add(new Paragraph(" "));

        LineSeparator ls = new LineSeparator();
        ls.setLineColor(BORDER_COLOR);
        ls.setLineWidth(1.2f);
        document.add(ls);
        document.add(new Paragraph(" "));

        // 2. Employee Details Grid
        PdfPTable empTable = new PdfPTable(4);
        empTable.setWidthPercentage(100);
        empTable.setWidths(new float[]{22f, 28f, 22f, 28f});

        addMetaCell(empTable, "Employee ID", user != null ? user.getUsername() : "N/A", fontCellMuted, fontCellBold);
        addMetaCell(empTable, "Employee Name", user != null ? user.getFullName() : "N/A", fontCellMuted, fontCellBold);
        addMetaCell(empTable, "Designation", profile != null && profile.getDesignation() != null ? profile.getDesignation() : "Specialist", fontCellMuted, fontCellNormal);
        addMetaCell(empTable, "Department", slip.getDepartment() != null ? slip.getDepartment() : "Engineering", fontCellMuted, fontCellNormal);
        addMetaCell(empTable, "Date of Joining", (profile != null && profile.getJoiningDate() != null) ? profile.getJoiningDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy")) : "01 Apr 2024", fontCellMuted, fontCellNormal);
        addMetaCell(empTable, "Bank Name", (profile != null && profile.getBankName() != null && !profile.getBankName().isEmpty()) ? profile.getBankName() : "HDFC Bank", fontCellMuted, fontCellNormal);
        addMetaCell(empTable, "Bank A/C No.", (profile != null && profile.getBankAccountNumber() != null && !profile.getBankAccountNumber().isEmpty()) ? maskAccount(profile.getBankAccountNumber()) : "XXXX-XXXX-4921", fontCellMuted, fontCellNormal);
        addMetaCell(empTable, "IFSC Code", (profile != null && profile.getBankIfscCode() != null && !profile.getBankIfscCode().isEmpty()) ? profile.getBankIfscCode() : "HDFC0001824", fontCellMuted, fontCellNormal);

        document.add(empTable);
        document.add(new Paragraph(" "));

        // 3. Earnings & Deductions Table
        double gross = slip.getGrossPay() != null ? slip.getGrossPay() : 0.0;
        double basic = Math.round(gross * 0.50 * 100.0) / 100.0;
        double hra = Math.round(gross * 0.25 * 100.0) / 100.0;
        double special = Math.round((gross - basic - hra) * 100.0) / 100.0;

        double totalDeductions = slip.getTotalDeductions() != null ? slip.getTotalDeductions() : 0.0;
        double epf = Math.min(1800.0, Math.round(basic * 0.12 * 100.0) / 100.0);
        double pt = gross > 15000 ? 200.0 : 0.0;
        double tds = Math.max(0.0, Math.round((totalDeductions - epf - pt) * 100.0) / 100.0);
        double netPay = slip.getNetPay() != null ? slip.getNetPay() : (gross - totalDeductions);

        PdfPTable breakdownTable = new PdfPTable(4);
        breakdownTable.setWidthPercentage(100);
        breakdownTable.setWidths(new float[]{30f, 20f, 30f, 20f});

        // Table Header
        addTableHeaderCell(breakdownTable, "EARNINGS", fontSectionHeader, Element.ALIGN_LEFT);
        addTableHeaderCell(breakdownTable, "AMOUNT (INR)", fontSectionHeader, Element.ALIGN_RIGHT);
        addTableHeaderCell(breakdownTable, "DEDUCTIONS", fontSectionHeader, Element.ALIGN_LEFT);
        addTableHeaderCell(breakdownTable, "AMOUNT (INR)", fontSectionHeader, Element.ALIGN_RIGHT);

        // Row 1
        addTableRow(breakdownTable, "Basic Salary", formatCurrency(basic), "Provident Fund (EPF)", formatCurrency(epf), fontCellNormal);
        // Row 2
        addTableRow(breakdownTable, "House Rent Allowance (HRA)", formatCurrency(hra), "Professional Tax (PT)", formatCurrency(pt), fontCellNormal);
        // Row 3
        addTableRow(breakdownTable, "Special Allowance", formatCurrency(special), "TDS / Income Tax", formatCurrency(tds), fontCellNormal);
        // Row 4
        addTableRow(breakdownTable, "Performance / Other Pay", formatCurrency(0.0), "Loss of Pay (LOP)", formatCurrency(0.0), fontCellNormal);

        // Total Row
        addTableSummaryRow(breakdownTable, "Total Gross Earnings", formatCurrency(gross), "Total Deductions", formatCurrency(totalDeductions), fontCellBold);

        document.add(breakdownTable);
        document.add(new Paragraph(" "));

        // 4. Net Pay Callout Box
        PdfPTable netPayTable = new PdfPTable(2);
        netPayTable.setWidthPercentage(100);
        netPayTable.setWidths(new float[]{60f, 40f});

        PdfPCell netLeft = new PdfPCell();
        netLeft.setBackgroundColor(BG_HEADER);
        netLeft.setPadding(12);
        netLeft.setBorderColor(BORDER_COLOR);
        netLeft.addElement(new Paragraph("NET TAKE-HOME PAY", fontSectionHeader));
        netLeft.addElement(new Paragraph(numberToWords((long) netPay) + " ONLY", fontSubtitle));
        netPayTable.addCell(netLeft);

        PdfPCell netRight = new PdfPCell();
        netRight.setBackgroundColor(BG_HEADER);
        netRight.setPadding(12);
        netRight.setBorderColor(BORDER_COLOR);
        netRight.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph netAmount = new Paragraph("INR " + formatCurrency(netPay), fontNetPayBig);
        netAmount.setAlignment(Element.ALIGN_RIGHT);
        Paragraph disburseDate = new Paragraph("Disbursed on: " + (slip.getPaymentDate() != null ? slip.getPaymentDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "End of Month"), fontSubtitle);
        disburseDate.setAlignment(Element.ALIGN_RIGHT);
        netRight.addElement(netAmount);
        netRight.addElement(disburseDate);
        netPayTable.addCell(netRight);

        document.add(netPayTable);
        document.add(new Paragraph(" "));
        document.add(new Paragraph(" "));

        // 5. Signatory Box & Footer Note
        PdfPTable signatoryTable = new PdfPTable(2);
        signatoryTable.setWidthPercentage(100);
        signatoryTable.setWidths(new float[]{60f, 40f});

        PdfPCell noteCell = new PdfPCell();
        noteCell.setBorder(Rectangle.NO_BORDER);
        noteCell.addElement(new Paragraph("CONFIDENTIAL DOCUMENT", new Font(Font.HELVETICA, 8, Font.BOLD, PRIMARY_COLOR)));
        noteCell.addElement(new Paragraph("This is an electronically generated document authorized by the HRMS system and does not require a physical signature.", fontSubtitle));
        signatoryTable.addCell(noteCell);

        PdfPCell sigCell = new PdfPCell();
        sigCell.setBorder(Rectangle.NO_BORDER);
        sigCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph authSign = new Paragraph("For " + companyName, fontCellBold);
        authSign.setAlignment(Element.ALIGN_RIGHT);
        Paragraph authName = new Paragraph((cd != null && cd.getAuthorizedSignatory() != null) ? cd.getAuthorizedSignatory() : "Authorized Signatory", fontSubtitle);
        authName.setAlignment(Element.ALIGN_RIGHT);
        Paragraph authRole = new Paragraph("Head of Finance & Operations", fontSubtitle);
        authRole.setAlignment(Element.ALIGN_RIGHT);

        sigCell.addElement(authSign);
        sigCell.addElement(new Paragraph(" "));
        sigCell.addElement(authName);
        sigCell.addElement(authRole);
        signatoryTable.addCell(sigCell);

        document.add(signatoryTable);

        document.close();
    }

    private void addMetaCell(PdfPTable table, String label, String value, Font labelFont, Font valFont) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(6);
        cell.setBorderColor(BORDER_COLOR);
        cell.setBackgroundColor(BG_HEADER);
        cell.addElement(new Paragraph(label, labelFont));
        cell.addElement(new Paragraph(value, valFont));
        table.addCell(cell);
    }

    private void addTableHeaderCell(PdfPTable table, String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(241, 245, 249));
        cell.setPadding(7);
        cell.setHorizontalAlignment(alignment);
        cell.setBorderColor(BORDER_COLOR);
        table.addCell(cell);
    }

    private void addTableRow(PdfPTable table, String earnLabel, String earnVal, String dedLabel, String dedVal, Font font) {
        PdfPCell c1 = new PdfPCell(new Phrase(earnLabel, font));
        c1.setPadding(6);
        c1.setBorderColor(BORDER_COLOR);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(earnVal, font));
        c2.setPadding(6);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        c2.setBorderColor(BORDER_COLOR);
        table.addCell(c2);

        PdfPCell c3 = new PdfPCell(new Phrase(dedLabel, font));
        c3.setPadding(6);
        c3.setBorderColor(BORDER_COLOR);
        table.addCell(c3);

        PdfPCell c4 = new PdfPCell(new Phrase(dedVal, font));
        c4.setPadding(6);
        c4.setHorizontalAlignment(Element.ALIGN_RIGHT);
        c4.setBorderColor(BORDER_COLOR);
        table.addCell(c4);
    }

    private void addTableSummaryRow(PdfPTable table, String earnLabel, String earnVal, String dedLabel, String dedVal, Font font) {
        PdfPCell c1 = new PdfPCell(new Phrase(earnLabel, font));
        c1.setPadding(8);
        c1.setBackgroundColor(BG_HEADER);
        c1.setBorderColor(BORDER_COLOR);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(earnVal, font));
        c2.setPadding(8);
        c2.setBackgroundColor(BG_HEADER);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        c2.setBorderColor(BORDER_COLOR);
        table.addCell(c2);

        PdfPCell c3 = new PdfPCell(new Phrase(dedLabel, font));
        c3.setPadding(8);
        c3.setBackgroundColor(BG_HEADER);
        c3.setBorderColor(BORDER_COLOR);
        table.addCell(c3);

        PdfPCell c4 = new PdfPCell(new Phrase(dedVal, font));
        c4.setPadding(8);
        c4.setBackgroundColor(BG_HEADER);
        c4.setHorizontalAlignment(Element.ALIGN_RIGHT);
        c4.setBorderColor(BORDER_COLOR);
        table.addCell(c4);
    }

    private String formatCurrency(double amount) {
        return String.format("₹ %,.2f", amount);
    }

    private String maskAccount(String acc) {
        if (acc == null || acc.length() < 4) return "XXXX-XXXX";
        return "XXXX-XXXX-" + acc.substring(acc.length() - 4);
    }

    private String numberToWords(long number) {
        if (number == 0) return "Zero Rupees";
        String[] units = {"", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
                "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"};
        String[] tens = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"};

        StringBuilder words = new StringBuilder();
        if (number >= 10000000) {
            words.append(numberToWords(number / 10000000)).append(" Crore ");
            number %= 10000000;
        }
        if (number >= 100000) {
            words.append(numberToWords(number / 100000)).append(" Lakh ");
            number %= 100000;
        }
        if (number >= 1000) {
            words.append(numberToWords(number / 1000)).append(" Thousand ");
            number %= 1000;
        }
        if (number >= 100) {
            words.append(numberToWords(number / 100)).append(" Hundred ");
            number %= 100;
        }
        if (number > 0) {
            if (number < 20) {
                words.append(units[(int) number]).append(" ");
            } else {
                words.append(tens[(int) number / 10]).append(" ");
                if (number % 10 > 0) {
                    words.append(units[(int) number % 10]).append(" ");
                }
            }
        }
        return words.toString().trim() + " Rupees";
    }
}
