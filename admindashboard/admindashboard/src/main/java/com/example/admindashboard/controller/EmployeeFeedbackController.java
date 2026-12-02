package com.example.admindashboard.controller;

import com.example.admindashboard.model.*;
import com.example.admindashboard.repository.*;
import com.example.admindashboard.service.GoalBurnChartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for Employee Self-Service Goals, Notifications, and Performance Feedback.
 * Decoupled from DashboardController for modularity and high cohesion.
 */
@Controller
public class EmployeeFeedbackController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GoalRepository goalRepository;

    @Autowired
    private GoalUpdateRepository goalUpdateRepository;

    @Autowired
    private GoalBurnChartService goalBurnChartService;

    @Autowired
    private HrmsNotificationRepository hrmsNotificationRepository;

    @Autowired
    private PerformanceFeedbackRequestRepository performanceFeedbackRequestRepository;

    @Autowired
    private FeedbackRequestFieldRepository feedbackRequestFieldRepository;

    @Autowired
    private EmployeeFeedbackRepository employeeFeedbackRepository;

    @Autowired
    private PerformanceReviewRepository performanceReviewRepository;

    @Transactional
    @PostMapping("/employee/my-goals/{goalId}/delete")
    public String deleteGoal(@PathVariable Long goalId, Principal principal, RedirectAttributes redirectAttributes) {

        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new RuntimeException("Goal not found"));

        if (principal != null && goal.getUser() != null) {
            String currentUsername = principal.getName();
            boolean isOwner = currentUsername.equalsIgnoreCase(goal.getUser().getUsername());
            boolean isAssigner = goal.getAssignedBy() != null && currentUsername.equalsIgnoreCase(goal.getAssignedBy().getUsername());
            if (!isOwner && !isAssigner) {
                redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You are not authorized to delete this goal.");
                return "redirect:/employee/my-goals";
            }
        }

        goalUpdateRepository.deleteByGoal(goal);

        goalRepository.delete(goal);

        redirectAttributes.addFlashAttribute("successMessage", "Goal deleted successfully.");
        return "redirect:/employee/my-goals";
    }
    
    @GetMapping("/employee/goals/{goalId}/chart")
    @ResponseBody
    public List<BurnChartPoint> getGoalChart(
            @PathVariable Long goalId, Principal principal) {

        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() ->
                        new RuntimeException("Goal not found"));

        if (principal != null && goal.getUser() != null) {
            String currentUsername = principal.getName();
            boolean isOwner = currentUsername.equalsIgnoreCase(goal.getUser().getUsername());
            boolean isAssigner = goal.getAssignedBy() != null && currentUsername.equalsIgnoreCase(goal.getAssignedBy().getUsername());
            if (!isOwner && !isAssigner) {
                User currentUser = userRepository.findByUsername(currentUsername).orElse(null);
                boolean isManager = currentUser != null && currentUser.getRole() != null && "MANAGER".equalsIgnoreCase(currentUser.getRole().getRoleName());
                if (!isManager) {
                    return List.of();
                }
            }
        }

        return goalBurnChartService
                .generateSingleGoalBurnChart(goal);
    }


@GetMapping("/employee/notifications")
    public String showNotifications(Model model, Principal principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        List<HrmsNotification> notifications = hrmsNotificationRepository.findByUserOrderByCreatedAtDesc(user);
        
        // Mark all as read
        for (HrmsNotification n : notifications) {
            if (!n.isRead()) {
                n.setRead(true);
                hrmsNotificationRepository.save(n);
            }
        }
        
        model.addAttribute("notifications", notifications);
        model.addAttribute("user", user);
        
        return "employee-notifications";
    }

    @GetMapping("/employee/performance/feedback")
    public String showEmployeePerformanceFeedback(Model model, Principal principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        User employee = userRepository.findByUsername(principal.getName()).orElse(null);
        if (employee == null) {
            return "redirect:/login";
        }

        List<com.example.admindashboard.model.PerformanceFeedbackRequest> requests = 
            performanceFeedbackRequestRepository.findByEmployee(employee);
        
        List<com.example.admindashboard.model.PerformanceFeedbackRequest> pendingRequests = requests.stream()
            .filter(r -> "PENDING".equalsIgnoreCase(r.getStatus()) || "DRAFT".equalsIgnoreCase(r.getStatus()))
            .toList();
            
        List<com.example.admindashboard.model.PerformanceFeedbackRequest> completedRequests = requests.stream()
            .filter(r -> "COMPLETED".equalsIgnoreCase(r.getStatus()) || "FORWARDED_TO_HR".equalsIgnoreCase(r.getStatus()))
            .toList();

        model.addAttribute("requests", requests);
        model.addAttribute("pendingRequests", pendingRequests);
        model.addAttribute("completedRequests", completedRequests);
        model.addAttribute("user", employee);
        return "employee-performance-feedback";
    }

    @PostMapping("/employee/performance/feedback/submit")
    @org.springframework.transaction.annotation.Transactional
    public String submitEmployeePerformanceFeedback(
            @RequestParam("requestId") Long requestId,
            @RequestParam("rating") Double rating,
            @RequestParam(value = "comments", required = false) String comments,
            @RequestParam(value = "fieldId", required = false) List<Long> fieldIds,
            @RequestParam(value = "fieldValue", required = false) List<String> fieldValues,
            @RequestParam(value = "fieldEmployeeRating", required = false) List<Double> fieldEmployeeRatings,
            @RequestParam(value = "newFieldName", required = false) List<String> newFieldNames,
            @RequestParam(value = "newFieldDesc", required = false) List<String> newFieldDescs,
            @RequestParam(value = "newFieldRating", required = false) List<Double> newFieldRatings,
            @RequestParam(value = "newFieldValue", required = false) List<String> newFieldValues,
            @RequestParam(value = "action", required = false) String action,
            Principal principal,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {

        if (principal == null) {
            return "redirect:/login";
        }
        User employee = userRepository.findByUsername(principal.getName()).orElse(null);
        if (employee == null) {
            return "redirect:/login";
        }

        com.example.admindashboard.model.PerformanceFeedbackRequest req = 
            performanceFeedbackRequestRepository.findById(requestId).orElse(null);
        
        if (req == null || !req.getEmployee().getId().equals(employee.getId())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Request not found or unauthorized.");
            return "redirect:/employee/performance/feedback";
        }

        boolean isDraft = "saveDraft".equalsIgnoreCase(action);

        req.setRating(rating);
        req.setComments(comments != null ? comments : "");
        req.setStatus(isDraft ? "DRAFT" : "COMPLETED");
        req.setSubmittedAt(java.time.LocalDate.now());
        performanceFeedbackRequestRepository.save(req);

        // Save Answers to dynamic fields
        if (fieldIds != null) {
            for (int i = 0; i < fieldIds.size(); i++) {
                com.example.admindashboard.model.FeedbackRequestField f = 
                    feedbackRequestFieldRepository.findById(fieldIds.get(i)).orElse(null);
                if (f != null && f.getFeedbackRequest().getId().equals(requestId)) {
                    if (fieldValues != null && i < fieldValues.size()) {
                        f.setFieldValue(fieldValues.get(i));
                    }
                    if (fieldEmployeeRatings != null && i < fieldEmployeeRatings.size()) {
                        f.setEmployeeRating(fieldEmployeeRatings.get(i));
                    }
                    feedbackRequestFieldRepository.save(f);
                }
            }
        }

        // Save new dynamic fields added by employee
        if (newFieldNames != null) {
            for (int i = 0; i < newFieldNames.size(); i++) {
                String name = newFieldNames.get(i);
                if (name != null && !name.trim().isEmpty()) {
                    String desc = (newFieldDescs != null && i < newFieldDescs.size()) ? newFieldDescs.get(i) : "";
                    Double r = (newFieldRatings != null && i < newFieldRatings.size()) ? newFieldRatings.get(i) : 0.0;
                    String val = (newFieldValues != null && i < newFieldValues.size()) ? newFieldValues.get(i) : "";
                    
                    com.example.admindashboard.model.FeedbackRequestField f = new com.example.admindashboard.model.FeedbackRequestField();
                    f.setFeedbackRequest(req);
                    f.setFieldName(name);
                    f.setDescription(desc);
                    f.setEmployeeRating(r);
                    f.setFieldValue(val);
                    feedbackRequestFieldRepository.save(f);
                }
            }
        }

        if (isDraft) {
            redirectAttributes.addFlashAttribute("successMessage", "Feedback draft saved successfully!");
            return "redirect:/employee/performance/feedback";
        }

        // Save standard compatibility review: EmployeeFeedback (Only for final submission)
        com.example.admindashboard.model.EmployeeFeedback feedback = new com.example.admindashboard.model.EmployeeFeedback();
        feedback.setEmployee(employee);
        feedback.setReviewer(req.getManager());
        feedback.setRoleLevel(req.getRoleLevel());
        feedback.setRating1(rating);
        feedback.setRating2(rating);
        feedback.setRating3(rating);
        feedback.setComments(comments);
        feedback.setSubmittedAt(java.time.LocalDate.now());
        employeeFeedbackRepository.save(feedback);

        // Update PerformanceReview status to Completed (Only for final submission)
        PerformanceReview review = performanceReviewRepository.findAll().stream()
            .filter(pr -> pr.getEmployee() != null && pr.getEmployee().getId().equals(employee.getId()))
            .findFirst()
            .orElse(null);
        
        if (review != null) {
            review.setStatus("Completed");
            review.setSelfRating(rating); // Self review rating
            review.setFinalRating(rating);
            review.setReviewDate(java.time.LocalDate.now());
            performanceReviewRepository.save(review);
        }

        redirectAttributes.addFlashAttribute("successMessage", "Your performance feedback was submitted successfully!");
        return "redirect:/employee/performance/feedback";
    }
}
