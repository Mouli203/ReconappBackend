package com.mouli.reconapp.service;

import com.mouli.reconapp.Exception.EmployeeException;
import com.mouli.reconapp.dto.EmployeeDTO;
import com.mouli.reconapp.dto.LoginRequestDTO;
import com.mouli.reconapp.dto.LoginResponseDTO;
import com.mouli.reconapp.dto.ResetPasswordDTO;
import com.mouli.reconapp.entity.Empolyee;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;


public interface EmployeeService {

    public void newUser(EmployeeDTO employeeDTO) throws EmployeeException;
    public void updateUser(EmployeeDTO employeeDTO)throws EmployeeException;
    public  void  deleteUser(String employeeId) throws EmployeeException;
    List<EmployeeDTO> getAllUsers();
    public LoginResponseDTO login(LoginRequestDTO loginRequestDTO, HttpServletResponse httpResponse);
    public void  resetPassword(ResetPasswordDTO resetPasswordDTO);
    public void sendEmail(EmployeeDTO employeeDTO);
    public void sendEmailResetPassword(ResetPasswordDTO resetPasswordDTO);
    public void sendOtp(String email);
    public void verifyOtp(String email, String otp);
    public void resetPassword(String email, String newPassword, String confirmPassword);
    public String loadUserByUsername(String email);

}
