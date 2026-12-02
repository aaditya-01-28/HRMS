package com.example.admindashboard.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


import com.example.admindashboard.model.*;
import com.example.admindashboard.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.*;

@Controller
public class AttendanceLeaveController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LeaveRequestRepository leaveRequestRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private EmployeeLeaveWalletRepository employeeLeaveWalletRepository;

@GetMapping("/apply-leave")
    public String showApplyLeavePage(Model model, Principal principal) {
        String username = principal.getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        if (currentUser == null) {
            return "redirect:/login";
        }

        model.addAttribute("user", currentUser);
        return "apply-leave";
    }

    @GetMapping("/leave-management")
    public String showLeaveManagement(Model model, Principal principal) {
        String username = principal.getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);
        if (currentUser == null) {
            return "redirect:/login";
        }
        model.addAttribute("user", currentUser);
        return "leave-management";
    }

    @GetMapping("/attendance")
    public String showAttendanceRegulation(Model model, Principal principal) {
        String username = principal.getName();
        User user = userRepository.findByUsername(username).orElse(null);
        model.addAttribute("user", user);
        model.addAttribute("currentWeek", LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-'W'ww")));
        return "attendance";
    }

    
@GetMapping("/my-timeoff")
    public String showMyTimeoff(Model model, Principal principal) {
        if (principal != null) {
            String loginId = principal.getName();
            User currentUser = userRepository.findByUsername(loginId).orElse(new User());
            model.addAttribute("user", currentUser);
        }
        return "my-timeoff";
    }

 // 1. THIS ALWAYS SHOWS THE LOGIN GATE FIRST WHEN CLICKED FROM THE MAIN DASHBOARD
    
@GetMapping("/holiday-list")
    public String showHolidayList() { return "holiday-list"; }


    // --- ADMIN & MANAGER PORTAL ROUTES (Secured via RBAC) ---

    // LOCK: Need 'employee_create' permission to access or submit this form
    @PreAuthorize("hasAuthority('employee_create')")
    
@GetMapping("/admin/attendance-regularization")
    public String showRegularizationPage() { return "admin-attendance-regularization"; }

}
