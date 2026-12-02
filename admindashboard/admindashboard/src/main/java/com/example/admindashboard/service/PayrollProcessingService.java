package com.example.admindashboard.service;

import com.example.admindashboard.model.Attendance;
import com.example.admindashboard.model.EmployeeProfile;
import com.example.admindashboard.model.Payslip;
import com.example.admindashboard.model.User;
import com.example.admindashboard.repository.AttendanceRepository;
import com.example.admindashboard.repository.PayslipRepository;
import com.example.admindashboard.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.*;

@Service
public class PayrollProcessingService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PayslipRepository payslipRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    /**
     * Executes automated monthly pay run across all active employees.
     * Computes earnings, attendance loss of pay (LOP), statutory deductions (EPF, PT, TDS),
     * and persists/updates Payslip entities.
     */
    @Transactional
    public Map<String, Object> processMonthlyPayRun(int payYear, String payMonth) {
        List<User> employees = userRepository.findAll().stream()
                .filter(u -> !"INACTIVE".equalsIgnoreCase(u.getStatus()))
                .filter(u -> u.getUsername() != null && !u.getUsername().isEmpty())
                .toList();

        int processedCount = 0;
        double totalDisbursed = 0.0;
        double totalDeducted = 0.0;
        List<Payslip> generatedPayslips = new ArrayList<>();

        for (User user : employees) {
            Payslip payslip = calculateAndSaveEmployeePayslip(user, payYear, payMonth);
            if (payslip != null) {
                generatedPayslips.add(payslip);
                processedCount++;
                totalDisbursed += (payslip.getNetPay() != null ? payslip.getNetPay() : 0.0);
                totalDeducted += (payslip.getTotalDeductions() != null ? payslip.getTotalDeductions() : 0.0);
            }
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("payYear", payYear);
        summary.put("payMonth", payMonth);
        summary.put("processedEmployees", processedCount);
        summary.put("totalDisbursed", totalDisbursed);
        summary.put("totalDeductions", totalDeducted);
        summary.put("status", "SUCCESS");
        summary.put("timestamp", java.time.LocalDateTime.now());

        return summary;
    }

    /**
     * Calculates payslip for a single user for a given month and year.
     */
    @Transactional
    public Payslip calculateAndSaveEmployeePayslip(User user, int payYear, String payMonth) {
        EmployeeProfile profile = user.getEmployeeProfile();

        // 1. Determine Annual CTC
        double ctcAnnual = resolveAnnualCtc(user, profile);
        double monthlyGross = Math.round((ctcAnnual / 12.0) * 100.0) / 100.0;

        // 2. Earnings Breakdown (Standard Indian Salary Structure)
        double basicPay = Math.round((monthlyGross * 0.50) * 100.0) / 100.0;
        double hra = Math.round((monthlyGross * 0.25) * 100.0) / 100.0;
        double specialAllowance = Math.round((monthlyGross - basicPay - hra) * 100.0) / 100.0;

        // 3. Attendance & LOP Deduction
        int monthNumber = parseMonthToNumber(payMonth);
        int daysInMonth = YearMonth.of(payYear, monthNumber).lengthOfMonth();
        double dailyRate = monthlyGross / daysInMonth;

        int lopDays = calculateLopDays(user, payYear, monthNumber);
        double lopDeduction = Math.round((lopDays * dailyRate) * 100.0) / 100.0;

        // 4. Statutory Deductions
        // EPF: 12% of Basic Pay, statutory cap ₹1,800/month
        double epf = Math.min(1800.0, Math.round((basicPay * 0.12) * 100.0) / 100.0);

        // Professional Tax (PT): ₹200/month (standard Karnataka / Maharashtra slab)
        double professionalTax = monthlyGross > 15000 ? 200.0 : 0.0;

        // TDS / Income Tax (New regime progressive slab estimation)
        double monthlyTds = calculateMonthlyTds(ctcAnnual);

        double totalDeductions = Math.round((lopDeduction + epf + professionalTax + monthlyTds) * 100.0) / 100.0;
        double netPay = Math.max(0.0, Math.round((monthlyGross - totalDeductions) * 100.0) / 100.0);

        // 5. Upsert Payslip Entity
        Payslip payslip = payslipRepository.findByUserAndPayMonthAndPayYear(user, payMonth, payYear)
                .orElse(new Payslip());

        payslip.setUser(user);
        payslip.setPayMonth(payMonth);
        payslip.setPayYear(payYear);
        payslip.setCtcAnnual(ctcAnnual);
        payslip.setGrossPay(monthlyGross);
        payslip.setTotalDeductions(totalDeductions);
        payslip.setNetPay(netPay);
        payslip.setStatus("Processed");
        payslip.setPaymentDate(LocalDate.of(payYear, monthNumber, daysInMonth));
        payslip.setDepartment(profile != null && profile.getDepartment() != null ? profile.getDepartment() : "Engineering");

        return payslipRepository.save(payslip);
    }

    /**
     * Resolves annual CTC based on user role, designation, or profile.
     */
    private double resolveAnnualCtc(User user, EmployeeProfile profile) {
        if (profile != null && profile.getDesignation() != null) {
            String des = profile.getDesignation().toLowerCase();
            if (des.contains("director") || des.contains("head") || des.contains("vp")) return 2400000.0;
            if (des.contains("lead") || des.contains("manager") || des.contains("architect")) return 1800000.0;
            if (des.contains("senior") || des.contains("sr")) return 1400000.0;
            if (des.contains("executive") || des.contains("specialist")) return 800000.0;
            if (des.contains("intern") || des.contains("trainee")) return 360000.0;
        }

        if (user.getRole() != null && user.getRole().getRoleName() != null) {
            String role = user.getRole().getRoleName().toUpperCase();
            if (role.contains("SUPER_ADMIN")) return 2400000.0;
            if (role.contains("ADMIN") || role.contains("MANAGER")) return 1600000.0;
            if (role.contains("HR")) return 1200000.0;
        }

        return 960000.0; // Default ₹80,000/month CTC benchmark
    }

    /**
     * Calculates unapproved absence / unpaid days for user in a month.
     */
    private int calculateLopDays(User user, int year, int month) {
        try {
            LocalDate startDate = LocalDate.of(year, month, 1);
            LocalDate endDate = YearMonth.of(year, month).atEndOfMonth();

            List<Attendance> attendances = attendanceRepository.findByUserOrderByIdDesc(user);
            int unapprovedAbsences = 0;

            for (Attendance a : attendances) {
                if (a.getDate() != null && !a.getDate().isBefore(startDate) && !a.getDate().isAfter(endDate)) {
                    if ("Absent".equalsIgnoreCase(a.getStatus()) && !"Approved".equalsIgnoreCase(a.getApprovalStatus())) {
                        unapprovedAbsences++;
                    }
                }
            }
            return Math.min(unapprovedAbsences, 10); // capped at 10 days LOP max per cycle
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Progressive Indian New Tax Regime Annual Slab Breakdown divided by 12.
     * Up to 3L: 0%
     * 3L - 7L: 5% (with 87A rebate if income <= 7L)
     * 7L - 10L: 10%
     * 10L - 12L: 15%
     * 12L - 15L: 20%
     * > 15L: 30%
     */
    private double calculateMonthlyTds(double annualCtc) {
        if (annualCtc <= 700000.0) {
            return 0.0; // Section 87A Full Tax Rebate
        }

        double taxableIncome = annualCtc - 75000.0; // Standard Deduction ₹75,000
        if (taxableIncome <= 300000.0) return 0.0;

        double annualTax = 0.0;
        if (taxableIncome > 1500000.0) {
            annualTax += (taxableIncome - 1500000.0) * 0.30;
            taxableIncome = 1500000.0;
        }
        if (taxableIncome > 1200000.0) {
            annualTax += (taxableIncome - 1200000.0) * 0.20;
            taxableIncome = 1200000.0;
        }
        if (taxableIncome > 1000000.0) {
            annualTax += (taxableIncome - 1000000.0) * 0.15;
            taxableIncome = 1000000.0;
        }
        if (taxableIncome > 700000.0) {
            annualTax += (taxableIncome - 700000.0) * 0.10;
            taxableIncome = 700000.0;
        }
        if (taxableIncome > 300000.0) {
            annualTax += (taxableIncome - 300000.0) * 0.05;
        }

        // Add 4% Health & Education Cess
        annualTax += annualTax * 0.04;

        return Math.round((annualTax / 12.0) * 100.0) / 100.0;
    }

    public static int parseMonthToNumber(String month) {
        if (month == null || month.trim().isEmpty()) {
            return LocalDate.now().getMonthValue();
        }
        String m = month.trim().toUpperCase();
        return switch (m) {
            case "JANUARY", "JAN", "1", "01" -> 1;
            case "FEBRUARY", "FEB", "2", "02" -> 2;
            case "MARCH", "MAR", "3", "03" -> 3;
            case "APRIL", "APR", "4", "04" -> 4;
            case "MAY", "5", "05" -> 5;
            case "JUNE", "JUN", "6", "06" -> 6;
            case "JULY", "JUL", "7", "07" -> 7;
            case "AUGUST", "AUG", "8", "08" -> 8;
            case "SEPTEMBER", "SEP", "SEPT", "9", "09" -> 9;
            case "OCTOBER", "OCT", "10" -> 10;
            case "NOVEMBER", "NOV", "11" -> 11;
            case "DECEMBER", "DEC", "12" -> 12;
            default -> LocalDate.now().getMonthValue();
        };
    }
}
