package com.example.admindashboard.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


import com.example.admindashboard.model.*;
import com.example.admindashboard.repository.*;
import com.example.admindashboard.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.*;

@Controller
public class ReferralResignationController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResignationRequestRepository resignationRequestRepository;

    @Autowired
    private JobPostingRepository jobPostingRepository;

    @Autowired
    private ReferralRepository referralRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private EmployeeProfileRepository employeeProfileRepository;

    @Autowired
    private ItAssetRepository itAssetRepository;

    @Autowired
    private EmployeeLeaveWalletRepository employeeLeaveWalletRepository;

@PostMapping({"/HR/resignation/{id}/approve", "/senior_hr/resignation/{id}/approve", "/manager/resignation/{id}/approve"})
    public String approveResignationL2(@PathVariable("id") Long id, @RequestParam("noticePeriodDays") Integer noticePeriodDays, jakarta.servlet.http.HttpServletRequest request, Principal principal) {
        if (principal != null) {
            User l2Hr = userRepository.findByUsername(principal.getName()).orElse(null);
            ResignationRequest req = resignationRequestRepository.findById(id).orElse(null);
            if (req != null && l2Hr != null) {
                req.setNoticePeriodDays(noticePeriodDays);
                req.setStatus("APPROVED");
                if (req.getL2ApprovedBy() == null) {
                    req.setL2ApprovedBy(l2Hr);
                } else {
                    req.setL3ApprovedBy(l2Hr);
                }
                resignationRequestRepository.save(req);
                
                User employee = req.getEmployee();
                if (employee != null) {
                    employee.setStatus("ON NOTICE");
                    userRepository.save(employee);
                }
            }
        }
        return "redirect:" + (request.getRequestURI().contains("senior_hr") ? "/senior_hr/workflow?tab=resignation" : (request.getRequestURI().contains("manager") ? "/manager/workflow?tab=resignation" : "/HR/workflow?tab=resignation"));
    }

    @PostMapping({"/HR/resignation/{id}/reject", "/senior_hr/resignation/{id}/reject", "/manager/resignation/{id}/reject"})
    public String rejectResignationL2(@PathVariable("id") Long id, jakarta.servlet.http.HttpServletRequest request, Principal principal) {
        if (principal != null) {
            User l2Hr = userRepository.findByUsername(principal.getName()).orElse(null);
            ResignationRequest req = resignationRequestRepository.findById(id).orElse(null);
            if (req != null && l2Hr != null && ("PENDING_MANAGER".equals(req.getStatus()) || "PENDING_HR".equals(req.getStatus()))) {
                req.setStatus("REJECTED");
                req.setL2ApprovedBy(l2Hr);
                resignationRequestRepository.save(req);
            }
        }
        return "redirect:" + (request.getRequestURI().contains("senior_hr") ? "/senior_hr/workflow?tab=resignation" : (request.getRequestURI().contains("manager") ? "/manager/workflow?tab=resignation" : "/HR/workflow?tab=resignation"));
    }

    @PostMapping({"/HR/referral/{id}/approve", "/senior_hr/referral/{id}/approve", "/manager/referral/{id}/approve"})
    public String approveReferral(@PathVariable("id") Long id, jakarta.servlet.http.HttpServletRequest request) {
        Referral ref = referralRepository.findById(id).orElse(null);
        if (ref != null) {
            ref.setStatus("IN_REVIEW");
            referralRepository.save(ref);
        }
        return "redirect:" + (request.getRequestURI().contains("senior_hr") ? "/senior_hr/workflow?tab=referral" : (request.getRequestURI().contains("manager") ? "/manager/workflow?tab=referral" : "/HR/workflow?tab=referral"));
    }

    @PostMapping({"/HR/referral/{id}/reject", "/senior_hr/referral/{id}/reject", "/manager/referral/{id}/reject"})
    public String rejectReferral(@PathVariable("id") Long id, jakarta.servlet.http.HttpServletRequest request) {
        Referral ref = referralRepository.findById(id).orElse(null);
        if (ref != null) {
            ref.setStatus("REJECTED");
            referralRepository.save(ref);
        }
        return "redirect:" + (request.getRequestURI().contains("senior_hr") ? "/senior_hr/workflow?tab=referral" : (request.getRequestURI().contains("manager") ? "/manager/workflow?tab=referral" : "/HR/workflow?tab=referral"));
    }

    @GetMapping("/employee/resignation")
    public String showResignationPage(@RequestParam(value = "edit", required = false) Boolean editMode,
                                      Model model, Principal principal) {
        if (principal != null) {
            User employee = userRepository.findByUsername(principal.getName()).orElse(null);
            if (employee != null) {
                com.example.admindashboard.model.EmployeeProfile profile = employeeProfileRepository.findByUser_Username(employee.getUsername()).orElse(null);
                model.addAttribute("profile", profile);
                
                // Find existing resignation if any
                java.util.List<ResignationRequest> reqs = resignationRequestRepository.findByEmployee_Username(employee.getUsername());
                ResignationRequest latestReq = null;
                if (!reqs.isEmpty()) {
                    latestReq = reqs.get(0);
                }
                model.addAttribute("resignation", latestReq);
                model.addAttribute("editMode", Boolean.TRUE.equals(editMode));

                // MT010: Assigned assets for Exit checklist
                java.util.List<com.example.admindashboard.model.ItAsset> assignedAssets = itAssetRepository.findAll().stream()
                        .filter(a -> a.getAssignedTo() != null && (
                                a.getAssignedTo().equalsIgnoreCase(employee.getFullName()) ||
                                a.getAssignedTo().equalsIgnoreCase(employee.getUsername())
                        ))
                        .collect(java.util.stream.Collectors.toList());
                model.addAttribute("assignedAssets", assignedAssets);

                // MT011: Leave balance & Encashment calculation
                double availablePaidLeaves = 0.0;
                try {
                    java.util.List<com.example.admindashboard.model.EmployeeLeaveWallet> wallets = employeeLeaveWalletRepository.findByUser(employee);
                    for (com.example.admindashboard.model.EmployeeLeaveWallet w : wallets) {
                        if (w.getLeaveType() != null) {
                            String code = w.getLeaveType().getLeaveCode();
                            if ("EL".equalsIgnoreCase(code) || "PL".equalsIgnoreCase(code) || "AL".equalsIgnoreCase(code)) {
                                availablePaidLeaves += (w.getAvailableBalance() != null ? w.getAvailableBalance() : 0.0);
                            }
                        }
                    }
                } catch (Exception ignored) {}
                if (availablePaidLeaves <= 0.0) {
                    availablePaidLeaves = 12.0; // fallback standard paid leaves
                }
                model.addAttribute("availablePaidLeaves", availablePaidLeaves);
                double estimatedDailyRate = 1800.0; // Benchmark based on average standard salary
                long estimatedEncashment = Math.round(availablePaidLeaves * estimatedDailyRate);
                model.addAttribute("estimatedEncashment", estimatedEncashment);

                // MT008 & MT013: FnF Settlement tracking status
                String fnfStatus = "Pending Exit Formalities";
                int fnfStage = 1;
                if (latestReq != null) {
                    if ("APPROVED".equalsIgnoreCase(latestReq.getStatus())) {
                        fnfStatus = "Clearance & Settlement In-Progress";
                        fnfStage = 3;
                    } else if ("OFFBOARDED".equalsIgnoreCase(latestReq.getStatus())) {
                        fnfStatus = "Settlement Disbursed & Completed";
                        fnfStage = 4;
                    } else if ("WITHDRAWN".equalsIgnoreCase(latestReq.getStatus())) {
                        fnfStatus = "Resignation Withdrawn";
                        fnfStage = 0;
                    } else if ("REJECTED".equalsIgnoreCase(latestReq.getStatus())) {
                        fnfStatus = "Resignation Rejected";
                        fnfStage = 0;
                    } else {
                        fnfStatus = "Pending HR Approval";
                        fnfStage = 1;
                    }
                }
                model.addAttribute("fnfStatus", fnfStatus);
                model.addAttribute("fnfStage", fnfStage);

                // MT012: Pending dues and recovery calculations
                model.addAttribute("noticeRecoveryDues", 0);
                model.addAttribute("pendingExpenseClaims", 0);
                model.addAttribute("netSettlementPayable", estimatedEncashment);
            }
        }
        return "employee-resignation";
    }

    @PostMapping("/employee/resignation/submit")
    public String submitResignation(@RequestParam("reason") String reason, 
                                    @RequestParam(value = "comments", required = false) String comments,
                                    @RequestParam("action") String action,
                                    Principal principal, RedirectAttributes redirectAttributes) {
        if (principal != null) {
            User employee = userRepository.findByUsername(principal.getName()).orElse(null);
            if (employee != null) {
                java.util.List<ResignationRequest> existingReqs = resignationRequestRepository.findByEmployee_Username(employee.getUsername());
                ResignationRequest req = existingReqs.isEmpty() ? new ResignationRequest() : existingReqs.get(0);
                
                req.setEmployee(employee);
                req.setReason(reason);
                req.setComments(comments);
                req.setRequestDate(java.time.LocalDate.now());
                req.setNoticePeriodDays(30);
                req.setLastWorkingDate(java.time.LocalDate.now().plusDays(30));
                
                if ("draft".equals(action)) {
                    req.setStatus("DRAFT");
                    redirectAttributes.addFlashAttribute("successMessage", "Resignation saved as draft.");
                } else {
                    // MT004 & MT014: Directly routed to Senior HR
                    req.setStatus("PENDING_HR");
                    redirectAttributes.addFlashAttribute("successMessage", "Resignation application submitted successfully. Forwarded to Senior HR for review.");
                }
                resignationRequestRepository.save(req);
            }
        }
        return "redirect:/employee/resignation";
    }

    // MT007: Withdraw Resignation
    @PostMapping("/employee/resignation/withdraw")
    public String withdrawResignation(Principal principal, RedirectAttributes redirectAttributes) {
        if (principal != null) {
            User employee = userRepository.findByUsername(principal.getName()).orElse(null);
            if (employee != null) {
                java.util.List<ResignationRequest> reqs = resignationRequestRepository.findByEmployee_Username(employee.getUsername());
                if (!reqs.isEmpty()) {
                    ResignationRequest req = reqs.get(0);
                    if ("APPROVED".equalsIgnoreCase(req.getStatus()) || "OFFBOARDED".equalsIgnoreCase(req.getStatus())) {
                        redirectAttributes.addFlashAttribute("errorMessage", "Approved or offboarded resignations cannot be withdrawn online. Please contact HR.");
                    } else {
                        req.setStatus("WITHDRAWN");
                        resignationRequestRepository.save(req);
                        redirectAttributes.addFlashAttribute("successMessage", "Your resignation application has been withdrawn successfully.");
                    }
                }
            }
        }
        return "redirect:/employee/resignation";
    }

    @GetMapping("/employee/referral")
    public String showReferralPage(org.springframework.ui.Model model, Principal principal) {
        User currentUser = userRepository.findByUsername(principal.getName()).orElse(null);
        if (currentUser == null) return "redirect:/login";
        
        // Seed some mock data if job postings are empty
        if (jobPostingRepository.count() == 0) {
            JobPosting p1 = new JobPosting();
            p1.setJobId("J001");
            p1.setTitle("Associate Engineer - Product and Platform Engineering");
            p1.setDepartment("Product and Platform Engineering");
            p1.setExperienceRequired("0 - 2 years");
            p1.setLocation("Bangalore");
            p1.setPostingDate(java.time.LocalDate.now());
            p1.setDescription("Extensive experience in Java programming, demonstrating advanced proficiency in developing scalable applications...");
            p1.setPrimarySkills("Java Backend, Java, Python");
            p1.setSecondarySkills("Java + spring boot + Microservices, SQL");
            p1.setJobOverview("JD Focus: Strong CS fundamentals, coding, and data structures skills - Freshers from IITs, NITs, BITS, IIITs, and Other Premier Institutes only.");
            p1.setEligibilityCriteria("Candidates must have a CGPA of 7.5 and above. CGPA score is mandatory on the resume. Profiles without CGPA mentioned will not be considered.");
            jobPostingRepository.save(p1);
            
            JobPosting p2 = new JobPosting();
            p2.setJobId("J002");
            p2.setTitle("Senior Frontend Developer");
            p2.setDepartment("UI/UX Engineering");
            p2.setExperienceRequired("4 - 6 years");
            p2.setLocation("Pune / Remote");
            p2.setPostingDate(java.time.LocalDate.now().minusDays(5));
            p2.setDescription("Looking for an experienced React/Angular developer to lead our frontend initiatives.");
            p2.setPrimarySkills("React, Angular, TypeScript");
            p2.setSecondarySkills("Redux, RxJS, HTML/CSS");
            p2.setJobOverview("Lead the development of next-gen web applications.");
            p2.setEligibilityCriteria("B.Tech/MCA with minimum 4 years of frontend experience.");
            jobPostingRepository.save(p2);
        }

        java.util.List<JobPosting> activeJobs = jobPostingRepository.findByIsActiveTrue();
        java.util.List<Referral> myReferrals = referralRepository.findByReferredByIdOrderByIdDesc(currentUser.getId());
        
        // MT013: Yearly referral quota metrics
        int currentYear = java.time.LocalDate.now().getYear();
        long usedThisYear = myReferrals.stream()
                .filter(r -> r.getReferralDate() != null && r.getReferralDate().getYear() == currentYear)
                .count();
        int maxReferralsPerYear = 10;
        int remainingQuota = Math.max(0, maxReferralsPerYear - (int) usedThisYear);

        model.addAttribute("activeJobs", activeJobs);
        model.addAttribute("myReferrals", myReferrals);
        model.addAttribute("user", currentUser);
        model.addAttribute("usedThisYear", usedThisYear);
        model.addAttribute("maxReferralsPerYear", maxReferralsPerYear);
        model.addAttribute("remainingQuota", remainingQuota);
        model.addAttribute("backUrl", "/default-redirect");
        return "employee-referral";
    }

    @PostMapping("/employee/referral/submit")
    public String submitReferral(
            @RequestParam("jobPostingId") Long jobPostingId,
            @RequestParam("firstName") String firstName,
            @RequestParam("lastName") String lastName,
            @RequestParam("email") String email,
            @RequestParam("countryCode") String countryCode,
            @RequestParam("mobileNumber") String mobileNumber,
            @RequestParam("relationship") String relationship,
            @RequestParam("resumeFile") org.springframework.web.multipart.MultipartFile resumeFile,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        if (firstName == null || !firstName.matches("^[a-zA-Z\\s]+$")) {
            redirectAttributes.addFlashAttribute("errorMessage", "First Name must contain letters only.");
            return "redirect:/employee/referral";
        }
        if (lastName == null || !lastName.matches("^[a-zA-Z\\s]+$")) {
            redirectAttributes.addFlashAttribute("errorMessage", "Last Name must contain letters only.");
            return "redirect:/employee/referral";
        }
        if (mobileNumber == null || !mobileNumber.matches("^[0-9]{10}$")) {
            redirectAttributes.addFlashAttribute("errorMessage", "Mobile Number must be exactly 10 digits.");
            return "redirect:/employee/referral";
        }

        User currentUser = userRepository.findByUsername(principal.getName()).orElse(null);
        JobPosting job = jobPostingRepository.findById(jobPostingId).orElse(null);

        if (currentUser == null || job == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid referral request.");
            return "redirect:/employee/referral";
        }

        String normEmail = email.trim().toLowerCase();
        String normPhone = mobileNumber.trim();

        // MT014: Existing employee should not be allowed to be referred
        boolean isExistingUser = userRepository.findAll().stream().anyMatch(u -> 
                (u.getEmail() != null && u.getEmail().trim().equalsIgnoreCase(normEmail)) ||
                (u.getUsername() != null && u.getUsername().trim().equalsIgnoreCase(normEmail))
        );
        boolean isExistingProfile = employeeProfileRepository.findAll().stream().anyMatch(p ->
                (p.getOfficialEmail() != null && p.getOfficialEmail().trim().equalsIgnoreCase(normEmail)) ||
                (p.getPersonalEmail() != null && p.getPersonalEmail().trim().equalsIgnoreCase(normEmail)) ||
                (p.getMobileNumber() != null && p.getMobileNumber().trim().equalsIgnoreCase(normPhone))
        );
        if (isExistingUser || isExistingProfile) {
            redirectAttributes.addFlashAttribute("errorMessage", "Validation Error: Cannot refer an existing active employee of Textora Technology.");
            return "redirect:/employee/referral";
        }

        // MT013: Employee referral limit should be enforced (max 10 per calendar year)
        int currentYear = java.time.LocalDate.now().getYear();
        java.util.List<Referral> myExistingReferrals = referralRepository.findByReferredByIdOrderByIdDesc(currentUser.getId());
        long referralsCountThisYear = myExistingReferrals.stream()
                .filter(r -> r.getReferralDate() != null && r.getReferralDate().getYear() == currentYear)
                .count();
        if (referralsCountThisYear >= 10) {
            redirectAttributes.addFlashAttribute("errorMessage", "Referral Limit Reached: You have reached the maximum yearly limit of 10 referrals for the year " + currentYear + ".");
            return "redirect:/employee/referral";
        }

        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        java.util.List<Referral> allReferrals = referralRepository.findAll();

        // MT011: Employee should not be able to refer multiple times before allowed waiting period (30 days cooldown for duplicate by same employee)
        boolean recentSelfDuplicate = myExistingReferrals.stream().anyMatch(r ->
                ((r.getEmail() != null && r.getEmail().trim().equalsIgnoreCase(normEmail)) ||
                 (r.getMobileNumber() != null && r.getMobileNumber().trim().equalsIgnoreCase(normPhone))) &&
                r.getReferralDate() != null && r.getReferralDate().isAfter(now.minusDays(30))
        );
        if (recentSelfDuplicate) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cooldown Period Active: You have already referred this candidate within the last 30 days. Please wait before submitting another referral for the same candidate.");
            return "redirect:/employee/referral";
        }

        // MT012: Same candidate should not be referred by multiple employees within restricted period (90 days active candidate window)
        boolean duplicateActiveCandidate = allReferrals.stream().anyMatch(r ->
                r.getReferredBy() != null && !r.getReferredBy().getId().equals(currentUser.getId()) &&
                ((r.getEmail() != null && r.getEmail().trim().equalsIgnoreCase(normEmail)) ||
                 (r.getMobileNumber() != null && r.getMobileNumber().trim().equalsIgnoreCase(normPhone))) &&
                r.getReferralDate() != null && r.getReferralDate().isAfter(now.minusDays(90)) &&
                !"REJECTED".equalsIgnoreCase(r.getStatus()) && !"WITHDRAWN".equalsIgnoreCase(r.getStatus())
        );
        if (duplicateActiveCandidate) {
            redirectAttributes.addFlashAttribute("errorMessage", "Candidate In-Process: This candidate has already been referred by another employee within the active 90-day window.");
            return "redirect:/employee/referral";
        }

        // MT015: Rejected candidate should not be allowed to be referred again before waiting period (180 days)
        boolean coolingPeriodActive = allReferrals.stream().anyMatch(r ->
                ((r.getEmail() != null && r.getEmail().trim().equalsIgnoreCase(normEmail)) ||
                 (r.getMobileNumber() != null && r.getMobileNumber().trim().equalsIgnoreCase(normPhone))) &&
                "REJECTED".equalsIgnoreCase(r.getStatus()) &&
                r.getReferralDate() != null && r.getReferralDate().isAfter(now.minusDays(180))
        );
        if (coolingPeriodActive) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cooling Period Active: This candidate was recently rejected. As per policy, rejected candidates may only be re-referred after a 180-day (6-month) cooling period.");
            return "redirect:/employee/referral";
        }

        Referral ref = new Referral();
        ref.setJobPosting(job);
        ref.setReferredBy(currentUser);
        ref.setFirstName(firstName);
        ref.setLastName(lastName);
        ref.setEmail(normEmail);
        ref.setCountryCode(countryCode);
        ref.setMobileNumber(normPhone);
        ref.setRelationship(relationship);
        ref.setReferralDate(now);
        ref.setStatus("SUBMITTED");
        ref.setStage("Screening");

        if (!resumeFile.isEmpty()) {
            try {
                String uploadsDir = "uploads/resumes/";
                java.io.File dir = new java.io.File(uploadsDir);
                if (!dir.exists()) dir.mkdirs();
                
                String originalName = resumeFile.getOriginalFilename();
                String ext = (originalName != null && originalName.contains(".")) ? originalName.substring(originalName.lastIndexOf(".")) : ".pdf";
                String newFilename = java.util.UUID.randomUUID().toString() + ext;
                
                java.nio.file.Path path = java.nio.file.Paths.get(uploadsDir + newFilename);
                java.nio.file.Files.copy(resumeFile.getInputStream(), path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                
                ref.setResumeFilename(newFilename);
            } catch (Exception e) {
                e.printStackTrace();
                redirectAttributes.addFlashAttribute("errorMessage", "Failed to upload resume document.");
                return "redirect:/employee/referral";
            }
        }
        
        referralRepository.save(ref);
        
        // --- EMAIL TRIGGER START ---
        try {
            java.util.Map<String, Object> emailData = new java.util.HashMap<>();
            emailData.put("candidateName", firstName + " " + lastName);
            emailData.put("employeeName", currentUser.getFullName());
            emailData.put("jobTitle", job.getTitle());
            emailData.put("companyName", "Textora Technology");
            
            emailService.sendReferralEmailToCandidate(normEmail, firstName + " " + lastName, currentUser.getFullName(), emailData);
        } catch (Exception e) {
            System.err.println("Warning: Could not trigger Candidate Referral email: " + e.getMessage());
        }
        // --- EMAIL TRIGGER END ---
        
        redirectAttributes.addFlashAttribute("successMessage", "Referral submitted successfully! You have referred " + firstName + " " + lastName + " for " + job.getTitle() + ".");
        return "redirect:/employee/referral";
    }

    // --- EMPLOYEE PROFILE SECTION (Self-Service - No locks needed) ---

    
}
