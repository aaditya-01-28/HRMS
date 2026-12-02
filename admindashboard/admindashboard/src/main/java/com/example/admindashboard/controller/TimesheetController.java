package com.example.admindashboard.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


import com.example.admindashboard.model.*;
import com.example.admindashboard.repository.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.*;

@Controller
public class TimesheetController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TimesheetRepository timesheetRepository;

    @Autowired
    private WeeklyTimesheetRepository weeklyTimesheetRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private com.example.admindashboard.service.CustomUserDetailsService customUserDetailsService;

    @Autowired
    private com.example.admindashboard.service.EmailService emailService;

@GetMapping("/employee/my-timesheets")
    public String showMyTimesheets() { return "my-timesheets"; }

    
@GetMapping("/erp/authenticate")
    public String showErpTimesheetLoginGate(Model model, Principal principal) {
        if (principal != null) {
            String loginId = principal.getName();
            User currentUser = userRepository.findByUsername(loginId).orElse(new User());
            
            model.addAttribute("user", currentUser);
            model.addAttribute("savedPassword", currentUser.getPassword() != null ? currentUser.getPassword() : ""); 
        } else {
            model.addAttribute("user", new User());
            model.addAttribute("savedPassword", "");
        }
        // Always force the split login page view first
        return "erp-login"; 
    }

    @GetMapping("/erp/logout")
    public String erpLogout(jakarta.servlet.http.HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response, org.springframework.security.core.Authentication auth) {
        if (auth != null) {
            new org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler().logout(request, response, auth);
        }
        return "redirect:/erp/authenticate";
    }
    @GetMapping("/erp-timesheet")
    public String erpTimesheetHub(
            Model model,
            Authentication authentication) {

        String backUrl = "/default-redirect";

        if (authentication != null &&
                authentication.getAuthorities().stream()
                        .anyMatch(a ->
                                a.getAuthority().equals("admin_dashboard_view"))) {

            backUrl = "/admin/dashboard";
        }

        model.addAttribute("backUrl", backUrl);

        if (authentication != null) {
            userRepository.findByUsername(authentication.getName())
                    .ifPresent(user -> model.addAttribute("user", user));
        }

        model.addAttribute("activeProjects", new ArrayList<>());
        model.addAttribute("submittedTimesheets", new ArrayList<>());

        return "erp-and-timesheet";
    }
    @GetMapping("/erp/back")
    public String erpBack(Authentication authentication) {

        if (authentication != null &&
            authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("admin_dashboard_view"))) {

            return "redirect:/admin/dashboard";
        }

        return "redirect:/default-redirect";
    }
    
    @PostMapping("/erp-timesheet")
    public String processErpTimesheetAuthentication(
            @RequestParam("username") String typedUsername,
            @RequestParam("password") String typedPassword,
            Model model, 
            Principal principal,
            jakarta.servlet.http.HttpServletRequest request,
            RedirectAttributes redirectAttributes) {

        Optional<User> optionalUser = userRepository.findByUsername(typedUsername);
        if (optionalUser.isPresent()) {
            User targetUser = optionalUser.get();
            String dbPassword = targetUser.getPassword() != null ? targetUser.getPassword().replace("{noop}", "") : "";
            
            if (dbPassword.equals(typedPassword)) {
                System.out.println("[ERP-PORTAL] Verification successful for user: " + typedUsername);
                
                // Swap the security context globally so the user is actually changed
                org.springframework.security.core.userdetails.UserDetails userDetails = customUserDetailsService.loadUserByUsername(typedUsername);
                org.springframework.security.authentication.UsernamePasswordAuthenticationToken newAuth = 
                    new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(newAuth);
                
                // Save context in session
                request.getSession().setAttribute(
                    org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, 
                    org.springframework.security.core.context.SecurityContextHolder.getContext()
                );
                
                model.addAttribute("user", targetUser);
                model.addAttribute("activeProjects", new ArrayList<>());
                model.addAttribute("submittedTimesheets", new ArrayList<>());
                
                String backUrl = "/default-redirect";

                if (userDetails.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("admin_dashboard_view"))) {

                    backUrl = "/admin/dashboard";
                }

                model.addAttribute("backUrl", backUrl);
                
                return "erp-and-timesheet"; 
            }
        }

        System.out.println("[ERP-PORTAL] FAILED verification attempt for user: " + typedUsername);
        
        // Send back an error signal to the frontend login view
        User currentUser = principal != null ? userRepository.findByUsername(principal.getName()).orElse(new User()) : new User();
        model.addAttribute("user", currentUser);
        model.addAttribute("authError", "Invalid credentials. Access Denied.");
        
        return "erp-login"; 
    }

    @GetMapping("/employee/create-timesheet")
    public String showCreateTimesheet() { return "create-timesheet"; }

    @GetMapping("/employee/daily-timecard")
    public String showDailyTimecard() { return "daily-timecard"; }

    @GetMapping("/employee/weekly-timecard")
    public String showWeeklyTimecard() { return "weekly-timecard"; }

    @GetMapping("/employee/monthly-timecard")
    public String showMonthlyTimecard() { return "monthly-timecard"; }

    @GetMapping("/employee/timesheet-report")
    public String showTimesheetReport() { return "timesheet-report"; }

    
@GetMapping("/admin/timesheet-approval")
    public String showTimesheetApprovalPage() { return "admin-timesheet-approval"; }

    @PreAuthorize("hasAnyAuthority('attendance_approve', 'attendance_edit')")
    
@PostMapping("/admin/timesheets/approve/{id}")
    public String approveTimesheet(@PathVariable Long id, java.security.Principal principal) {
        Timesheet timesheet = timesheetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid timesheet Id:" + id));

        timesheet.setStatus("Approved");

        if (principal != null) {
            timesheet.setApprovedBy(principal.getName());
        } else {
            timesheet.setApprovedBy("Admin");
        }

        timesheetRepository.save(timesheet);

        try {
            if (timesheet.getUser() != null && timesheet.getUser().getEmail() != null) {
                Map<String, Object> emailData = new HashMap<>();
                emailData.put("empName", timesheet.getUser().getFullName());

                emailService.sendRequestStatusUpdateToEmployee(
                        timesheet.getUser().getEmail(),
                        timesheet.getUser().getFullName(),
                        "Timesheet",
                        "Approved",
                        emailData
                );
            }
        } catch (Exception e) {
            System.err.println("⚠️ Warning: Could not trigger Timesheet email: " + e.getMessage());
        }

        return "redirect:/admin/timesheet-approval";
    }

}
