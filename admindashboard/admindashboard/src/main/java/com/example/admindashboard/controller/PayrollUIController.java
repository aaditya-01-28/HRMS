package com.example.admindashboard.controller;

import com.example.admindashboard.model.EmployeeProfile;
import com.example.admindashboard.model.Payslip;
import com.example.admindashboard.model.User;
import com.example.admindashboard.repository.PayslipRepository;
import com.example.admindashboard.repository.UserRepository;
import com.example.admindashboard.service.PayrollProcessingService;
import com.example.admindashboard.service.PayslipPdfService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.security.Principal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Controller
public class PayrollUIController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PayslipRepository payslipRepository;

    @Autowired
    private PayrollProcessingService payrollProcessingService;

    @Autowired
    private PayslipPdfService payslipPdfService;

    @Autowired
    private com.example.admindashboard.service.PayrollDocumentService payrollDocumentService;

    /* ─── PAYROLL LOGIN ─────────────────────────────────────────── */

    @GetMapping("/payroll-login")
    public String payrollLoginPage(HttpSession session) {
        if (Boolean.TRUE.equals(session.getAttribute("payrollAuthenticated"))) {
            return "redirect:/payroll-dashboard";
        }
        return "payroll/payroll-login";
    }

    @PostMapping("/payroll-login")
    public String payrollLoginSubmit(
            @RequestParam("loginId") String loginId,
            @RequestParam("password") String password,
            HttpSession session,
            Model model,
            Principal principal) {

        // Use logged-in user's username if loginId is empty (safety fallback)
        String usernameToCheck = (loginId != null && !loginId.trim().isEmpty())
                ? loginId.trim()
                : (principal != null ? principal.getName() : "");

        Optional<User> userOpt = userRepository.findByUsername(usernameToCheck);

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            String dbPassword = user.getPassword() != null
                    ? user.getPassword().replace("{noop}", "")
                    : "";

            if (dbPassword.equals(password)) {
                session.setAttribute("payrollAuthenticated", true);
                session.setAttribute("payrollUser", usernameToCheck);
                return "redirect:/payroll-dashboard";
            }
        }

        model.addAttribute("error", "Invalid Employee ID or password. Please try again.");
        return "payroll/payroll-login";
    }

    /* ─── HELPER: session guard ─────────────────────────────────── */

    private boolean isPayrollAuthenticated(HttpSession session) {
        return Boolean.TRUE.equals(session.getAttribute("payrollAuthenticated"));
    }

    /* ─── PAYROLL DASHBOARD ─────────────────────────────────────── */

    @GetMapping("/payroll-dashboard")
    public String payrollDashboard(HttpSession session, Model model, Principal principal) {
        if (!isPayrollAuthenticated(session)) return "redirect:/payroll-login";
        
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        
        if (username != null) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                model.addAttribute("user", user);
                model.addAttribute("profile", user.getEmployeeProfile());
                
                // Get initials for Avatar
                String fullName = user.getFullName();
                String initials = "";
                if (fullName != null && !fullName.isEmpty()) {
                    String[] parts = fullName.split(" ");
                    if (parts.length > 0 && parts[0].length() > 0) {
                        initials += parts[0].substring(0, 1).toUpperCase();
                    }
                    if (parts.length > 1 && parts[1].length() > 0) {
                        initials += parts[1].substring(0, 1).toUpperCase();
                    }
                }
                model.addAttribute("initials", initials);
            }
        }
        return "payroll/payroll-dashboard";
    }

    /* ─── PAYROLL & TAX ─────────────────────────────────────────── */

    @GetMapping("/payroll/tax")
    public String payrollTax(HttpSession session, Model model, Principal principal) {
        if (!isPayrollAuthenticated(session)) return "redirect:/payroll-login";
        
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        
        if (username != null) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                model.addAttribute("user", user);
                model.addAttribute("profile", user.getEmployeeProfile());
                
                String fullName = user.getFullName();
                String initials = "";
                if (fullName != null && !fullName.isEmpty()) {
                    String[] parts = fullName.split(" ");
                    if (parts.length > 0 && parts[0].length() > 0) {
                        initials += parts[0].substring(0, 1).toUpperCase();
                    }
                    if (parts.length > 1 && parts[1].length() > 0) {
                        initials += parts[1].substring(0, 1).toUpperCase();
                    }
                }
                model.addAttribute("initials", initials);
            }
        }
        return "payroll/payroll-tax";
    }

    /* ─── TAX CALCULATOR ────────────────────────────────────────── */

    @GetMapping("/tax-calculator")
    public String taxCalculator(HttpSession session, Model model, Principal principal) {
        if (!isPayrollAuthenticated(session)) return "redirect:/payroll-login";
        
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        
        if (username != null) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                model.addAttribute("user", user);
                model.addAttribute("profile", user.getEmployeeProfile());
                
                String fullName = user.getFullName();
                String initials = "";
                if (fullName != null && !fullName.isEmpty()) {
                    String[] parts = fullName.split(" ");
                    if (parts.length > 0 && parts[0].length() > 0) {
                        initials += parts[0].substring(0, 1).toUpperCase();
                    }
                    if (parts.length > 1 && parts[1].length() > 0) {
                        initials += parts[1].substring(0, 1).toUpperCase();
                    }
                }
                model.addAttribute("initials", initials);
            }
        }
        return "payroll/tax-calculator";
    }

    /* ─── PF CONTRIBUTION ───────────────────────────────────────── */

    @GetMapping("/payroll/pf-contribution")
    public String pfContribution(HttpSession session, Model model, Principal principal) {
        if (!isPayrollAuthenticated(session)) return "redirect:/payroll-login";
        
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        
        if (username != null) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                model.addAttribute("user", user);
                model.addAttribute("profile", user.getEmployeeProfile());
                
                String fullName = user.getFullName();
                String initials = "";
                if (fullName != null && !fullName.isEmpty()) {
                    String[] parts = fullName.split(" ");
                    if (parts.length > 0 && parts[0].length() > 0) {
                        initials += parts[0].substring(0, 1).toUpperCase();
                    }
                    if (parts.length > 1 && parts[1].length() > 0) {
                        initials += parts[1].substring(0, 1).toUpperCase();
                    }
                }
                model.addAttribute("initials", initials);
            }
        }
        return "payroll/pf-contribution";
    }

    /* ─── MY PROFILE ────────────────────────────────────────────── */

    @GetMapping("/payroll/my-profile")
    public String myProfile(HttpSession session, Model model, Principal principal) {
        if (!isPayrollAuthenticated(session)) return "redirect:/payroll-login";
        
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        
        if (username != null) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                model.addAttribute("user", user);
                model.addAttribute("profile", user.getEmployeeProfile());
                
                // Get initials for Avatar
                String fullName = user.getFullName();
                String initials = "";
                if (fullName != null && !fullName.isEmpty()) {
                    String[] parts = fullName.split(" ");
                    if (parts.length > 0 && parts[0].length() > 0) {
                        initials += parts[0].substring(0, 1).toUpperCase();
                    }
                    if (parts.length > 1 && parts[1].length() > 0) {
                        initials += parts[1].substring(0, 1).toUpperCase();
                    }
                }
                model.addAttribute("initials", initials);
            }
        }
        return "payroll/my-profile";
    }

    /* ─── MY QUERIES (Helpdesk) ─────────────────────────────────── */

    @GetMapping("/payroll/my-queries")
    public String myQueries(HttpSession session, Model model, Principal principal) {
        if (!isPayrollAuthenticated(session)) return "redirect:/payroll-login";
        
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        
        if (username != null) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                model.addAttribute("user", user);
                model.addAttribute("profile", user.getEmployeeProfile());
                
                String fullName = user.getFullName();
                String initials = "";
                if (fullName != null && !fullName.isEmpty()) {
                    String[] parts = fullName.split(" ");
                    if (parts.length > 0 && parts[0].length() > 0) {
                        initials += parts[0].substring(0, 1).toUpperCase();
                    }
                    if (parts.length > 1 && parts[1].length() > 0) {
                        initials += parts[1].substring(0, 1).toUpperCase();
                    }
                }
                model.addAttribute("initials", initials);
            }
        }
        return "payroll/my-queries";
    }

    /* ─── TRAVEL & EXPENSES ─────────────────────────────────────── */

    @GetMapping("/payroll/travel-expenses")
    public String travelExpenses(HttpSession session, Model model, Principal principal) {
        if (!isPayrollAuthenticated(session)) return "redirect:/payroll-login";
        
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        
        if (username != null) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                model.addAttribute("user", user);
                model.addAttribute("profile", user.getEmployeeProfile());
                
                String fullName = user.getFullName();
                String initials = "";
                if (fullName != null && !fullName.isEmpty()) {
                    String[] parts = fullName.split(" ");
                    if (parts.length > 0 && parts[0].length() > 0) {
                        initials += parts[0].substring(0, 1).toUpperCase();
                    }
                    if (parts.length > 1 && parts[1].length() > 0) {
                        initials += parts[1].substring(0, 1).toUpperCase();
                    }
                }
                model.addAttribute("initials", initials);
            }
        }
        return "payroll/travel-expenses";
    }

    /* ─── FAQS ──────────────────────────────────────────────────── */

    @GetMapping("/payroll/faqs")
    public String faqs(HttpSession session, Model model, Principal principal) {
        if (!isPayrollAuthenticated(session)) return "redirect:/payroll-login";
        
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        
        if (username != null) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                model.addAttribute("user", user);
                model.addAttribute("profile", user.getEmployeeProfile());
                
                String fullName = user.getFullName();
                String initials = "";
                if (fullName != null && !fullName.isEmpty()) {
                    String[] parts = fullName.split(" ");
                    if (parts.length > 0 && parts[0].length() > 0) {
                        initials += parts[0].substring(0, 1).toUpperCase();
                    }
                    if (parts.length > 1 && parts[1].length() > 0) {
                        initials += parts[1].substring(0, 1).toUpperCase();
                    }
                }
                model.addAttribute("initials", initials);
            }
        }
        return "payroll/faqs";
    }

    /* ─── PAYROLL LOGOUT ────────────────────────────────────────── */

    @GetMapping("/payroll/logout")
    public String payrollLogout(HttpSession session) {
        session.removeAttribute("payrollAuthenticated");
        session.removeAttribute("payrollUser");
        return "redirect:/employee/dashboard";
    }

    /* ─── UPDATE BANK DETAILS ───────────────────────────────────── */

    @PostMapping("/payroll/update-bank-details")
    public String updateBankDetails(
            @RequestParam("bankAccountHolder") String bankAccountHolder,
            @RequestParam("bankAccountNumber") String bankAccountNumber,
            @RequestParam("bankIfscCode") String bankIfscCode,
            @RequestParam("bankName") String bankName,
            @RequestParam("bankBranch") String bankBranch,
            @RequestParam("bankAccountType") String bankAccountType,
            HttpSession session,
            Principal principal) {
        
        if (!isPayrollAuthenticated(session)) return "redirect:/payroll-login";
        
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        
        if (username != null) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                EmployeeProfile profile = user.getEmployeeProfile();
                if (profile != null) {
                    profile.setBankAccountHolder(bankAccountHolder);
                    profile.setBankAccountNumber(bankAccountNumber);
                    profile.setBankIfscCode(bankIfscCode);
                    profile.setBankName(bankName);
                    profile.setBankBranch(bankBranch);
                    profile.setBankAccountType(bankAccountType);
                    userRepository.save(user);
                }
            }
        }
        
        return "redirect:/payroll/my-profile";
    }

    /* ─── BATCH PAYROLL EXECUTION ──────────────────────────────── */
    @PostMapping("/admin/payroll/run-batch")
    @ResponseBody
    public ResponseEntity<?> runBatchPayroll(
            @RequestParam(name = "year", defaultValue = "2026") int year,
            @RequestParam(name = "month", defaultValue = "November") String month) {
        Map<String, Object> result = payrollProcessingService.processMonthlyPayRun(year, month);
        return ResponseEntity.ok(result);
    }

    /* ─── PAYSLIP PDF DOWNLOAD ─────────────────────────────────── */
    @GetMapping("/payroll/payslip/pdf/{id}")
    public void downloadPayslipPdf(@PathVariable Long id, HttpServletResponse response) throws IOException {
        Payslip slip = payslipRepository.findById(id).orElse(null);
        if (slip == null) {
            response.sendError(404, "Payslip not found");
            return;
        }
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=payslip_" + slip.getPayMonth() + "_" + slip.getPayYear() + ".pdf");
        payslipPdfService.writePayslipPdf(slip, response.getOutputStream());
    }


    private User getAuthenticatedUser(HttpSession session, Principal principal) {
        String username = (String) session.getAttribute("payrollUser");
        if (username == null && principal != null) {
            username = principal.getName();
        }
        if (username != null) {
            return userRepository.findByUsername(username).orElse(null);
        }
        return null;
    }

    /* ─── DYNAMIC PAYSLIP DOWNLOAD ──────────────────────────────── */
    @GetMapping("/payroll/payslip/download")
    public void downloadUserPayslip(
            @RequestParam(name = "year", required = false) Integer year,
            @RequestParam(name = "month", required = false) String month,
            HttpSession session,
            Principal principal,
            HttpServletResponse response) throws IOException {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) {
            response.sendRedirect("/payroll-login");
            return;
        }
        int yr = (year != null && year > 2000) ? year : java.time.LocalDate.now().getYear();
        String m = (month != null && !month.trim().isEmpty() && !month.equalsIgnoreCase("Month") && !month.equalsIgnoreCase("Select Month")) ? month.trim() : "May";

        Payslip slip = payslipRepository.findByUserAndPayMonthAndPayYear(user, m, yr)
                .orElseGet(() -> payrollProcessingService.calculateAndSaveEmployeePayslip(user, yr, m));

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=payslip_" + m + "_" + yr + ".pdf");
        payslipPdfService.writePayslipPdf(slip, response.getOutputStream());
    }

    /* ─── PAYSLIP MODAL PREVIEW ─────────────────────────────────── */
    @GetMapping("/payroll/payslip/preview")
    @ResponseBody
    public ResponseEntity<?> previewUserPayslip(
            @RequestParam(name = "year", required = false) Integer year,
            @RequestParam(name = "month", required = false) String month,
            HttpSession session,
            Principal principal) {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }
        int yr = (year != null && year > 2000) ? year : java.time.LocalDate.now().getYear();
        String m = (month != null && !month.trim().isEmpty() && !month.equalsIgnoreCase("Month") && !month.equalsIgnoreCase("Select Month")) ? month.trim() : "May";

        Payslip slip = payslipRepository.findByUserAndPayMonthAndPayYear(user, m, yr)
                .orElseGet(() -> payrollProcessingService.calculateAndSaveEmployeePayslip(user, yr, m));

        double gross = slip.getGrossPay() != null ? slip.getGrossPay() : 0.0;
        double basic = Math.round(gross * 0.50 * 100.0) / 100.0;
        double hra = Math.round(gross * 0.25 * 100.0) / 100.0;
        double special = Math.round((gross - basic - hra) * 100.0) / 100.0;
        double totalDeductions = slip.getTotalDeductions() != null ? slip.getTotalDeductions() : 0.0;
        double epf = Math.min(1800.0, Math.round(basic * 0.12 * 100.0) / 100.0);
        double pt = gross > 15000 ? 200.0 : 0.0;
        double tds = Math.max(0.0, Math.round((totalDeductions - epf - pt) * 100.0) / 100.0);
        double netPay = slip.getNetPay() != null ? slip.getNetPay() : (gross - totalDeductions);

        Map<String, Object> data = new HashMap<>();
        data.put("id", slip.getId());
        data.put("year", yr);
        data.put("month", m);
        data.put("gross", gross);
        data.put("basic", basic);
        data.put("hra", hra);
        data.put("special", special);
        data.put("totalDeductions", totalDeductions);
        data.put("epf", epf);
        data.put("pt", pt);
        data.put("tds", tds);
        data.put("netPay", netPay);
        data.put("status", slip.getStatus());
        data.put("employeeName", user.getFullName());
        data.put("employeeId", user.getUsername());
        data.put("department", slip.getDepartment());
        data.put("paymentDate", slip.getPaymentDate() != null ? slip.getPaymentDate().toString() : "End of Month");
        return ResponseEntity.ok(data);
    }

    /* ─── TAX COMPUTATION DOWNLOAD & PREVIEW ────────────────────── */
    @GetMapping("/payroll/tax-computation/download")
    public void downloadTaxComputation(
            @RequestParam(name = "year", required = false) Integer year,
            HttpSession session,
            Principal principal,
            HttpServletResponse response) throws IOException {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) {
            response.sendRedirect("/payroll-login");
            return;
        }
        int yr = (year != null && year > 2000) ? year : java.time.LocalDate.now().getYear();
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=Tax_Computation_" + yr + ".pdf");
        payrollDocumentService.writeTaxComputationPdf(user, yr, response.getOutputStream());
    }

    @GetMapping("/payroll/tax-computation/preview")
    @ResponseBody
    public ResponseEntity<?> previewTaxComputation(
            @RequestParam(name = "year", required = false) Integer year,
            HttpSession session,
            Principal principal) {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        int yr = (year != null && year > 2000) ? year : java.time.LocalDate.now().getYear();
        double gross = 960000.0;
        if (user.getEmployeeProfile() != null && user.getEmployeeProfile().getDesignation() != null) {
            String des = user.getEmployeeProfile().getDesignation().toLowerCase();
            if (des.contains("lead") || des.contains("manager")) gross = 1800000.0;
            else if (des.contains("senior")) gross = 1400000.0;
            else if (des.contains("director")) gross = 2400000.0;
        }

        double stdDeduction = 75000.0;
        double taxableIncome = Math.max(0.0, gross - stdDeduction);
        double tax = 0.0;
        if (taxableIncome > 1500000.0) { tax += (taxableIncome - 1500000.0) * 0.30; taxableIncome = 1500000.0; }
        if (taxableIncome > 1200000.0) { tax += (taxableIncome - 1200000.0) * 0.20; taxableIncome = 1200000.0; }
        if (taxableIncome > 1000000.0) { tax += (taxableIncome - 1000000.0) * 0.15; taxableIncome = 1000000.0; }
        if (taxableIncome > 700000.0)  { tax += (taxableIncome - 700000.0) * 0.10; taxableIncome = 700000.0; }
        if (taxableIncome > 300000.0)  { tax += (taxableIncome - 300000.0) * 0.05; }
        double cess = tax * 0.04;
        double totalTax = tax + cess;
        double monthlyTds = Math.round((totalTax / 12.0) * 100.0) / 100.0;

        Map<String, Object> data = new HashMap<>();
        data.put("year", yr);
        data.put("grossSalary", gross);
        data.put("stdDeduction", stdDeduction);
        data.put("taxableIncome", Math.max(0.0, gross - stdDeduction));
        data.put("taxPayable", tax);
        data.put("cess", cess);
        data.put("netTax", totalTax);
        data.put("monthlyTds", monthlyTds);
        data.put("regime", "New Tax Regime (u/s 115BAC)");
        data.put("employeeName", user.getFullName());
        return ResponseEntity.ok(data);
    }

    /* ─── PF CONTRIBUTION DOWNLOAD & PREVIEW ────────────────────── */
    @GetMapping("/payroll/pf/download")
    public void downloadPfStatement(
            @RequestParam(name = "year", required = false) Integer year,
            HttpSession session,
            Principal principal,
            HttpServletResponse response) throws IOException {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) {
            response.sendRedirect("/payroll-login");
            return;
        }
        int yr = (year != null && year > 2000) ? year : java.time.LocalDate.now().getYear();
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=PF_Statement_" + yr + ".pdf");
        payrollDocumentService.writePfStatementPdf(user, yr, response.getOutputStream());
    }

    @GetMapping("/payroll/pf/preview")
    @ResponseBody
    public ResponseEntity<?> previewPfContribution(
            @RequestParam(name = "year", required = false) Integer year,
            HttpSession session,
            Principal principal) {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        int yr = (year != null && year > 2000) ? year : java.time.LocalDate.now().getYear();
        Map<String, Object> data = new HashMap<>();
        data.put("year", yr);
        data.put("employeeName", user.getFullName());
        data.put("uan", "101234567890");
        data.put("pfNumber", "KN/BNG/0012345/000/" + user.getUsername());
        data.put("monthlyWages", 15000.0);
        data.put("monthlyEmployeeShare", 1800.0);
        data.put("monthlyEmployerPf", 550.0);
        data.put("monthlyEmployerEps", 1250.0);
        data.put("annualEmployeeShare", 21600.0);
        data.put("annualEmployerTotal", 21600.0);
        data.put("totalBalance", 86400.0);
        return ResponseEntity.ok(data);
    }

    /* ─── COMPENSATION DETAILS & DOWNLOAD ───────────────────────── */
    @GetMapping("/payroll/compensation/details")
    @ResponseBody
    public ResponseEntity<?> getCompensationDetails(
            HttpSession session,
            Principal principal) {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        double ctc = 960000.0;
        if (user.getEmployeeProfile() != null && user.getEmployeeProfile().getDesignation() != null) {
            String des = user.getEmployeeProfile().getDesignation().toLowerCase();
            if (des.contains("lead") || des.contains("manager")) ctc = 1800000.0;
            else if (des.contains("senior")) ctc = 1400000.0;
            else if (des.contains("director")) ctc = 2400000.0;
        }

        double monthlyGross = ctc / 12.0;
        double basic = monthlyGross * 0.50;
        double hra = monthlyGross * 0.25;
        double special = monthlyGross * 0.25;
        double epf = 1800.0;
        double gratuity = basic * 0.0481;

        Map<String, Object> data = new HashMap<>();
        data.put("employeeName", user.getFullName());
        data.put("annualCtc", ctc);
        data.put("monthlyGross", monthlyGross);
        data.put("basicMonthly", basic);
        data.put("basicAnnual", basic * 12);
        data.put("hraMonthly", hra);
        data.put("hraAnnual", hra * 12);
        data.put("specialMonthly", special);
        data.put("specialAnnual", special * 12);
        data.put("epfMonthly", epf);
        data.put("epfAnnual", epf * 12);
        data.put("gratuityMonthly", Math.round(gratuity * 100.0) / 100.0);
        data.put("gratuityAnnual", Math.round(gratuity * 12 * 100.0) / 100.0);
        data.put("inHandMonthly", Math.round((monthlyGross - epf - 200.0) * 100.0) / 100.0);
        return ResponseEntity.ok(data);
    }

    @GetMapping("/payroll/compensation/download")
    public void downloadCompensationAnnexure(
            HttpSession session,
            Principal principal,
            HttpServletResponse response) throws IOException {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) {
            response.sendRedirect("/payroll-login");
            return;
        }
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=CTC_Annexure_" + user.getUsername() + ".pdf");
        payrollDocumentService.writeCompensationAnnexurePdf(user, response.getOutputStream());
    }

    /* ─── FORM 16 DOWNLOAD & PREVIEW ────────────────────────────── */
    @GetMapping("/payroll/form16/download")
    public void downloadForm16(
            @RequestParam(name = "year", required = false) Integer year,
            HttpSession session,
            Principal principal,
            HttpServletResponse response) throws IOException {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) {
            response.sendRedirect("/payroll-login");
            return;
        }
        int yr = (year != null && year > 2000) ? year : java.time.LocalDate.now().getYear();
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=Form16_AY" + (yr + 1) + "_" + (yr + 2) + ".pdf");
        payrollDocumentService.writeForm16Pdf(user, yr, response.getOutputStream());
    }

    @GetMapping("/payroll/form16/preview")
    @ResponseBody
    public ResponseEntity<?> previewForm16(
            @RequestParam(name = "year", required = false) Integer year,
            HttpSession session,
            Principal principal) {
        User user = getAuthenticatedUser(session, principal);
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        int yr = (year != null && year > 2000) ? year : java.time.LocalDate.now().getYear();
        Map<String, Object> data = new HashMap<>();
        data.put("assessmentYear", (yr + 1) + "-" + (yr + 2));
        data.put("financialYear", yr + "-" + (yr + 1));
        data.put("employerName", "Textora Technology Pvt. Ltd.");
        data.put("employerTan", "BLRT12345F");
        data.put("employerPan", "AAMCT5123G");
        data.put("employeeName", user.getFullName());
        data.put("employeePan", "XXXXX1234F");
        data.put("totalTaxDeducted", 50000.0);
        data.put("totalTaxDeposited", 50000.0);
        data.put("status", "Digitally Signed & Form 16 Part A/B Generated");
        return ResponseEntity.ok(data);
    }

}
