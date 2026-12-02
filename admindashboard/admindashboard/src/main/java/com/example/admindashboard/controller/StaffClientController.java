package com.example.admindashboard.controller;
import java.util.stream.Collectors;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


import com.example.admindashboard.model.*;
import com.example.admindashboard.repository.*;
import com.example.admindashboard.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.*;

@Controller
public class StaffClientController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserService userService;

    @Autowired
    private CompanyDetailsRepository companyDetailsRepository;

    @Autowired
    private EmployeeProfileRepository employeeProfileRepository;

@GetMapping("/admin/add-employee")
    public String showAddEmployeeForm(Model model) {
        model.addAttribute("user", new User());
        return "add-employee";
    }

    @PreAuthorize("hasAuthority('employee_create')")
    @PostMapping("/admin/add-employee-submit")
    public String addEmployee(
            @ModelAttribute User user,
            @ModelAttribute EmployeeProfile employeeProfile,
            Model model) {
        String rawUsername = user.getUsername() != null ? user.getUsername().trim() : "";

        String employeeId = rawUsername.toUpperCase();

        if (!(employeeId.startsWith("EMP") || employeeId.startsWith("INT") || employeeId.startsWith("ADM") || employeeId.startsWith("SADM"))) {

            model.addAttribute(
                "errorMessage",
                "Invalid ID Format! IDs must start with EMP, INT, ADM, or SADM."
            );

            return "add-employee";
        }

        if (userRepository.existsByUsername(employeeId)) {
            model.addAttribute("errorMessage", "Employee / Intern ID'" + rawUsername + "' already exists. Please use a different ID.");
            return "add-employee";
        }
        String email = user.getEmail();
        if (email != null &&
        	    !email.matches(
        	    "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
	        	 model.addAttribute(
	        		        "errorMessage",
	        		        "Invalid email format");
	
	        		    return "add-employee";
        }
        user.setUsername(rawUsername.toUpperCase());
        user.setPassword(passwordEncoder.encode("welcome123"));

        Role userRole;
        if (employeeId.startsWith("SADM") || employeeId.startsWith("ADM")) {
            userRole = roleRepository.findByRoleName("SUPER_ADMIN")
                    .orElseGet(() -> {
                        Role role = new Role();
                        role.setRoleName("SUPER_ADMIN");
                        role.setDescription("Super Administrator");
                        return roleRepository.save(role);
                    });
        } else {
            userRole = roleRepository.findByRoleName("EMPLOYEE")
                    .orElseThrow(() -> new RuntimeException("EMPLOYEE role not found"));
        }

        user.setRole(userRole);
        /*****************************************
         * EMPLOYEE PROFILE INITIALIZATION
         *****************************************/
        employeeProfile.setUser(user);

        if (employeeId.startsWith("INT")) {
            employeeProfile.setDesignation("Intern");
            employeeProfile.setCategory("Intern");
        }

        user.setEmployeeProfile(employeeProfile);

        userRepository.save(user);
        return "redirect:/admin/reports?type=employee";
    }

    // FIXED LOCK: Approvals are strictly for leadership roles via permissions
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN','ROLE_ADMIN','ROLE_HR_ADMIN','ROLE_HR_EXECUTIVE','ROLE_HR_MANAGER')")
    
@GetMapping("/admin/add-client")
    public String showAddClientPage() { return "add-new-client"; }

    @PreAuthorize("hasAuthority('settings_manage_company')")
    @PostMapping("/admin/save-client")
    public String saveClient(@ModelAttribute Client client, RedirectAttributes redirectAttributes) {

        // 1. Create the Authentication User Account FIRST
        User clientUser = new User();
        clientUser.setUsername(client.getClientId());
        clientUser.setFullName(client.getContactPerson() + " (" + client.getCompanyName() + ")");

        // Fixed: Matches the success message password exactly
        clientUser.setPassword("{noop}client123");

        Role clientRole = roleRepository.findByRoleName("CLIENT").orElse(null);
        clientUser.setRole(clientRole);

        // 2. Link the entities together (Bidirectional Mapping)
        client.setUser(clientUser);
        clientUser.setClientProfile(client);

        // 3. Save to database. Saving the User will cascade and save the Client properly linked!
        userRepository.save(clientUser);
        clientRepository.save(client); // Ensures the Client table gets the foreign key updated

        redirectAttributes.addFlashAttribute("successMessage",
                "Client " + client.getCompanyName() + " successfully onboarded! Login ID: " + client.getClientId() + " | Temp Password: client123");

        return "redirect:/admin/dashboard";
    }

    @PreAuthorize("hasAuthority('settings_manage_company')")
    @GetMapping("/admin/manage-clients")
    public String showManageClientsPage() { return "admin-manage-clients"; }

    @PreAuthorize("hasAuthority('settings_manage_company')")
    @GetMapping("/api/admin/clients")
    @ResponseBody
    public ResponseEntity<List<Client>> getAllClients() {
        return ResponseEntity.ok(clientRepository.findAll());
    }

    @PreAuthorize("hasAuthority('settings_manage_company')")
    @DeleteMapping("/api/admin/clients/{id}")
    @ResponseBody
    public ResponseEntity<?> deleteClient(@PathVariable Long id) {
        Optional<Client> clientOpt = clientRepository.findById(id);

        if (clientOpt.isPresent()) {
            Client client = clientOpt.get();
            User associatedUser = client.getUser(); // Get the dynamically linked user

            // Delete the client profile first
            clientRepository.delete(client);

            // Delete the login credentials so they can't log in anymore
            if (associatedUser != null) {
                userRepository.delete(associatedUser);
            }

            return ResponseEntity.ok("Client profile and login credentials deleted successfully.");
        }
        return ResponseEntity.notFound().build();
    }

    @PreAuthorize("hasAuthority('settings_manage_company')")
    @PostMapping("/api/admin/clients/update")
    @ResponseBody
    public ResponseEntity<?> updateClient(@ModelAttribute Client updatedClient) {
        Optional<Client> existingOpt = clientRepository.findById(updatedClient.getId());

        if (existingOpt.isPresent()) {
            Client existing = existingOpt.get();
            existing.setCompanyName(updatedClient.getCompanyName());
            existing.setDomain(updatedClient.getDomain());
            existing.setAccountStatus(updatedClient.getAccountStatus());
            existing.setContactPerson(updatedClient.getContactPerson());
            existing.setOfficialEmail(updatedClient.getOfficialEmail());
            existing.setPhoneNumber(updatedClient.getPhoneNumber());
            existing.setAssignedTeam(updatedClient.getAssignedTeam());
            existing.setTeamLead(updatedClient.getTeamLead());
            existing.setAssignedEmployee(updatedClient.getAssignedEmployee());
            existing.setBillingAddress(updatedClient.getBillingAddress());
            existing.setCity(updatedClient.getCity());
            existing.setCountry(updatedClient.getCountry());

            // Sync changes with the User table
            User associatedUser = existing.getUser();
            if (associatedUser != null) {
                associatedUser.setFullName(existing.getContactPerson() + " (" + existing.getCompanyName() + ")");
                userRepository.save(associatedUser);
            }

            clientRepository.save(existing);
            return ResponseEntity.ok("Client updated successfully.");
        }
        return ResponseEntity.notFound().build();
    }

    // LOCK: Employee Directory requires 'employee_view'
    @PreAuthorize("hasAuthority('employee_view')")
    @GetMapping("/admin/staff")
    public String showStaffDirectory(Model model, @RequestParam(required = false) String keyword) {
        List<User> staffList = userRepository.findAll().stream()
                // FIXED: Show ALL internal staff by excluding only Clients and the Super Admin
                .filter(u -> u.getRole() != null &&
                        !"CLIENT".equalsIgnoreCase(u.getRole().getRoleName()) &&
                        !"SUPER_ADMIN".equalsIgnoreCase(u.getRole().getRoleName()))
                .filter(u -> keyword == null || keyword.isEmpty() || (u.getFullName() != null && u.getFullName().toLowerCase().contains(keyword.toLowerCase())))
                .sorted(Comparator.comparing(User::getUsername, Comparator.nullsLast(String::compareToIgnoreCase)))
                .collect(Collectors.toList());

        model.addAttribute("staffList", staffList);
        model.addAttribute("keyword", keyword);
        return "admin-staff";
    }

    // LOCK: Editing an employee record requires 'employee_edit'
    @PreAuthorize("hasAuthority('employee_edit')")
    @GetMapping("/admin/staff/edit/{id}")
    public String showEditEmployeeForm(@PathVariable("id") Long id, Model model) {
        User employee = userService.findById(id);
        model.addAttribute("employee", employee);
        return "admin/edit-employee";
    }

    @PreAuthorize("hasAuthority('employee_edit')")
    @PostMapping("/admin/staff/edit/{id}")
    public String updateEmployee(@PathVariable("id") Long id, @ModelAttribute("employee") User updatedEmployee, RedirectAttributes redirectAttributes) {
        userService.updateEmployeeProfessionalDetails(id, updatedEmployee);
        redirectAttributes.addFlashAttribute("successMessage", "Employee Details Updated Successfully!");
        return "redirect:/admin/staff";
    }

    // FIXED LOCK: Helpdesk requires Asset or IT Permissions
    @PreAuthorize("hasAnyAuthority('asset_assign', 'asset_view', 'settings_manage_roles')")
    
@GetMapping("/admin/manage-roles")
    public String showManageRolesPage(Model model, @RequestParam(required = false) String search) {

        // 1. Fetch all roles, but strictly filter out external and legacy roles
        List<Role> allRoles = roleRepository.findAll().stream()
                .filter(role -> !"CLIENT".equalsIgnoreCase(role.getRoleName()) &&
                        !"ADMIN".equalsIgnoreCase(role.getRoleName()))
                .collect(Collectors.toList());

        // 2. Fetch users (with optional search filter)
        List<User> usersList;
        if (search != null && !search.trim().isEmpty()) {
            usersList = userRepository.searchByKeyword(search.trim());
        } else {
            usersList = userRepository.findAll();
        }

        // FIXED: Security Filters
        // 1. Hide ADM001 to prevent the SuperAdmin from locking themselves out.
        // 2. Hide CLIENT accounts so external users cannot be given internal admin roles.
        usersList = usersList.stream()
                .filter(user -> !"ADM001".equalsIgnoreCase(user.getUsername()))
                .filter(user -> user.getRole() == null || !"CLIENT".equalsIgnoreCase(user.getRole().getRoleName()))
                .collect(Collectors.toList());

        // Sort users alphabetically for a cleaner UI
        usersList.sort(Comparator.comparing(User::getUsername, Comparator.nullsLast(String::compareToIgnoreCase)));

        model.addAttribute("usersList", usersList);
        model.addAttribute("allRoles", allRoles);
        model.addAttribute("currentSearch", search);

        return "admin-manage-roles";
    }

    @PostMapping("/admin/update-role")
    public String updateUserRole(@RequestParam("userId") Long userId,
                                 @RequestParam("roleId") Long roleId,
                                 @RequestParam(value = "designation", required = false) String designation,
                                 RedirectAttributes redirectAttributes) {

        User user = userRepository.findById(userId).orElse(null);
        Role newRole = roleRepository.findById(roleId).orElse(null);

        if (user != null && newRole != null) {
            // 1. Update the System Role
            user.setRole(newRole);

            // 2. Update Designation if the admin selected one from the new dropdown
            if (user.getEmployeeProfile() != null && designation != null && !designation.trim().isEmpty()) {
                user.getEmployeeProfile().setDesignation(designation);
            }

            userRepository.save(user);
            redirectAttributes.addFlashAttribute("successMessage", "Security clearance and designation updated for " + user.getFullName());
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating clearance. User or Role not found.");
        }

        return "redirect:/admin/manage-roles";
    }


    @GetMapping("/admin/profile")
    public String viewAdminProfile(Principal principal, Model model) {
        String username = principal.getName();
        User currentUser = userService.findByUsername(username);

        model.addAttribute("user", currentUser);
        return "admin-profile";
    }

    @PostMapping("/admin/profile/update")
    public String updateAdminProfile(
            // Contact & Emergency
            @RequestParam("fullName") String fullName,
            @RequestParam("mobileNumber") String mobileNumber,
            @RequestParam(value = "altMobile", required = false) String altMobile,
            @RequestParam(value = "personalEmail", required = false) String personalEmail,
            @RequestParam("permanentAddress") String permanentAddress,
            @RequestParam(value = "workingAddress", required = false) String workingAddress,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "country", required = false) String country,
            @RequestParam("emergencyContactName") String emergencyContactName,
            @RequestParam(value = "relationWithEmployee", required = false) String relationWithEmployee,
            @RequestParam("emergencyPhone") String emergencyPhone,

            // Newly Editable: Identity & Compliance
            @RequestParam(value = "dob", required = false) @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd") java.time.LocalDate dob,
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "panNo", required = false) String panNo,
            @RequestParam(value = "aadharNo", required = false) String aadharNo,

            // Newly Editable: Education
            @RequestParam(value = "qual1Title", required = false) String qual1Title,
            @RequestParam(value = "qual1Inst", required = false) String qual1Inst,
            @RequestParam(value = "qual1Year", required = false) String qual1Year,
            @RequestParam(value = "qual2Title", required = false) String qual2Title,
            @RequestParam(value = "qual2Inst", required = false) String qual2Inst,
            @RequestParam(value = "qual2Year", required = false) String qual2Year,

            Principal principal,
            RedirectAttributes redirectAttributes) {

        String username = principal.getName();
        User existingUser = userService.findByUsername(username);

        existingUser.setFullName(fullName);

        EmployeeProfile profile = existingUser.getEmployeeProfile();
        if (profile == null) {
            profile = new EmployeeProfile();
            profile.setUser(existingUser);
        }

        // Map Contact Data
        profile.setMobileNumber(mobileNumber);
        profile.setAltMobile(altMobile);
        profile.setPersonalEmail(personalEmail);
        profile.setPermanentAddress(permanentAddress);
        profile.setWorkingAddress(workingAddress);
        profile.setCity(city);
        profile.setCountry(country);

        // Map Emergency Data
        profile.setEmergencyContactName(emergencyContactName);
        profile.setRelationWithEmployee(relationWithEmployee);
        profile.setEmergencyPhone(emergencyPhone);

        // Map Identity Data
        profile.setDob(dob);
        profile.setGender(gender);
        profile.setPanNo(panNo);
        profile.setAadharNo(aadharNo);

        // Map Education Data
        profile.setQual1Title(qual1Title);
        profile.setQual1Inst(qual1Inst);
        profile.setQual1Year(qual1Year);
        profile.setQual2Title(qual2Title);
        profile.setQual2Inst(qual2Inst);
        profile.setQual2Year(qual2Year);

        existingUser.setEmployeeProfile(profile);
        userRepository.save(existingUser);

        redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully.");
        return "redirect:/admin/profile";
    }

    
}
