package com.example.admindashboard.repository;

import com.example.admindashboard.model.Payslip;
import com.example.admindashboard.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    List<Payslip> findByPayMonthAndPayYear(String month, int year);
    List<Payslip> findByUserId(Long userId);
    Optional<Payslip> findByUserIdAndPayMonthAndPayYear(Long userId, String payMonth, int payYear);
    Optional<Payslip> findByUserAndPayMonthAndPayYear(User user, String payMonth, int payYear);
}
