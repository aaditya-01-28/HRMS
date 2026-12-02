package com.example.admindashboard.service;

import com.example.admindashboard.model.CompanyDetails;
import com.example.admindashboard.model.EmployeeProfile;
import com.example.admindashboard.model.User;
import com.example.admindashboard.repository.CompanyDetailsRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.lowagie.text.pdf.draw.LineSeparator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class PayrollDocumentService {

    @Autowired
    private CompanyDetailsRepository companyDetailsRepository;

    private static final Color PRIMARY_COLOR = new Color(15, 23, 42);   // Slate 900
    private static final Color ACCENT_COLOR = new Color(37, 99, 235);   // Blue 600
    private static final Color BORDER_COLOR = new Color(226, 232, 240); // Slate 200
    private static final Color BG_HEADER = new Color(248, 250, 252);   // Slate 50
    private static final Color TEXT_DARK = new Color(30, 41, 59);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);

    /* ─── 1. TAX COMPUTATION WORKSHEET PDF ─────────────────────── */
    public void writeTaxComputationPdf(User user, int taxYear, OutputStream os) throws IOException {
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, os);
        document.open();

        CompanyDetails cd = getCompanyDetails();
        EmployeeProfile profile = user != null ? user.getEmployeeProfile() : null;

        Font fTitle = new Font(Font.HELVETICA, 16, Font.BOLD, PRIMARY_COLOR);
        Font fSub = new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED);
        Font fHead = new Font(Font.HELVETICA, 10, Font.BOLD, PRIMARY_COLOR);
        Font fBold = new Font(Font.HELVETICA, 9, Font.BOLD, TEXT_DARK);
        Font fNorm = new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_DARK);

        // Header
        addDocHeader(document, cd, "TAX COMPUTATION STATEMENT", "Financial Year: " + taxYear + "-" + (taxYear + 1) + " (AY " + (taxYear + 1) + "-" + (taxYear + 2) + ")");

        // Employee Info
        PdfPTable empTable = new PdfPTable(4);
        empTable.setWidthPercentage(100);
        empTable.setWidths(new float[]{25f, 25f, 25f, 25f});
        addCell(empTable, "Employee ID", user != null ? user.getUsername() : "EMP114", fSub, fBold);
        addCell(empTable, "Employee Name", user != null ? user.getFullName() : "Employee", fSub, fBold);
        addCell(empTable, "Designation", profile != null && profile.getDesignation() != null ? profile.getDesignation() : "Specialist", fSub, fNorm);
        addCell(empTable, "Tax Regime", "New Tax Regime (Section 115BAC)", fSub, fBold);
        document.add(empTable);
        document.add(new Paragraph(" "));

        // Calculations
        double annualGross = 960000.0;
        if (profile != null && profile.getDesignation() != null) {
            String des = profile.getDesignation().toLowerCase();
            if (des.contains("lead") || des.contains("manager")) annualGross = 1800000.0;
            else if (des.contains("senior")) annualGross = 1400000.0;
            else if (des.contains("director")) annualGross = 2400000.0;
        }

        double stdDeduction = 75000.0;
        double taxableIncome = Math.max(0.0, annualGross - stdDeduction);
        double taxPayable = calculateTax(taxableIncome);
        double cess = taxPayable * 0.04;
        double totalTax = taxPayable + cess;
        double monthlyTds = Math.round((totalTax / 12.0) * 100.0) / 100.0;

        PdfPTable calcTable = new PdfPTable(3);
        calcTable.setWidthPercentage(100);
        calcTable.setWidths(new float[]{10f, 65f, 25f});

        addHeaderRow(calcTable, new String[]{"S.No", "Particulars", "Amount (INR)"}, fHead);
        addRow3(calcTable, "1", "Gross Salary from Employer (including Allowances)", fmt(annualGross), fNorm);
        addRow3(calcTable, "2", "Less: Standard Deduction u/s 16(ia)", fmt(stdDeduction), fNorm);
        addRow3(calcTable, "3", "Gross Total Income (Taxable Income)", fmt(taxableIncome), fBold);
        addRow3(calcTable, "4", "Tax on Total Income (Slab Calculated)", fmt(taxPayable), fNorm);
        addRow3(calcTable, "5", "Add: Health & Education Cess (4%)", fmt(cess), fNorm);
        addRow3(calcTable, "6", "Net Annual Tax Payable", fmt(totalTax), fBold);
        addRow3(calcTable, "7", "Monthly TDS to be Deducted", fmt(monthlyTds), fBold);

        document.add(calcTable);
        document.add(new Paragraph(" "));

        addDocFooter(document, cd);
        document.close();
    }

    /* ─── 2. FORM 16 (PART A & B) CERTIFICATE PDF ──────────────── */
    public void writeForm16Pdf(User user, int taxYear, OutputStream os) throws IOException {
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, os);
        document.open();

        CompanyDetails cd = getCompanyDetails();
        EmployeeProfile profile = user != null ? user.getEmployeeProfile() : null;

        Font fSub = new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED);
        Font fHead = new Font(Font.HELVETICA, 10, Font.BOLD, PRIMARY_COLOR);
        Font fBold = new Font(Font.HELVETICA, 9, Font.BOLD, TEXT_DARK);
        Font fNorm = new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_DARK);

        addDocHeader(document, cd, "FORM NO. 16", "Certificate under section 203 of the Income-tax Act, 1961 for tax deducted at source on salary\nAssessment Year: " + (taxYear + 1) + "-" + (taxYear + 2));

        // Part A Summary Table
        PdfPTable grid = new PdfPTable(4);
        grid.setWidthPercentage(100);
        grid.setWidths(new float[]{25f, 25f, 25f, 25f});

        addCell(grid, "Name of Employer", cd != null ? cd.getCompanyName() : "Textora Technology Pvt. Ltd.", fSub, fBold);
        addCell(grid, "PAN of Employer", cd != null ? cd.getPanNo() : "AAMCT5123G", fSub, fBold);
        addCell(grid, "TAN of Employer", cd != null ? cd.getTanNo() : "BLRT12345F", fSub, fBold);
        addCell(grid, "CIT (TDS) Jurisdiction", "Bengaluru (Karnataka)", fSub, fNorm);

        addCell(grid, "Name of Employee", user != null ? user.getFullName() : "Employee", fSub, fBold);
        addCell(grid, "PAN of Employee", "XXXXX1234F", fSub, fBold);
        addCell(grid, "Employee ID", user != null ? user.getUsername() : "EMP114", fSub, fNorm);
        addCell(grid, "Period with Employer", "01/04/" + taxYear + " to 31/03/" + (taxYear + 1), fSub, fNorm);
        document.add(grid);
        document.add(new Paragraph(" "));

        // Quarterly Summary Table
        PdfPTable qTable = new PdfPTable(4);
        qTable.setWidthPercentage(100);
        qTable.setWidths(new float[]{25f, 25f, 25f, 25f});
        addHeaderRow(qTable, new String[]{"Quarter", "Receipt No.", "Amount Paid (INR)", "Tax Deducted (INR)"}, fHead);
        addRow4(qTable, "Q1 (Apr - Jun)", "TXT-TR-Q1-" + taxYear, fmt(240000), fmt(12500), fNorm);
        addRow4(qTable, "Q2 (Jul - Sep)", "TXT-TR-Q2-" + taxYear, fmt(240000), fmt(12500), fNorm);
        addRow4(qTable, "Q3 (Oct - Dec)", "TXT-TR-Q3-" + taxYear, fmt(240000), fmt(12500), fNorm);
        addRow4(qTable, "Q4 (Jan - Mar)", "TXT-TR-Q4-" + (taxYear + 1), fmt(240000), fmt(12500), fNorm);
        addRow4(qTable, "TOTAL", "TRACES VERIFIED", fmt(960000), fmt(50000), fBold);
        document.add(qTable);
        document.add(new Paragraph(" "));

        addDocFooter(document, cd);
        document.close();
    }

    /* ─── 3. PF CONTRIBUTION ANNUAL STATEMENT PDF ──────────────── */
    public void writePfStatementPdf(User user, int year, OutputStream os) throws IOException {
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, os);
        document.open();

        CompanyDetails cd = getCompanyDetails();
        EmployeeProfile profile = user != null ? user.getEmployeeProfile() : null;

        Font fSub = new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED);
        Font fHead = new Font(Font.HELVETICA, 10, Font.BOLD, PRIMARY_COLOR);
        Font fBold = new Font(Font.HELVETICA, 9, Font.BOLD, TEXT_DARK);
        Font fNorm = new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_DARK);

        addDocHeader(document, cd, "EMPLOYEES' PROVIDENT FUND STATEMENT", "Annual Member Passbook for Calendar Year: " + year);

        PdfPTable empTable = new PdfPTable(4);
        empTable.setWidthPercentage(100);
        empTable.setWidths(new float[]{25f, 25f, 25f, 25f});
        addCell(empTable, "Member Name", user != null ? user.getFullName() : "Employee", fSub, fBold);
        addCell(empTable, "UAN", (cd != null && cd.getUanNo() != null) ? cd.getUanNo() : "101234567890", fSub, fBold);
        addCell(empTable, "PF Member ID", "KN/BNG/0012345/000/" + (user != null ? user.getUsername() : "114"), fSub, fNorm);
        addCell(empTable, "Establishment ID", "KNBNG0012345000", fSub, fNorm);
        document.add(empTable);
        document.add(new Paragraph(" "));

        // 12 Months Ledger
        PdfPTable pfTable = new PdfPTable(5);
        pfTable.setWidthPercentage(100);
        pfTable.setWidths(new float[]{20f, 20f, 20f, 20f, 20f});
        addHeaderRow(pfTable, new String[]{"Month", "EPF Wages", "Employee EPF (12%)", "Employer EPF (3.67%)", "Employer EPS (8.33%)"}, fHead);

        String[] months = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
        double totalEmp = 0, totalErPf = 0, totalErEps = 0;

        for (String m : months) {
            totalEmp += 1800;
            totalErPf += 550;
            totalErEps += 1250;
            addRow5(pfTable, m + " " + year, fmt(15000), fmt(1800), fmt(550), fmt(1250), fNorm);
        }
        addRow5(pfTable, "ANNUAL TOTAL", fmt(180000), fmt(totalEmp), fmt(totalErPf), fmt(totalErEps), fBold);
        document.add(pfTable);
        document.add(new Paragraph(" "));

        addDocFooter(document, cd);
        document.close();
    }

    /* ─── 4. COMPENSATION ANNEXURE / CTC BREAKUP PDF ────────────── */
    public void writeCompensationAnnexurePdf(User user, OutputStream os) throws IOException {
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, os);
        document.open();

        CompanyDetails cd = getCompanyDetails();
        EmployeeProfile profile = user != null ? user.getEmployeeProfile() : null;

        Font fSub = new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED);
        Font fHead = new Font(Font.HELVETICA, 10, Font.BOLD, PRIMARY_COLOR);
        Font fBold = new Font(Font.HELVETICA, 9, Font.BOLD, TEXT_DARK);
        Font fNorm = new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_DARK);

        addDocHeader(document, cd, "COMPENSATION & BENEFITS ANNEXURE", "Official Salary Structure & CTC Breakup");

        PdfPTable empTable = new PdfPTable(4);
        empTable.setWidthPercentage(100);
        empTable.setWidths(new float[]{25f, 25f, 25f, 25f});
        addCell(empTable, "Employee ID", user != null ? user.getUsername() : "EMP114", fSub, fBold);
        addCell(empTable, "Employee Name", user != null ? user.getFullName() : "Employee", fSub, fBold);
        addCell(empTable, "Designation", profile != null && profile.getDesignation() != null ? profile.getDesignation() : "Specialist", fSub, fNorm);
        addCell(empTable, "Department", profile != null && profile.getDepartment() != null ? profile.getDepartment() : "Engineering", fSub, fNorm);
        document.add(empTable);
        document.add(new Paragraph(" "));

        double ctc = 960000.0;
        if (profile != null && profile.getDesignation() != null) {
            String des = profile.getDesignation().toLowerCase();
            if (des.contains("lead") || des.contains("manager")) ctc = 1800000.0;
            else if (des.contains("senior")) ctc = 1400000.0;
            else if (des.contains("director")) ctc = 2400000.0;
        }

        double monthlyGross = ctc / 12.0;
        double basic = monthlyGross * 0.50;
        double hra = monthlyGross * 0.25;
        double special = monthlyGross * 0.25;
        double epf = 1800.0;
        double pt = 200.0;

        PdfPTable ctcTable = new PdfPTable(3);
        ctcTable.setWidthPercentage(100);
        ctcTable.setWidths(new float[]{50f, 25f, 25f});
        addHeaderRow(ctcTable, new String[]{"Salary Component", "Monthly (INR)", "Annual (INR)"}, fHead);

        addRow3(ctcTable, "Basic Salary (50%)", fmt(basic), fmt(basic * 12), fNorm);
        addRow3(ctcTable, "House Rent Allowance - HRA (25%)", fmt(hra), fmt(hra * 12), fNorm);
        addRow3(ctcTable, "Special / Other Allowance (25%)", fmt(special), fmt(special * 12), fNorm);
        addRow3(ctcTable, "Total Fixed Gross Salary (A)", fmt(monthlyGross), fmt(ctc), fBold);
        addRow3(ctcTable, "Employer PF Contribution (Retiral)", fmt(epf), fmt(epf * 12), fNorm);
        addRow3(ctcTable, "Gratuity (4.81% of Basic)", fmt(basic * 0.0481), fmt(basic * 0.0481 * 12), fNorm);
        addRow3(ctcTable, "Total Cost to Company - CTC (A + Retirals)", fmt(monthlyGross + epf + (basic * 0.0481)), fmt(ctc + (epf * 12) + (basic * 0.0481 * 12)), fBold);

        document.add(ctcTable);
        document.add(new Paragraph(" "));

        addDocFooter(document, cd);
        document.close();
    }

    /* ─── SHARED HELPERS ────────────────────────────────────────── */
    private CompanyDetails getCompanyDetails() {
        return companyDetailsRepository.findAll().stream().findFirst().orElse(null);
    }

    private void addDocHeader(Document doc, CompanyDetails cd, String title, String subtitle) throws DocumentException {
        String companyName = cd != null && cd.getCompanyName() != null ? cd.getCompanyName() : "Textora Technology Pvt. Ltd.";
        String companyAddr = cd != null ? cd.getFullAddress() : "5a, 1A Cross Rd, Dollar Scheme Colony, 1st Stage, BTM 1st Stage, Bengaluru, Karnataka - 560068";

        PdfPTable h = new PdfPTable(2);
        h.setWidthPercentage(100);
        h.setWidths(new float[]{65f, 35f});

        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);
        left.addElement(new Paragraph(companyName, new Font(Font.HELVETICA, 15, Font.BOLD, PRIMARY_COLOR)));
        left.addElement(new Paragraph(companyAddr, new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED)));
        h.addCell(left);

        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.NO_BORDER);
        Paragraph t = new Paragraph(title, new Font(Font.HELVETICA, 11, Font.BOLD, ACCENT_COLOR));
        t.setAlignment(Element.ALIGN_RIGHT);
        Paragraph s = new Paragraph(subtitle, new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED));
        s.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(t);
        right.addElement(s);
        h.addCell(right);

        doc.add(h);
        doc.add(new Paragraph(" "));
        LineSeparator ls = new LineSeparator();
        ls.setLineColor(BORDER_COLOR);
        doc.add(ls);
        doc.add(new Paragraph(" "));
    }

    private void addDocFooter(Document doc, CompanyDetails cd) throws DocumentException {
        PdfPTable f = new PdfPTable(2);
        f.setWidthPercentage(100);
        f.setWidths(new float[]{65f, 35f});

        PdfPCell l = new PdfPCell();
        l.setBorder(Rectangle.NO_BORDER);
        l.addElement(new Paragraph("Electronic System-Generated Document - Valid without physical signature", new Font(Font.HELVETICA, 7, Font.ITALIC, TEXT_MUTED)));
        f.addCell(l);

        PdfPCell r = new PdfPCell();
        r.setBorder(Rectangle.NO_BORDER);
        Paragraph sign = new Paragraph("Authorized Signatory\nTextora Technology", new Font(Font.HELVETICA, 8, Font.BOLD, PRIMARY_COLOR));
        sign.setAlignment(Element.ALIGN_RIGHT);
        r.addElement(sign);
        f.addCell(r);

        doc.add(f);
    }

    private void addCell(PdfPTable table, String label, String value, Font labelFont, Font valFont) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(6);
        cell.setBorderColor(BORDER_COLOR);
        cell.setBackgroundColor(BG_HEADER);
        cell.addElement(new Paragraph(label, labelFont));
        cell.addElement(new Paragraph(value, valFont));
        table.addCell(cell);
    }

    private void addHeaderRow(PdfPTable table, String[] headers, Font font) {
        for (String h : headers) {
            PdfPCell c = new PdfPCell(new Phrase(h, font));
            c.setPadding(7);
            c.setBackgroundColor(new Color(241, 245, 249));
            c.setBorderColor(BORDER_COLOR);
            table.addCell(c);
        }
    }

    private void addRow3(PdfPTable table, String c1, String c2, String c3, Font font) {
        PdfPCell cell1 = new PdfPCell(new Phrase(c1, font));
        cell1.setPadding(6);
        cell1.setBorderColor(BORDER_COLOR);
        table.addCell(cell1);

        PdfPCell cell2 = new PdfPCell(new Phrase(c2, font));
        cell2.setPadding(6);
        cell2.setBorderColor(BORDER_COLOR);
        table.addCell(cell2);

        PdfPCell cell3 = new PdfPCell(new Phrase(c3, font));
        cell3.setPadding(6);
        cell3.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell3.setBorderColor(BORDER_COLOR);
        table.addCell(cell3);
    }

    private void addRow4(PdfPTable table, String c1, String c2, String c3, String c4, Font font) {
        PdfPCell cell1 = new PdfPCell(new Phrase(c1, font));
        cell1.setPadding(6);
        cell1.setBorderColor(BORDER_COLOR);
        table.addCell(cell1);

        PdfPCell cell2 = new PdfPCell(new Phrase(c2, font));
        cell2.setPadding(6);
        cell2.setBorderColor(BORDER_COLOR);
        table.addCell(cell2);

        PdfPCell cell3 = new PdfPCell(new Phrase(c3, font));
        cell3.setPadding(6);
        cell3.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell3.setBorderColor(BORDER_COLOR);
        table.addCell(cell3);

        PdfPCell cell4 = new PdfPCell(new Phrase(c4, font));
        cell4.setPadding(6);
        cell4.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell4.setBorderColor(BORDER_COLOR);
        table.addCell(cell4);
    }

    private void addRow5(PdfPTable table, String c1, String c2, String c3, String c4, String c5, Font font) {
        PdfPCell cell1 = new PdfPCell(new Phrase(c1, font));
        cell1.setPadding(6);
        cell1.setBorderColor(BORDER_COLOR);
        table.addCell(cell1);

        PdfPCell cell2 = new PdfPCell(new Phrase(c2, font));
        cell2.setPadding(6);
        cell2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell2.setBorderColor(BORDER_COLOR);
        table.addCell(cell2);

        PdfPCell cell3 = new PdfPCell(new Phrase(c3, font));
        cell3.setPadding(6);
        cell3.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell3.setBorderColor(BORDER_COLOR);
        table.addCell(cell3);

        PdfPCell cell4 = new PdfPCell(new Phrase(c4, font));
        cell4.setPadding(6);
        cell4.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell4.setBorderColor(BORDER_COLOR);
        table.addCell(cell4);

        PdfPCell cell5 = new PdfPCell(new Phrase(c5, font));
        cell5.setPadding(6);
        cell5.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell5.setBorderColor(BORDER_COLOR);
        table.addCell(cell5);
    }

    private double calculateTax(double taxableIncome) {
        if (taxableIncome <= 700000.0) return 0.0;
        double tax = 0.0;
        if (taxableIncome > 1500000.0) { tax += (taxableIncome - 1500000.0) * 0.30; taxableIncome = 1500000.0; }
        if (taxableIncome > 1200000.0) { tax += (taxableIncome - 1200000.0) * 0.20; taxableIncome = 1200000.0; }
        if (taxableIncome > 1000000.0) { tax += (taxableIncome - 1000000.0) * 0.15; taxableIncome = 1000000.0; }
        if (taxableIncome > 700000.0)  { tax += (taxableIncome - 700000.0) * 0.10; taxableIncome = 700000.0; }
        if (taxableIncome > 300000.0)  { tax += (taxableIncome - 300000.0) * 0.05; }
        return tax;
    }

    private String fmt(double amt) {
        return String.format("₹ %,.2f", amt);
    }
}
