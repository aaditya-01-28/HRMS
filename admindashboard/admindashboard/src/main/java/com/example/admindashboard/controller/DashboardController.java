package com.example.admindashboard.controller;
import jakarta.servlet.http.HttpSession;
import com.example.admindashboard.model.*;
import com.example.admindashboard.repository.*;
import com.example.admindashboard.service.AuditLogService;
import com.example.admindashboard.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import com.example.admindashboard.repository.LeaveRequestRepository;
import com.example.admindashboard.service.GoalBurnChartService;
import java.security.Principal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import com.example.admindashboard.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
@Controller
public class DashboardController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompanyDetailsRepository companyDetailsRepository;

    @Autowired
    private TimesheetRepository timesheetRepository;
    
    @Autowired
    private ResignationRequestRepository resignationRequestRepository;

    @Autowired
    private WeeklyTimesheetRepository weeklyTimesheetRepository;

    @Autowired
    private JobPostingRepository jobPostingRepository;

    @Autowired
    private ReferralRepository referralRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private com.example.admindashboard.service.CustomUserDetailsService customUserDetailsService;

    @Autowired
    private com.example.admindashboard.repository.MeetingRepository meetingRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private EmailService emailService;


    @Autowired
    private com.example.admindashboard.repository.PerformanceFeedbackRequestRepository performanceFeedbackRequestRepository;

    @Autowired
    private com.example.admindashboard.repository.FeedbackRequestFieldRepository feedbackRequestFieldRepository;

    @Autowired
    private com.example.admindashboard.repository.EmployeeFeedbackRepository employeeFeedbackRepository;

    @Autowired
    private com.example.admindashboard.repository.PerformanceReviewRepository performanceReviewRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private LeaveRequestRepository leaveRequestRepository;
    
    


    @Autowired
    private com.example.admindashboard.repository.AttendanceRepository attendanceRepository;

    @Autowired
    private com.example.admindashboard.repository.EmployeeProfileRepository employeeProfileRepository;

    @Autowired
    private com.example.admindashboard.repository.ItAssetRepository itAssetRepository;

    @Autowired
    private com.example.admindashboard.repository.EmployeeLeaveWalletRepository employeeLeaveWalletRepository;

    // --- 1. LOGIN PAGE MAPPINGS ---

    @GetMapping("/")
    public String rootRedirect() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String showLoginPage() {
        return "index";
    }

    // --- 2. POST-LOGIN TRAFFIC COP ---

    @GetMapping("/default-redirect")
    public String defaultRedirect(HttpServletRequest request, Principal principal) {
        if (principal != null) {
            User user = userRepository.findByUsername(principal.getName()).orElse(null);
            if (user != null && user.isRequiresPasswordChange()) {
                return "redirect:/change-password";
            }
        }
        
        if (request.isUserInRole("SENIOR_MANAGER")) {
            return "redirect:/senior_manager/dashboard";
        } else if (request.isUserInRole("SENIOR_HR")) {
            return "redirect:/senior_hr/dashboard";
        } else if (request.isUserInRole("SENIOR_LND_HEAD")) {
            return "redirect:/senior_lnd/dashboard";
        } else if (request.isUserInRole("SENIOR_ACCOUNTS_HEAD")) {
            return "redirect:/senior_accounts/dashboard";
        } else if (request.isUserInRole("SENIOR_TRANSPORT_HEAD")) {
            return "redirect:/senior_transport/dashboard";
        } else if (request.isUserInRole("SENIOR_REWARDS_HEAD")) {
            return "redirect:/senior_rewards/dashboard";
        } else if (request.isUserInRole("SENIOR_FACILITY_HEAD")) {
            return "redirect:/senior_facility/dashboard";
        } else if (request.isUserInRole("SENIOR_IT_HEAD")) {
            return "redirect:/senior_it/dashboard";
        } else if (request.isUserInRole("FACILITY_L2")) {
            return "redirect:/facility/dashboard";
        } else if (request.isUserInRole("SUPER_ADMIN")) {
            return "redirect:/superadmin/dashboard";
        } else if (request.isUserInRole("HR_ADMIN") ||
            request.isUserInRole("IT_ADMIN") || request.isUserInRole("HR_MANAGER") ||
            request.isUserInRole("PROJECT_MANAGER") || request.isUserInRole("FINANCE")) {
            return "redirect:/admin/dashboard";
        } else if (request.isUserInRole("IT_SUPPORT")) {
            return "redirect:/itsupport/dashboard";
        } else if (request.isUserInRole("LND")) {
            return "redirect:/learninghead/dashboard";
        } else if (request.isUserInRole("MANAGER") || request.isUserInRole("HR_EXECUTIVE") ||
                   request.isUserInRole("RECRUITER")) {
            return "redirect:/manager/dashboard";
        } else if (request.isUserInRole("TRANSPORT")) {
            return "redirect:/transportation/dashboard";
        } else if (request.isUserInRole("AUDITOR") || request.isUserInRole("FINANCE")) {
            return "redirect:/accounts/dashboard";
        } else if (request.isUserInRole("HR_MANAGER")) {
            return "redirect:/HR/dashboard";
        } else if (request.isUserInRole("CLIENT")) {
            return "redirect:/client/dashboard";
        } else if (request.isUserInRole("REWARDS")) {
            return "redirect:/rewards-manager/dashboard";
        } else {
            return "redirect:/employee/dashboard";
        }
    }

    @GetMapping("/change-password")
    public String showChangePasswordPage(Principal principal) {
        if (principal == null) return "redirect:/login";
        return "change-password";
    }

    @PostMapping("/change-password")
    public String processChangePassword(@RequestParam("newPassword") String newPassword, Principal principal) {
        if (principal != null) {
            User user = userRepository.findByUsername(principal.getName()).orElse(null);
            if (user != null) {
                user.setPassword(passwordEncoder.encode(newPassword));
                user.setRequiresPasswordChange(false);
                userRepository.save(user);
                return "redirect:/default-redirect";
            }
        }
        return "redirect:/login";
    }

    // --- PROTECTED ROUTES ---

    // FIXED LOCK: Any user with the 'admin_dashboard_view' key can enter the portal
    @PreAuthorize("hasAuthority('admin_dashboard_view')")
    @GetMapping("/admin/dashboard")
    public String showAdminDashboard(Model model, Principal principal) {

        // Count all internal staff (Super Admin, HR, Manager, Employee, etc.)
        // EXCLUDES Clients and Soft-Deleted (INACTIVE) accounts
        long totalEmployees = userRepository.findAll().stream()
                .filter(u -> u.getRole() != null &&
                        !"CLIENT".equalsIgnoreCase(u.getRole().getRoleName()) &&
                        !"INACTIVE".equalsIgnoreCase(u.getStatus()))
                .count();

        // FIX: Count directly from the Client repository to perfectly match the Client Directory page.
        // This ignores any old, orphaned "User" test accounts (like CLI001) that don't have a real company profile.
        long totalClients = clientRepository.count();

        if (principal != null) {
            model.addAttribute("pendingMeetingInvites", getPendingMeetingInvites(principal.getName()));
        }

        model.addAttribute("empCount", totalEmployees);
        model.addAttribute("clientCount", totalClients);

        return "admin-dashboard";
    }

    @GetMapping("/api/verify-user")
    @ResponseBody
    public String verifyUser(@RequestParam String username) {
        return userRepository.findByUsername(username.trim().toUpperCase())
                .map(u -> "User found: " + u.getUsername() + " | Role: " + (u.getRole() != null ? u.getRole().getRoleName() : "None") + " | Password matches welcome123: " + "{noop}welcome123".equals(u.getPassword()))
                .orElse("User NOT found in database for ID: " + username.trim().toUpperCase());
    }

    @GetMapping("/client/dashboard")
    public String showClientDashboard(Model model, Principal principal) {

        // 1. Get the currently logged-in user
        User loggedInUser = userRepository.findByUsername(principal.getName()).orElseThrow();

        // 2. Fetch the projects specifically assigned to this client
        List<Project> clientProjects = projectRepository.findByClientId(loggedInUser.getId());

        // 3. Attach the projects to the model so the Modal can see them
        model.addAttribute("clientProjects", clientProjects);

        // Fetch the Client profile using the logged-in user
        Client client = clientRepository.findByUser_Username(principal.getName()).orElse(null);

        // Extract the Team Lead name securely
        String teamLeadName = "Assigning...";
        if (client != null && client.getTeamLead() != null && !client.getTeamLead().trim().isEmpty()) {
            teamLeadName = client.getTeamLead();
        }
        // Add it to the model so the HTML can display it
        model.addAttribute("teamLeadName", teamLeadName);

        return "client-dashboard";
    }

    private List<Meeting> getPendingMeetingInvites(String username) {
        User currentUser = userRepository.findByUsername(username).orElse(null);
        List<Meeting> allPending = meetingRepository.findByMeetingDateGreaterThanEqualOrderByMeetingDateAscStartTimeAsc(LocalDate.now())
                .stream().filter(m -> "PENDING".equals(m.getStatus()) && !m.getOrganizer().getUsername().equals(username)).toList();
                
        return allPending.stream().filter(meeting -> {
            String approvedIds = meeting.getApprovedEmployeeIds();
            if (approvedIds != null && !approvedIds.trim().isEmpty()) {
                List<String> approvedList = List.of(approvedIds.split(","));
                if (approvedList.contains(username)) {
                    return false;
                }
            }
            if (meeting.getSpecificEmployeeIds() != null && meeting.getSpecificEmployeeIds().contains(username)) return true;
            EmployeeProfile myProfile = currentUser != null ? currentUser.getEmployeeProfile() : null;
            EmployeeProfile organizerProfile = meeting.getOrganizer() != null ? meeting.getOrganizer().getEmployeeProfile() : null;
            if ("TEAM".equals(meeting.getParticipantType()) && myProfile != null && myProfile.getBusinessUnit() != null) {
                if (organizerProfile != null && myProfile.getBusinessUnit().equals(organizerProfile.getBusinessUnit())) {
                    return true;
                }
            }
            return false;
        }).toList();
    }

    @GetMapping({"/manager/dashboard", "/itsupport/dashboard", "/learninghead/dashboard", "/accounts/dashboard", "/transportation/dashboard", "/HR/dashboard", "/rewards-manager/dashboard", "/facility/dashboard"})
    public String showManagerDashboard(org.springframework.ui.Model model, java.security.Principal principal, jakarta.servlet.http.HttpServletRequest request) {
        String currentUserId = principal.getName();
        User currentUser = userRepository.findByUsername(currentUserId).orElseThrow();
        String myName = currentUser.getFullName();

        List<User> myTeam = userRepository.findAll().stream()
                .filter(u -> u.getEmployeeProfile() != null && myName.equalsIgnoreCase(u.getEmployeeProfile().getReportingManager()))
                .collect(Collectors.toList());

        List<String> teamUsernames = myTeam.stream().map(User::getUsername).collect(Collectors.toList());

        List<Map<String, Object>> unifiedRequests = new ArrayList<>();

        if (!teamUsernames.isEmpty()) {
            List<ServiceRequest> teamTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> teamUsernames.contains(t.getEmployeeId()) && "Open".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());
            for (ServiceRequest t : teamTickets) {
                Map<String, Object> map = new HashMap<>();
                map.put("type", "Service Request");
                map.put("employee", t.getEmployeeName());
                map.put("date", t.getSubmissionDate() != null ? t.getSubmissionDate().toString() : "");
                map.put("status", t.getStatus());
                map.put("description", t.getCategory() != null ? t.getCategory() : t.getType());
                map.put("reviewUrl", "/admin-helpdesk-requests");
                unifiedRequests.add(map);
            }

            List<Timesheet> teamTimesheets = timesheetRepository.findAll().stream()
                    .filter(t -> t.getUser() != null && teamUsernames.contains(t.getUser().getUsername())
                            && ("Pending".equalsIgnoreCase(t.getStatus()) || "Submitted".equalsIgnoreCase(t.getStatus())))
                    .collect(Collectors.toList());
            for (Timesheet t : teamTimesheets) {
                Map<String, Object> map = new HashMap<>();
                map.put("type", "Timesheet");
                map.put("employee", t.getUser().getFullName());
                map.put("date", t.getSubmissionDate() != null ? t.getSubmissionDate().toString() : "");
                map.put("status", t.getStatus());
                map.put("description", "Week: " + t.getWeekStartDate() + " to " + t.getWeekEndDate());
                map.put("reviewUrl", "/admin/timesheet-approval");
                unifiedRequests.add(map);
            }

            List<LeaveRequest> teamLeaves = leaveRequestRepository.findAll().stream()
                    .filter(l -> l.getUser() != null && teamUsernames.contains(l.getUser().getUsername()) && "PENDING".equalsIgnoreCase(l.getStatus()))
                    .collect(Collectors.toList());
            for (LeaveRequest l : teamLeaves) {
                Map<String, Object> map = new HashMap<>();
                map.put("type", "Leave");
                map.put("employee", l.getUser().getFullName());
                map.put("date", l.getCreatedAt() != null ? l.getCreatedAt().toString() : "");
                map.put("status", l.getStatus());
                map.put("description", l.getLeaveType() + " from " + l.getFromDate() + " to " + l.getToDate());
                map.put("reviewUrl", "/admin/leave-approvals");
                unifiedRequests.add(map);
            }
        }

        unifiedRequests.sort((m1, m2) -> ((String)m2.getOrDefault("date", "")).compareTo((String)m1.getOrDefault("date", "")));

        model.addAttribute("recentTickets", serviceRequestRepository.findTop3ByEmployeeIdOrderByIdDesc(currentUserId));
        model.addAttribute("teamRequests", unifiedRequests);
        model.addAttribute("pendingMeetingInvites", getPendingMeetingInvites(currentUserId));

        if (request.getRequestURI().contains("learninghead")) {
            return "learninghead-dashboard";
        } else if (request.getRequestURI().contains("accounts")) {
            return "accounts-dashboard";
        } else if (request.getRequestURI().contains("transportation")) {
            return "transport-dashboard";
        } else if (request.getRequestURI().contains("HR")) {
            return "hr-dashboard";
        } else if (request.getRequestURI().contains("rewards-manager")) {
            return "rewards-dashboard";
        } else if (request.getRequestURI().contains("facility")) {
            return "facility-dashboard";
        }
        return "manager-dashboard";
    }

    @GetMapping({
        "/manager/workflow", 
        "/accounts/workflow", 
        "/transportation/workflow", 
        "/HR/workflow", 
        "/rewards-manager/workflow",
        "/senior_manager/workflow",
        "/senior_hr/workflow",
        "/senior_lnd/workflow",
        "/senior_accounts/workflow",
        "/senior_transport/workflow",
        "/senior_rewards/workflow",
        "/facility/workflow",
        "/senior_facility/workflow",
        "/senior_it/workflow"
    })
    public String showManagerWorkflow(org.springframework.ui.Model model, java.security.Principal principal, jakarta.servlet.http.HttpServletRequest request) {
        String currentUserId = principal.getName();
        User currentUser = userRepository.findByUsername(currentUserId).orElseThrow();
        String myName = currentUser.getFullName();

        List<User> myTeam = userRepository.findAll().stream()
                .filter(u -> u.getEmployeeProfile() != null && myName.equalsIgnoreCase(u.getEmployeeProfile().getReportingManager()))
                .collect(Collectors.toList());

        List<String> teamUsernames = myTeam.stream().map(User::getUsername).collect(Collectors.toList());

        // --- PENDING ---
        List<LeaveRequest> pendingLeaves = new ArrayList<>();
        List<WeeklyTimesheet> pendingTimesheets = new ArrayList<>();
        List<ServiceRequest> pendingTickets = new ArrayList<>();
        List<ResignationRequest> pendingResignations = new ArrayList<>();
        List<ServiceRequest> approvedTickets = new ArrayList<>();
        List<ServiceRequest> rejectedTickets = new ArrayList<>();

        // --- APPROVED ---
        List<LeaveRequest> approvedLeaves = new ArrayList<>();
        List<WeeklyTimesheet> approvedTimesheets = new ArrayList<>();

        // --- REJECTED ---
        List<LeaveRequest> rejectedLeaves = new ArrayList<>();
        List<WeeklyTimesheet> rejectedTimesheets = new ArrayList<>();

        boolean isItSupport = currentUser.getRole() != null && "IT_SUPPORT".equalsIgnoreCase(currentUser.getRole().getRoleName());

        if (isItSupport) {
            List<ServiceRequest> allItTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> (t.getType() != null && "IT".equalsIgnoreCase(t.getType())) ||
                                 (t.getCategory() != null && 
                                  (t.getCategory().toLowerCase().contains("software") || 
                                   t.getCategory().toLowerCase().contains("hardware") || 
                                   t.getCategory().toLowerCase().contains("incident") ||
                                   t.getCategory().toLowerCase().contains("access") ||
                                   t.getCategory().toLowerCase().contains("network") ||
                                   t.getCategory().toLowerCase().contains("permission"))))
                    .collect(Collectors.toList());

            pendingTickets = allItTickets.stream()
                    .filter(t -> "Open".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());
                    
            // Also fetch assigned tickets for the user
            List<ServiceRequest> assignedTickets = allItTickets.stream()
                    .filter(t -> "Assigned".equalsIgnoreCase(t.getStatus()) && t.getAssignedTo() != null && t.getAssignedTo().contains(myName))
                    .collect(Collectors.toList());
            model.addAttribute("myAssignedTickets", assignedTickets);
            
            // Fetch other tickets (temporarily empty per user request)
            List<ServiceRequest> otherTickets = new java.util.ArrayList<>();
            model.addAttribute("otherTickets", otherTickets);
            
            // Add all IT tickets to model for the main IT Support tab
            model.addAttribute("allItTickets", allItTickets);
            
            // Dashboard Stats
            int totalTickets = allItTickets.size();
            int pendingCount = pendingTickets.size();
            int inProgressCount = (int) allItTickets.stream().filter(t -> "Assigned".equalsIgnoreCase(t.getStatus())).count();
            int resolvedTodayCount = (int) allItTickets.stream().filter(t -> "Close".equalsIgnoreCase(t.getStatus()) && java.time.LocalDate.now().equals(t.getActionDate())).count();
            String avgResolutionTime = "4.2 hrs"; // Mock for now
            
            model.addAttribute("totalTickets", totalTickets);
            model.addAttribute("pendingCount", pendingCount);
            model.addAttribute("inProgressCount", inProgressCount);
            model.addAttribute("resolvedTodayCount", resolvedTodayCount);
            model.addAttribute("avgResolutionTime", avgResolutionTime);
            
            // Category breakdown counts
            int softwareCount = (int) allItTickets.stream().filter(t -> t.getType().toLowerCase().contains("software")).count();
            int hardwareCount = (int) allItTickets.stream().filter(t -> t.getType().toLowerCase().contains("hardware")).count();
            int accessCount = (int) allItTickets.stream().filter(t -> t.getType().toLowerCase().contains("access") || t.getType().toLowerCase().contains("permission")).count();
            
            List<User> itSupportUsers = userRepository.findAll().stream()
                    .filter(u -> u.getRole() != null && "IT_SUPPORT".equalsIgnoreCase(u.getRole().getRoleName()))
                    .collect(Collectors.toList());
            model.addAttribute("itSupportUsers", itSupportUsers);
            int networkCount = (int) allItTickets.stream().filter(t -> t.getType().toLowerCase().contains("network") || t.getType().toLowerCase().contains("incident")).count();
            
            model.addAttribute("softwareCount", softwareCount);
            model.addAttribute("hardwareCount", hardwareCount);
            model.addAttribute("accessCount", accessCount);
            model.addAttribute("networkCount", networkCount);
            model.addAttribute("allItTickets", allItTickets);
        } else if (!teamUsernames.isEmpty()) {
            // Leaves
            pendingLeaves = leaveRequestRepository.findAll().stream()
                    .filter(l -> l.getUser() != null && teamUsernames.contains(l.getUser().getUsername()) && "Pending".equalsIgnoreCase(l.getStatus()))
                    .collect(Collectors.toList());
            approvedLeaves = leaveRequestRepository.findAll().stream()
                    .filter(l -> l.getUser() != null && teamUsernames.contains(l.getUser().getUsername()) && "Approved".equalsIgnoreCase(l.getStatus()))
                    .collect(Collectors.toList());
            rejectedLeaves = leaveRequestRepository.findAll().stream()
                    .filter(l -> l.getUser() != null && teamUsernames.contains(l.getUser().getUsername()) && "Rejected".equalsIgnoreCase(l.getStatus()))
                    .collect(Collectors.toList());

            // Timesheets
            pendingTimesheets = weeklyTimesheetRepository.findAll().stream()
                    .filter(t -> t.getUser() != null && teamUsernames.contains(t.getUser().getUsername())
                            && ("Pending".equalsIgnoreCase(t.getStatus()) || "Submitted".equalsIgnoreCase(t.getStatus())))
                    .collect(Collectors.toList());
            approvedTimesheets = weeklyTimesheetRepository.findAll().stream()
                    .filter(t -> t.getUser() != null && teamUsernames.contains(t.getUser().getUsername()) && "Approved".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());
            rejectedTimesheets = weeklyTimesheetRepository.findAll().stream()
                    .filter(t -> t.getUser() != null && teamUsernames.contains(t.getUser().getUsername()) && "Rejected".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());

            // Service Requests
            pendingTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> teamUsernames.contains(t.getEmployeeId()) && ("Open".equalsIgnoreCase(t.getStatus()) || "In Progress".equalsIgnoreCase(t.getStatus())))
                    .collect(Collectors.toList());
            
            // Resignations
            pendingResignations = resignationRequestRepository.findAll().stream()
                    .filter(r -> r.getEmployee() != null && teamUsernames.contains(r.getEmployee().getUsername()) && "PENDING_MANAGER".equals(r.getStatus()))
                    .collect(Collectors.toList());
            
            approvedTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> teamUsernames.contains(t.getEmployeeId()) && ("Approved".equalsIgnoreCase(t.getStatus()) || "Resolved".equalsIgnoreCase(t.getStatus())))
                    .collect(Collectors.toList());
            rejectedTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> teamUsernames.contains(t.getEmployeeId()) && "Rejected".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());
        }

        int totalPending = pendingLeaves.size() + pendingTimesheets.size() + pendingTickets.size();
        int totalApproved = approvedLeaves.size() + approvedTimesheets.size() + approvedTickets.size();
        int totalRejected = rejectedLeaves.size() + rejectedTimesheets.size() + rejectedTickets.size();

        model.addAttribute("pendingLeaves", pendingLeaves);
        model.addAttribute("pendingTimesheets", pendingTimesheets);
        model.addAttribute("pendingTickets", pendingTickets);
        model.addAttribute("pendingResignations", pendingResignations);
        model.addAttribute("approvedLeaves", approvedLeaves);
        model.addAttribute("approvedTimesheets", approvedTimesheets);
        model.addAttribute("approvedTickets", approvedTickets);
        model.addAttribute("rejectedLeaves", rejectedLeaves);
        model.addAttribute("rejectedTimesheets", rejectedTimesheets);
        model.addAttribute("rejectedTickets", rejectedTickets);
        
        // Combine all timesheet lists for "Recent Timesheets" table in the frontend
        java.util.List<WeeklyTimesheet> allTimesheets = new ArrayList<>();
        allTimesheets.addAll(pendingTimesheets);
        allTimesheets.addAll(approvedTimesheets);
        allTimesheets.addAll(rejectedTimesheets);
        model.addAttribute("allTimesheets", allTimesheets);
        model.addAttribute("totalPending", totalPending);
        model.addAttribute("totalApproved", totalApproved);
        model.addAttribute("totalRejected", totalRejected);
        
        // Fetch L1/L2 Support users for genuine assignment dropdown
        java.util.List<com.example.admindashboard.model.User> assignableUsers = userRepository.findAll().stream()
                .filter(u -> {
                    if (u.getRole() == null || !"ACTIVE".equals(u.getStatus())) return false;
                    String r = u.getRole().getRoleName();
                    // Using Admin/HR/IT roles as the genuine "Level 1 / Level 2" support assignees
                    return "ROLE_SUPER_ADMIN".equals(r) || "ROLE_ADMIN".equals(r) || "ROLE_HR_ADMIN".equals(r) || "ROLE_IT_ADMIN".equals(r);
                })
                .collect(Collectors.toList());
        model.addAttribute("assignableUsers", assignableUsers);
        
        model.addAttribute("user", currentUser);
        model.addAttribute("isItSupport", isItSupport);

        String uri = request.getRequestURI().toLowerCase();
        if (uri.contains("/senior_")) {
            String[] parts = request.getRequestURI().split("/");
            if (parts.length >= 2) {
                model.addAttribute("backUrl", "/" + parts[1] + "/dashboard");
            }
        }

        if (uri.contains("accounts")) {
            java.util.List<ServiceRequest> allAccountsTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> "PAYROLL".equalsIgnoreCase(t.getType()) || "FINANCE".equalsIgnoreCase(t.getType()))
                    .collect(Collectors.toList());

            java.util.List<ServiceRequest> pendingAccountsTickets = allAccountsTickets.stream()
                    .filter(t -> "Open".equalsIgnoreCase(t.getStatus()) || "Assigned".equalsIgnoreCase(t.getStatus()) || "Close".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());

            model.addAttribute("allItTickets", allAccountsTickets);
            model.addAttribute("pendingTickets", pendingAccountsTickets);
            model.addAttribute("otherTickets", new java.util.ArrayList<>());
            model.addAttribute("isItSupport", true); // To trigger the UI list rendering correctly

            return "accounts-workflow";
        } else if (uri.contains("transportation") || uri.contains("transport")) {
            java.util.List<ServiceRequest> allTransportTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> "TRANSPORT".equalsIgnoreCase(t.getType()) || "TRANSPORTATION".equalsIgnoreCase(t.getType()) || "FACILITY".equalsIgnoreCase(t.getType()))
                    .collect(Collectors.toList());

            java.util.List<ServiceRequest> pendingTransportTickets = allTransportTickets.stream()
                    .filter(t -> "Open".equalsIgnoreCase(t.getStatus()) || "Assigned".equalsIgnoreCase(t.getStatus()) || "Close".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());

            model.addAttribute("allItTickets", allTransportTickets);
            model.addAttribute("pendingTickets", pendingTransportTickets);
            model.addAttribute("otherTickets", new java.util.ArrayList<>());
            model.addAttribute("isItSupport", true); // To trigger the UI list rendering correctly

            return "transport-workflow";
        } else if (uri.contains("hr")) {
            
            // 1. HR Tickets (Pending) -> Used for 'HR Tickets' tab
            java.util.List<ServiceRequest> hrTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> "HR".equalsIgnoreCase(t.getType()) || "HUMAN_RESOURCES".equalsIgnoreCase(t.getType()))
                    .collect(Collectors.toList());
                    
            java.util.List<ServiceRequest> pendingHrTickets = hrTickets.stream()
                    .filter(t -> "Open".equalsIgnoreCase(t.getStatus()) || "Assigned".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());

            // 2. Accounts/Finance Tickets -> Used for 'Accounts/Finance' tab
            java.util.List<ServiceRequest> accountsTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> "PAYROLL".equalsIgnoreCase(t.getType()) || "FINANCE".equalsIgnoreCase(t.getType()))
                    .collect(Collectors.toList());
                    
            // We'll pass HR tickets as 'pendingTickets' and Accounts tickets as 'accountsTickets'
            // We also need all globally pending leaves and timesheets!
            java.util.List<LeaveRequest> allPendingLeaves = leaveRequestRepository.findAll().stream()
                    .filter(l -> "PENDING".equalsIgnoreCase(l.getStatus()) || "PENDING_HR".equalsIgnoreCase(l.getStatus()))
                    .collect(Collectors.toList());
                    
            java.util.List<WeeklyTimesheet> allPendingTimesheets = weeklyTimesheetRepository.findAll().stream()
                    .filter(t -> "Submitted".equalsIgnoreCase(t.getStatus()) || "Pending".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());

            model.addAttribute("pendingLeaves", allPendingLeaves);
            model.addAttribute("pendingTimesheets", allPendingTimesheets);
            
            // Reusing existing model names to avoid massive UI refactoring, we'll map them in HTML
            model.addAttribute("pendingTickets", pendingHrTickets);
            model.addAttribute("myAssignedTickets", accountsTickets); 
            model.addAttribute("otherTickets", new java.util.ArrayList<>());
            
            model.addAttribute("isItSupport", false); // HR workflow shows all tabs normally
            // For HR managers, resignation approvals are routed directly to Senior HR
            if (request.getRequestURI().contains("senior_hr")) {
                pendingResignations = resignationRequestRepository.findAll().stream()
                        .filter(r -> "PENDING_HR".equalsIgnoreCase(r.getStatus()) 
                                || "PENDING_MANAGER".equalsIgnoreCase(r.getStatus()) 
                                || "PENDING_L2".equalsIgnoreCase(r.getStatus()) 
                                || "PENDING".equalsIgnoreCase(r.getStatus()))
                        .collect(java.util.stream.Collectors.toList());
                model.addAttribute("isSeniorHr", true);
            } else {
                pendingResignations = resignationRequestRepository.findByStatus("PENDING_MANAGER");
                model.addAttribute("isSeniorHr", false);
            }
            model.addAttribute("pendingResignations", pendingResignations);

            // Fetch referrals for both L2 and L3 HR profiles
            java.util.List<Referral> referrals = referralRepository.findAll();
            model.addAttribute("pendingReferrals", referrals);

            return "hr-workflow";
        } else if (uri.contains("facility")) {
            java.util.List<ServiceRequest> facilityTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> "FACILITIES".equalsIgnoreCase(t.getType()) || "FACILITY".equalsIgnoreCase(t.getType()))
                    .collect(Collectors.toList());
            
            java.util.List<ServiceRequest> pendingFacilityTickets = facilityTickets.stream()
                    .filter(t -> "Open".equalsIgnoreCase(t.getStatus()) || "Assigned".equalsIgnoreCase(t.getStatus()) || "Close".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());

            java.util.List<ServiceRequest> otherTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> !("FACILITIES".equalsIgnoreCase(t.getType()) || "FACILITY".equalsIgnoreCase(t.getType())))
                    .collect(Collectors.toList());

            String backUrl = "/facility/dashboard";
            if (uri.contains("senior")) {
                backUrl = "/senior_facility/my_space?tab=dashboard";
            }
            model.addAttribute("backUrl", backUrl);

            model.addAttribute("allItTickets", facilityTickets);
            model.addAttribute("pendingTickets", pendingFacilityTickets);
            model.addAttribute("otherTickets", otherTickets);
            model.addAttribute("isItSupport", true); // Trigger table view

            return "facility-workflow";
        } else if (uri.contains("rewards")) {
            java.util.List<ServiceRequest> rewardsTickets = serviceRequestRepository.findAll().stream()
                    .filter(t -> "REWARDS".equalsIgnoreCase(t.getType()))
                    .collect(Collectors.toList());
            
            java.util.List<ServiceRequest> pendingRewardsTickets = rewardsTickets.stream()
                    .filter(t -> "Open".equalsIgnoreCase(t.getStatus()) || "Assigned".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());

            // Also pass all pending leaves and timesheets for Rewards manager as in HR
            java.util.List<LeaveRequest> allPendingLeaves = leaveRequestRepository.findAll().stream()
                    .filter(l -> "PENDING".equalsIgnoreCase(l.getStatus()))
                    .collect(Collectors.toList());
                    
            java.util.List<WeeklyTimesheet> allPendingTimesheets = weeklyTimesheetRepository.findAll().stream()
                    .filter(t -> "Submitted".equalsIgnoreCase(t.getStatus()) || "Pending".equalsIgnoreCase(t.getStatus()))
                    .collect(Collectors.toList());

            model.addAttribute("pendingLeaves", allPendingLeaves);
            model.addAttribute("pendingTimesheets", allPendingTimesheets);
            
            String backUrl = "/rewards-manager/dashboard";
            if (uri.contains("senior")) {
                backUrl = "/senior_rewards/my_space?tab=dashboard";
            }
            model.addAttribute("backUrl", backUrl);

            model.addAttribute("allItTickets", rewardsTickets);
            model.addAttribute("pendingTickets", pendingRewardsTickets);
            model.addAttribute("otherTickets", new java.util.ArrayList<>());
            model.addAttribute("isItSupport", false);

            return "rewards-workflow";
        }
        
        java.util.List<ResignationRequest> allManagerResignations = resignationRequestRepository.findByStatus("PENDING_MANAGER");
        model.addAttribute("pendingResignations", allManagerResignations);
        java.util.List<Referral> allReferrals = referralRepository.findAll();
        model.addAttribute("pendingReferrals", allReferrals);
        
        return "manager-workflow";
    }

    @GetMapping("/employee/dashboard")
    public String showEmployeeDashboard(Model model, Principal principal) {

        String currentUserId = principal.getName();

        List<ServiceRequest> recentTickets =
                serviceRequestRepository.findTop3ByEmployeeIdOrderByIdDesc(currentUserId);

        model.addAttribute("recentTickets", recentTickets);
        model.addAttribute("pendingMeetingInvites",
                getPendingMeetingInvites(currentUserId));

        User currentUser = userRepository.findByUsername(currentUserId)
                .orElse(null);

        boolean showMySpace = true;

        if (currentUser != null && currentUser.getRole() != null) {

            String roleName = currentUser.getRole().getRoleName();

            showMySpace =
                    "SENIOR_MANAGER".equals(roleName)
                    || "SENIOR_HR".equals(roleName)
                    || "SENIOR_LND_HEAD".equals(roleName)
                    || "SENIOR_ACCOUNTS_HEAD".equals(roleName)
                    || "SENIOR_TRANSPORT_HEAD".equals(roleName)
                    || "SENIOR_REWARDS_HEAD".equals(roleName)
                    || "SENIOR_IT_HEAD".equals(roleName);
        }
        System.out.println("================================");
        System.out.println("USERNAME = " + currentUserId);

        if(currentUser != null && currentUser.getRole() != null){
            System.out.println("ROLE = " + currentUser.getRole().getRoleName());
        }

        System.out.println("SHOW_MY_SPACE = " + showMySpace);
        System.out.println("================================");

        model.addAttribute("showMySpace", showMySpace);
        return "employee-dashboard";
    }

        /* ─── MODULARIZED: Referrals & Resignations moved to ReferralResignationController ─── */
    /* ─── MODULARIZED: Profile management moved to EmployeeProfileController ─── */
@GetMapping("/conference-room")
    public String showConferencePage(Model model, Principal principal, Authentication authentication) {
        String currentUsername = principal.getName();
        User currentUser = userRepository.findByUsername(currentUsername).orElse(null);

        List<Meeting> allUpcomingMeetings = meetingRepository
                .findByMeetingDateGreaterThanEqualOrderByMeetingDateAscStartTimeAsc(LocalDate.now())
                .stream()
                .filter(m -> !(m.getMeetingDate().isEqual(LocalDate.now()) && m.getEndTime().isBefore(java.time.LocalTime.now())))
                .collect(java.util.stream.Collectors.toList());

        List<Meeting> myBookings = allUpcomingMeetings.stream()
                .filter(meeting -> meeting.getOrganizer().getUsername().equals(currentUsername))
                .toList();

        List<Meeting> upcomingMeetings = allUpcomingMeetings.stream().filter(meeting -> {
            boolean isUserInvited = false;
            if (meeting.getSpecificEmployeeIds() != null && meeting.getSpecificEmployeeIds().contains(currentUsername)) {
                isUserInvited = true;
            } else if (meeting.getOrganizer().getUsername().equals(currentUsername)) {
                isUserInvited = true;
            } else {
                EmployeeProfile myProfile = currentUser != null ? currentUser.getEmployeeProfile() : null;
                EmployeeProfile organizerProfile = meeting.getOrganizer() != null ? meeting.getOrganizer().getEmployeeProfile() : null;
                if ("TEAM".equals(meeting.getParticipantType()) && myProfile != null && myProfile.getBusinessUnit() != null) {
                    if (organizerProfile != null && myProfile.getBusinessUnit().equals(organizerProfile.getBusinessUnit())) {
                        isUserInvited = true;
                    }
                }
            }

            return isUserInvited;
        }).toList();

        // FIXED: Dynamic Routing Logic for the "Back" Button
        String backUrl = "/default-redirect"; // Let the centralized redirect handler manage role-based routing

        model.addAttribute("myBookings", myBookings);
        model.addAttribute("upcomingMeetings", upcomingMeetings);
        model.addAttribute("user", currentUser);
        model.addAttribute("allUsers", userRepository.findAll());
        model.addAttribute("backUrl", backUrl); // Send the dynamic URL to the HTML page

        return "conference-room";
    }

        /* ─── MODULARIZED: Attendance & Leaves moved to AttendanceLeaveController ─── */
    /* ─── MODULARIZED: My Timesheets moved to TimesheetController ─── */
    /* ─── MODULARIZED: Email Signature & Passwords moved to EmployeeProfileController ─── */
@GetMapping("/my-whitecircle/login")
    public String showMyWhiteCircle(Model model, Principal principal) { 
        if (principal != null) {
            String username = principal.getName();
            User currentUser = userRepository.findByUsername(username).orElse(new User());
            
            model.addAttribute("user", currentUser);
            model.addAttribute("savedPassword", currentUser.getPassword()); 
        } else {
            model.addAttribute("user", new User());
            model.addAttribute("savedPassword", "");
        }
        // 1. Shows your crisp split login screen first when clicked from the dashboard
        return "my-whitecircle-login"; 
    }
    @GetMapping("/my-whitecircle")
    public String showMyWhiteCircleDashboard() {
        return "my-whitecircle";
    }

    @PostMapping("/my-whitecircle/login")
    public String processMyWhiteCircleLogin(
            @RequestParam("username") String typedUsername,
            @RequestParam("password") String typedPassword,
            Model model,
            Principal principal,
            HttpSession session) {

        if (principal != null) {

            String loginId = principal.getName();

            User currentUser = userRepository.findByUsername(loginId)
                    .orElse(new User());

            String dbPassword = currentUser.getPassword();

            if (!typedUsername.equalsIgnoreCase(loginId)
                    || dbPassword == null
                    || !passwordEncoder.matches(typedPassword, dbPassword)) {

                model.addAttribute("user", currentUser);
                model.addAttribute("savedPassword", typedPassword);
                model.addAttribute("authError", "Invalid credentials");

                return "my-whitecircle-login";
            }

            // SUCCESS LOGIN
            session.setAttribute("loggedInUser", currentUser);
        }

        return "redirect:/my-whitecircle";
    }
    @GetMapping("/coming-soon")
    public String comingSoonPage() {
        return "work-in-progress"; // Work In Progress page for static cards
    }

        /* ─── MODULARIZED: Mobile activation & favourites moved to EmployeeProfileController ─── */
    /* ─── MODULARIZED: ERP Timesheet moved to TimesheetController ─── */
    /* ─── MODULARIZED: My Timeoff moved to AttendanceLeaveController ─── */

    /* ─── MODULARIZED: Helpdesk, Service Requests, & Tickets moved to HelpdeskTicketController ─── */


    @GetMapping("/payroll")
    public String showPayrollPage() { return "redirect:/payroll-login"; }

        /* ─── MODULARIZED: Holidays & Regularization moved to AttendanceLeaveController ─── */
    /* ─── MODULARIZED: Staff & Client Management moved to StaffClientController ─── */
    /* ─── MODULARIZED: Timesheet Approvals moved to TimesheetController ─── */

    /* ─── MODULARIZED: Goals, Notifications, & Performance Feedback moved to EmployeeFeedbackController ─── */

    // FIXED LOCK: Global search requires basic admin view rights so Finance/Recruiters can use it
    @PreAuthorize("hasAnyAuthority('employee_view', 'admin_dashboard_view')")
    @GetMapping("/api/employees/search")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> globalSearch(@RequestParam("query") String query) {

        if (query == null || query.trim().length() < 2) {
            return ResponseEntity.ok(Collections.emptyList());
        }

        String keyword = query.trim();
        List<Map<String, Object>> results = new ArrayList<>();

        List<User> employees = userRepository.searchByKeyword(keyword);
        for (User u : employees) {
            if (u.getRole() != null && !"CLIENT".equalsIgnoreCase(u.getRole().getRoleName())) {
                Map<String, Object> map = new HashMap<>();
                EmployeeProfile profile = u.getEmployeeProfile();

                map.put("dbId", u.getId());
                map.put("fullName", u.getFullName());
                map.put("identifier", u.getUsername());
                map.put("designation", (profile != null && profile.getDesignation() != null) ? profile.getDesignation() : "Employee");
                map.put("department", (profile != null && profile.getBusinessUnit() != null) ? profile.getBusinessUnit() : "General");
                map.put("email", u.getEmail() != null ? u.getEmail() : "N/A");
                map.put("phone", (profile != null && profile.getMobileNumber() != null) ? profile.getMobileNumber() : "N/A");
                map.put("role", "EMPLOYEE");
                results.add(map);
            }
        }

        List<Client> clients = clientRepository.searchClients(keyword);
        for (Client c : clients) {
            Map<String, Object> map = new HashMap<>();
            map.put("dbId", c.getId());
            map.put("fullName", c.getCompanyName());
            map.put("identifier", c.getClientId());
            map.put("designation", "Client Partner (" + c.getContactPerson() + ")");
            map.put("department", c.getDomain() != null ? c.getDomain() : "External");
            map.put("email", c.getOfficialEmail() != null ? c.getOfficialEmail() : "N/A");
            map.put("phone", c.getPhoneNumber() != null ? c.getPhoneNumber() : "N/A");
            map.put("role", "CLIENT");
            results.add(map);
        }

        if (results.size() > 6) {
            results = results.subList(0, 6);
        }

        return ResponseEntity.ok(results);
    }
}
