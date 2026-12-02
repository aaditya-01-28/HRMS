package com.example.admindashboard.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


import com.example.admindashboard.model.*;
import com.example.admindashboard.repository.*;
import com.example.admindashboard.service.EmailService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.*;

@Controller
public class EmployeeProfileController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeProfileRepository employeeProfileRepository;

    @Autowired
    private CompanyDetailsRepository companyDetailsRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private com.example.admindashboard.service.UserService userService;

@GetMapping("/employee/profile")
    public String viewProfile(Model model, Principal principal) {

        String username = principal.getName();

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        
        if (user.getEmployeeProfile() == null) {
            user.setEmployeeProfile(new EmployeeProfile());
        }

        model.addAttribute("user", user);
        model.addAttribute("employeeProfile", user.getEmployeeProfile());

        return "employee-profile";
    }

    @GetMapping("/my-profile")
    public String showProfilePage() { return "my-profile"; }

    @GetMapping("/employee/full-profile")
    public String showFullProfile(Model model, Principal principal) {
        String username = principal.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getEmployeeProfile() == null) {
            user.setEmployeeProfile(new EmployeeProfile());
        }
        model.addAttribute("user", user);
        return "full-profile";
    }

    @PostMapping("/employee/profile/save-detailed")
    public String saveDetailedProfile(
             @ModelAttribute EmployeeProfile formProfile,
            @RequestParam(value = "mobileNumber", required = false) String mobileNumber,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "country", required = false) String country,
            @RequestParam(value = "experience", required = false) String experience,
            @RequestParam(value = "joiningDate", required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate joiningDate,
            @RequestParam(value = "returnUrl", defaultValue = "/employee/profile") String returnUrl,
            @RequestParam(value = "presentAddressImage", required = false) org.springframework.web.multipart.MultipartFile presentAddressImage,
            @RequestParam(value = "aadharProof", required = false) org.springframework.web.multipart.MultipartFile aadharProof,
            @RequestParam(value = "panProof", required = false) org.springframework.web.multipart.MultipartFile panProof,
            @RequestParam(value = "photoFile", required = false) org.springframework.web.multipart.MultipartFile photoFile,
            @RequestParam(value = "resumeFile", required = false) org.springframework.web.multipart.MultipartFile resumeFile,
            @RequestParam(value = "eduFile", required = false) org.springframework.web.multipart.MultipartFile eduFile,
            @RequestParam(value = "expFile", required = false) org.springframework.web.multipart.MultipartFile expFile,
            @RequestParam(value = "offerFile", required = false) org.springframework.web.multipart.MultipartFile offerFile,
            Principal principal,
            RedirectAttributes redirectAttributes, Model model) {

        String username = principal.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        

        EmployeeProfile existingProfile = user.getEmployeeProfile();
        if (existingProfile == null) {
            existingProfile = new EmployeeProfile();
            existingProfile.setUser(user);
        }

        if (mobileNumber != null && !mobileNumber.trim().isEmpty()) {
            String cleanMobile = mobileNumber.trim();
            if (!cleanMobile.matches("^[6-9]\\d{9}$")) {
                redirectAttributes.addFlashAttribute("errorMessage", "Invalid mobile number. Please enter a valid 10-digit mobile number.");
                return "redirect:" + returnUrl;
            }
            existingProfile.setMobileNumber(cleanMobile);
        }
        if (city != null) existingProfile.setCity(city.trim());
        if (country != null) existingProfile.setCountry(country.trim());
        if (experience != null) existingProfile.setExperience(experience.trim());
        if (joiningDate != null) existingProfile.setJoiningDate(joiningDate);

        existingProfile.setDob(formProfile.getDob());
        existingProfile.setGender(formProfile.getGender());
        existingProfile.setPersonalEmail(formProfile.getPersonalEmail());
        existingProfile.setAadharNo(formProfile.getAadharNo());
        existingProfile.setPanNo(formProfile.getPanNo());
        existingProfile.setPermanentAddress(formProfile.getPermanentAddress());
        existingProfile.setWorkingAddress(formProfile.getWorkingAddress());

        existingProfile.setQual1Title(formProfile.getQual1Title());
        existingProfile.setQual1Inst(formProfile.getQual1Inst());
        existingProfile.setQual1Year(formProfile.getQual1Year());
        existingProfile.setQual2Title(formProfile.getQual2Title());
        existingProfile.setQual2Inst(formProfile.getQual2Inst());
        existingProfile.setQual2Year(formProfile.getQual2Year());

        existingProfile.setEmergencyContactName(formProfile.getEmergencyContactName());
        existingProfile.setRelationWithEmployee(formProfile.getRelationWithEmployee());
        existingProfile.setEmergencyPhone(formProfile.getEmergencyPhone());
        existingProfile.setAltMobile(formProfile.getAltMobile());

     // Bank Details
        existingProfile.setBankAccountHolder(formProfile.getBankAccountHolder());
        existingProfile.setBankAccountNumber(formProfile.getBankAccountNumber());
        existingProfile.setBankIfscCode(formProfile.getBankIfscCode());
        existingProfile.setBankName(formProfile.getBankName());
        existingProfile.setBankBranch(formProfile.getBankBranch());
        existingProfile.setBankAccountType(formProfile.getBankAccountType());


        // NEW PROFILE FIELDS

        existingProfile.setSpouseName(formProfile.getSpouseName());
        existingProfile.setFatherName(formProfile.getFatherName());
        existingProfile.setMotherName(formProfile.getMotherName());
        existingProfile.setSalaryDate(formProfile.getSalaryDate());
        existingProfile.setProbationPeriod(formProfile.getProbationPeriod());
        existingProfile.setMaritalStatus(formProfile.getMaritalStatus());
        existingProfile.setNotes(formProfile.getNotes());

        existingProfile.setCompanyName(formProfile.getCompanyName());
        existingProfile.setVerticalHead(formProfile.getVerticalHead());
        existingProfile.setSeatingLocation(formProfile.getSeatingLocation());
        existingProfile.setAssignedHrL2(formProfile.getAssignedHrL2());
        existingProfile.setAssignedHrL3(formProfile.getAssignedHrL3());
        existingProfile.setPreviousExperience(formProfile.getPreviousExperience());

        existingProfile.setBranch(formProfile.getBranch());
        existingProfile.setDesignation(formProfile.getDesignation());
        existingProfile.setSalaryStructure(formProfile.getSalaryStructure());
        existingProfile.setLeavePolicy(formProfile.getLeavePolicy());
        existingProfile.setAttendanceStructure(formProfile.getAttendanceStructure());
        existingProfile.setTimesheetPolicy(formProfile.getTimesheetPolicy());
        existingProfile.setDepartment(formProfile.getDepartment());
        existingProfile.setTaPolicy(formProfile.getTaPolicy());
        existingProfile.setCategory(formProfile.getCategory());

        existingProfile.setPfNumber(formProfile.getPfNumber());
        existingProfile.setPassportNumber(formProfile.getPassportNumber());
        existingProfile.setEsiNumber(formProfile.getEsiNumber());
        existingProfile.setUanNumber(formProfile.getUanNumber());

        existingProfile.setBloodGroup(formProfile.getBloodGroup());
        existingProfile.setCasteCategory(formProfile.getCasteCategory());
        existingProfile.setQualification(formProfile.getQualification());
        existingProfile.setCloseFriendName(formProfile.getCloseFriendName());
        existingProfile.setDrivingLicenseNo(formProfile.getDrivingLicenseNo());
        existingProfile.setNationality(formProfile.getNationality());
        
     // Present Address
        existingProfile.setPresentResidentialName(formProfile.getPresentResidentialName());
        existingProfile.setPresentStreet(formProfile.getPresentStreet());
        existingProfile.setPresentArea(formProfile.getPresentArea());
        existingProfile.setPresentCity(formProfile.getPresentCity());
        existingProfile.setPresentState(formProfile.getPresentState());
        existingProfile.setPresentPincode(formProfile.getPresentPincode());

        // Permanent Address
        existingProfile.setPermanentResidentialName(formProfile.getPermanentResidentialName());
        existingProfile.setPermanentStreet(formProfile.getPermanentStreet());
        existingProfile.setPermanentArea(formProfile.getPermanentArea());
        existingProfile.setPermanentCity(formProfile.getPermanentCity());
        existingProfile.setPermanentState(formProfile.getPermanentState());
        existingProfile.setPermanentPincode(formProfile.getPermanentPincode());

        // Emails
        existingProfile.setOfficialEmail(formProfile.getOfficialEmail());
        existingProfile.setAlternateEmail(formProfile.getAlternateEmail());

        // EXTRA FIELDS & DATA MAPPINGS
        existingProfile.setPhysicallyChallenged(formProfile.getPhysicallyChallenged());
        existingProfile.setReportingManager(formProfile.getReportingManager());
        existingProfile.setProjectManager(formProfile.getProjectManager());
        existingProfile.setBuHrContact(formProfile.getBuHrContact());
        existingProfile.setProjectName(formProfile.getProjectName());
        existingProfile.setProjectCode(formProfile.getProjectCode());
        existingProfile.setTeamGroup(formProfile.getTeamGroup());
        existingProfile.setCustomerName(formProfile.getCustomerName());
        existingProfile.setVerticalName(formProfile.getVerticalName());
        existingProfile.setDomainIndustry(formProfile.getDomainIndustry());
        existingProfile.setWorkLocation(formProfile.getWorkLocation());
        existingProfile.setDeliveryAddressType(formProfile.getDeliveryAddressType());
        existingProfile.setDeliveryAddress(formProfile.getDeliveryAddress());
        existingProfile.setDeliveryPincode(formProfile.getDeliveryPincode());
        existingProfile.setEmergencyContactName(formProfile.getEmergencyContactName());
        existingProfile.setRelationWithEmployee(formProfile.getRelationWithEmployee());

        // Newly added fields
        existingProfile.setReportingManagerL2(formProfile.getReportingManagerL2());
        existingProfile.setSeniorManagerL3(formProfile.getSeniorManagerL3());
        existingProfile.setCapabilityCenter(formProfile.getCapabilityCenter());
        existingProfile.setPresentCountry(formProfile.getPresentCountry());
        existingProfile.setPermanentCountry(formProfile.getPermanentCountry());
        existingProfile.setRoleName(formProfile.getRoleName());

        // FILE UPLOADS PROCESSING
        String uploadsDir = "uploads/docs/";
        java.io.File dir = new java.io.File(uploadsDir);
        if (!dir.exists()) dir.mkdirs();

        try {
            if (photoFile != null && !photoFile.isEmpty()) {
                String originalName = photoFile.getOriginalFilename();
                String ext = originalName.substring(originalName.lastIndexOf("."));
                String filename = java.util.UUID.randomUUID().toString() + ext;
                java.nio.file.Path path = java.nio.file.Paths.get(uploadsDir + filename);
                java.nio.file.Files.copy(photoFile.getInputStream(), path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                existingProfile.setPhotoDocPath("/uploads/docs/" + filename);
            }
            if (resumeFile != null && !resumeFile.isEmpty()) {
                String originalName = resumeFile.getOriginalFilename();
                String ext = originalName.substring(originalName.lastIndexOf("."));
                String filename = java.util.UUID.randomUUID().toString() + ext;
                java.nio.file.Path path = java.nio.file.Paths.get(uploadsDir + filename);
                java.nio.file.Files.copy(resumeFile.getInputStream(), path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                existingProfile.setResumeDocPath("/uploads/docs/" + filename);
            }
            if (aadharProof != null && !aadharProof.isEmpty()) {
                String originalName = aadharProof.getOriginalFilename();
                String ext = originalName.substring(originalName.lastIndexOf("."));
                String filename = java.util.UUID.randomUUID().toString() + ext;
                java.nio.file.Path path = java.nio.file.Paths.get(uploadsDir + filename);
                java.nio.file.Files.copy(aadharProof.getInputStream(), path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                existingProfile.setAadhaarDocPath("/uploads/docs/" + filename);
            }
            if (panProof != null && !panProof.isEmpty()) {
                String originalName = panProof.getOriginalFilename();
                String ext = originalName.substring(originalName.lastIndexOf("."));
                String filename = java.util.UUID.randomUUID().toString() + ext;
                java.nio.file.Path path = java.nio.file.Paths.get(uploadsDir + filename);
                java.nio.file.Files.copy(panProof.getInputStream(), path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                existingProfile.setPanDocPath("/uploads/docs/" + filename);
            }
            if (eduFile != null && !eduFile.isEmpty()) {
                String originalName = eduFile.getOriginalFilename();
                String ext = originalName.substring(originalName.lastIndexOf("."));
                String filename = java.util.UUID.randomUUID().toString() + ext;
                java.nio.file.Path path = java.nio.file.Paths.get(uploadsDir + filename);
                java.nio.file.Files.copy(eduFile.getInputStream(), path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                existingProfile.setEducationalDocPath("/uploads/docs/" + filename);
            }
            if (expFile != null && !expFile.isEmpty()) {
                String originalName = expFile.getOriginalFilename();
                String ext = originalName.substring(originalName.lastIndexOf("."));
                String filename = java.util.UUID.randomUUID().toString() + ext;
                java.nio.file.Path path = java.nio.file.Paths.get(uploadsDir + filename);
                java.nio.file.Files.copy(expFile.getInputStream(), path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                existingProfile.setExperienceDocPath("/uploads/docs/" + filename);
            }
            if (offerFile != null && !offerFile.isEmpty()) {
                String originalName = offerFile.getOriginalFilename();
                String ext = originalName.substring(originalName.lastIndexOf("."));
                String filename = java.util.UUID.randomUUID().toString() + ext;
                java.nio.file.Path path = java.nio.file.Paths.get(uploadsDir + filename);
                java.nio.file.Files.copy(offerFile.getInputStream(), path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                existingProfile.setOfferDocPath("/uploads/docs/" + filename);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        user.setEmployeeProfile(existingProfile);
        userRepository.save(user);

        redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully!");
        String safeReturnUrl = "/employee/profile";
        if (returnUrl != null && returnUrl.startsWith("/") && !returnUrl.startsWith("//") && !returnUrl.contains(":")) {
            safeReturnUrl = returnUrl;
        }
        return "redirect:" + safeReturnUrl;
    }

    @GetMapping("/employee/profile/edit")
    public String showEditMyProfileForm(Principal principal, Model model) {
        User currentEmployee = userService.findByUsername(principal.getName());
        if (currentEmployee.getEmployeeProfile() == null) {
            EmployeeProfile newProfile = new EmployeeProfile();
            newProfile.setUser(currentEmployee);
            currentEmployee.setEmployeeProfile(newProfile);
        }
        model.addAttribute("employee", currentEmployee);
        return "edit-my-profile";
    }

    @PostMapping("/employee/profile/edit")
    public String updateMyProfile(@ModelAttribute("employee") User updatedEmployee,
                                  Principal principal,
                                  RedirectAttributes redirectAttributes) {

        userService.updateEmployeePersonalDetails(principal.getName(), updatedEmployee);
        redirectAttributes.addFlashAttribute("successMessage", "Your personal details have been updated successfully!");
        return "redirect:/employee/profile";
    }

    // --- VARIOUS EMPLOYEE PAGES ---

    
    @GetMapping("/email-signature")
    public String showEmailSignaturePage(Model model, Principal principal) {
        String username = principal != null ? principal.getName() : "";
        User currentUser = userRepository.findByUsername(username).orElse(new User());
        model.addAttribute("user", currentUser);

        CompanyDetails companyDetails = companyDetailsRepository.findAll().stream().findFirst().orElse(null);
        if (companyDetails == null) {
            companyDetails = new CompanyDetails();
            companyDetails.setCompanyName("Textora Technology Pvt. Ltd.");
            companyDetails.setWebsite("https://textorasms.com/");
            companyDetails.setTelephone("+91 80 1234 5678");
            companyDetails.setAddressLine1("5a, 1A Cross Rd");
            companyDetails.setAddressLine2("Dollar Scheme Colony, 1st Stage, BTM 1st Stage");
            companyDetails.setCity("Bengaluru");
            companyDetails.setState("Karnataka");
            companyDetails.setPincode("560068");
            companyDetails.setAuthorizedSignatory("Vikrant Sharma");
            companyDetails.setDirectorName("Vikrant Sharma");
        }
        model.addAttribute("companyDetails", companyDetails);

        return "email-signature";
    }


    @GetMapping("/password-reset")
    public String showPasswordResetPage(jakarta.servlet.http.HttpServletRequest request, org.springframework.ui.Model model) {
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isEmpty()) {
            model.addAttribute("backUrl", referer);
        } else {
            model.addAttribute("backUrl", "/default-redirect");
        }
        return "password-reset";
    }

    @GetMapping("/forgot-password")
    public String showForgotPasswordPage() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam("email") String email, RedirectAttributes redirectAttributes) {
        // Mock sending email
        redirectAttributes.addFlashAttribute("success", "A password reset link has been sent to " + email);
        return "redirect:/forgot-password";
    }

    
@GetMapping("/employee/activate-mobile")
    public String activateMobilePage(Model model, Principal principal) {
        if (principal != null) {
            userRepository.findByUsername(principal.getName()).ifPresent(u -> model.addAttribute("user", u));
        }
        return "activate-mobile";
    }

    @GetMapping("/employee/favourites")
    public String employeeFavouritesPage(Model model, Principal principal) {
        if (principal != null) {
            userRepository.findByUsername(principal.getName()).ifPresent(u -> model.addAttribute("user", u));
        }
        return "employee-favourites";
    }

    
}
