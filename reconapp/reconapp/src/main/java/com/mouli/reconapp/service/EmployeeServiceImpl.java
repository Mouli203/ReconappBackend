package com.mouli.reconapp.service;

import com.mouli.reconapp.Exception.EmailFoundException;
import com.mouli.reconapp.Exception.EmailNotFoundException;
import com.mouli.reconapp.Exception.EmployeeException;
import com.mouli.reconapp.Exception.InvalidPasswordException;
import com.mouli.reconapp.dto.EmployeeDTO;
import com.mouli.reconapp.dto.LoginRequestDTO;
import com.mouli.reconapp.dto.LoginResponseDTO;
import com.mouli.reconapp.dto.ResetPasswordDTO;
import com.mouli.reconapp.entity.PasswordResetOtp;
import com.mouli.reconapp.entity.RefreshToken;
import com.mouli.reconapp.repository.EmployeeRepository;
import com.mouli.reconapp.repository.PasswordResetOtpRepository;
import com.mouli.reconapp.util.JwtUtil;
import com.mouli.reconapp.util.OtpUtil;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.mouli.reconapp.entity.Empolyee;

import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class EmployeeServiceImpl implements EmployeeService {

    @Autowired
    private EmployeeRepository employeeRepository;

   @Autowired
    private PasswordResetOtpRepository passwordResetOtpRepository;

   @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JavaMailSender javaMailSender;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Override
    public void resetPassword(ResetPasswordDTO resetPasswordDTO){
        Empolyee empolyee=employeeRepository.findByEmail(resetPasswordDTO.getEmail()).orElseThrow(()->new RuntimeException("User not found"));
        empolyee.setPassword(passwordEncoder.encode(resetPasswordDTO.getNewPassword()));
        employeeRepository.save(empolyee);
    }

    @Override
    @Transactional
    public void sendOtp(String email){
        Empolyee empolyee=employeeRepository.findByEmail(email).orElseThrow(()->new EmailNotFoundException("Email not found"));
         String otp= OtpUtil.generateOtp();
        PasswordResetOtp entity = new PasswordResetOtp();
        entity.setEmail(email);
        entity.setOtp(otp);
        entity.setExpiryTime(LocalDateTime.now().plusMinutes(5));
        entity.setVerified(false);

        passwordResetOtpRepository.save(entity);

        sendMail(email, otp);
    }
    @Override
    public void verifyOtp(String email, String otp) {

        PasswordResetOtp record = passwordResetOtpRepository
                .findByEmailAndOtpAndVerifiedFalse(email, otp)
                .orElseThrow(() -> new RuntimeException("Invalid OTP"));

        if (record.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP expired");
        }

        record.setVerified(true);
        passwordResetOtpRepository.save(record);
    }
    @Override
    public void resetPassword(
            String email,
            String newPassword,
            String confirmPassword) {

        if (!newPassword.equals(confirmPassword)) {
            throw new RuntimeException("Passwords do not match");
        }

        // 🔐 CHECK OTP VERIFIED
        PasswordResetOtp otp = passwordResetOtpRepository
                .findTopByEmailAndVerifiedTrueOrderByExpiryTimeDesc(email)
                .orElseThrow(() -> new RuntimeException("OTP not verified"));

        if (otp.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP expired");
        }

        Empolyee user = employeeRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setPassword(passwordEncoder.encode(newPassword));
        employeeRepository.save(user);

        // 🔥 Invalidate OTP after use
        passwordResetOtpRepository.delete(otp);
    }




    private void sendMail(String to, String otp) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(to);
        msg.setSubject("Password Reset OTP");
        msg.setText("Your OTP is: " + otp + " (valid for 5 minutes)");
        javaMailSender.send(msg);
    }
    @Override
    public String loadUserByUsername(String email){
        return employeeRepository.loadUserByUsername(email);
    }

    @Override
    public LoginResponseDTO login(LoginRequestDTO loginRequestDTO, HttpServletResponse response) {

        Empolyee employee = employeeRepository
                .findByEmail(loginRequestDTO.getEmail())
                .orElseThrow(() ->
                        new EmailNotFoundException("Email not found"));

        if (!passwordEncoder.matches(
                loginRequestDTO.getPassword(),
                employee.getPassword())) {

            throw new InvalidPasswordException("Password is wrong");
        }

// 1️⃣ Generate access token (short-lived)
        String accessToken = jwtUtil.generateToken(employee);

// 2️⃣ Create refresh token (store in DB)
        RefreshToken refreshToken = refreshTokenService.create(employee,loginRequestDTO.isRememberMe());

// 3️⃣ Decide expiry based on rememberMe
        long refreshExpirySeconds =
                loginRequestDTO.isRememberMe()
                        ? 30L * 24 * 60 * 60   // 30 days
                        : 24L * 60 * 60;      // 1 day

// 4️⃣ HttpOnly refresh-token cookie
        ResponseCookie cookie = ResponseCookie.from(
                        "refreshToken", refreshToken.getToken())
                .httpOnly(true)
                .secure(false) // 🔴 true ONLY in HTTPS (prod)
                .path("/")     // ✅ MUST be root
                .maxAge(refreshExpirySeconds)
                .sameSite("Lax")
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

// 5️⃣ Return response
        return new LoginResponseDTO(
                "Login successful",
                employee.getEmail(),
                accessToken,
                null,
                employee.getRole().name()
        );

        /*Empolyee employee = employeeRepository
                .findByEmail(loginRequestDTO.getEmail())
                .orElseThrow(() ->
                        new EmailNotFoundException("Email not found"));


        if (!passwordEncoder.matches(
                loginRequestDTO.getPassword(),
                employee.getPassword())) {

            throw new InvalidPasswordException("Password is wrong");
        }

        String accessToken = jwtUtil.generateToken(employee);
        RefreshToken refreshToken = refreshTokenService.create(employee);

        // HttpOnly cookie
        ResponseCookie cookie = ResponseCookie.from("refreshToken",
                        refreshToken.getToken())
                .httpOnly(true)
                .secure(true)
                .path("/api/auth")
                .maxAge(30 * 24 * 60 * 60)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return new LoginResponseDTO(
                "Login successful",
                employee.getEmail(),
                accessToken,
                null,
                employee.getRole().name()
        );*/
    }
    public void sendEmailResetPassword(ResetPasswordDTO resetPasswordDTO){
        try{
            {
                MimeMessage mimeMessage = javaMailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
                helper.setTo(resetPasswordDTO.getEmail());
                helper.setSubject("🎉 Password Reset Successful");

                String htmlContent =
                        """
                                <html>
                                <body style="font-family: Arial, sans-serif; background-color:#f4f6f8; padding:20px;">
                                    <div style="max-width:600px; margin:auto; background:#ffffff; padding:20px; border-radius:8px;">
                                        <p style="font-size:14px;">
                                            Your Password Reset <b>successfully completed</b>.
                                        </p>
                                        <div style="padding:15px; background:#ecf0f1; border-radius:5px;">
                                         <table style="width:100%%; border-collapse:collapse;">
                                                     <tr>
                                                         <td><b>User Email Address</b></td>
                                                         <td>%s</td>
                                                     </tr>
                                                     <tr>
                                                         <td><b> User Password</b></td>
                                                         <td>%s</td>
                                                     </tr>
                                              </table>  
                                        </div>
                                
                                        <p style="margin-top:20px;">
                                            You can now login with above User Name and User Password and start using the application.
                                        </p>
                                
                                        <p style="margin-top:30px;">
                                            Regards,<br/>
                                            <b>Recon Team</b>
                                        </p>
                                
                                        <hr/>
                                        <p style="font-size:12px; color:#7f8c8d;">
                                            This is an automated email. Please do not reply.
                                        </p>
                                    </div>
                                </body>
                                </html>
                                """.formatted(resetPasswordDTO.getEmail(),resetPasswordDTO.getNewPassword());

                helper.setText(htmlContent, true);

                javaMailSender.send(mimeMessage);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    public void sendEmail(EmployeeDTO employeeDTO) {
      try {
      MimeMessage mimeMessage = javaMailSender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
      helper.setTo(employeeDTO.getEmail());
      helper.setSubject("🎉 Registration Successful");

      String htmlContent =
              """
                      <html>
                      <body style="font-family: Arial, sans-serif; background-color:#f4f6f8; padding:20px;">
                          <div style="max-width:600px; margin:auto; background:#ffffff; padding:20px; border-radius:8px;">
                              <h2 style="color:#2c3e50;">Hello %s 👋</h2>
                              <p style="font-size:14px;">
                                  Your registration has been <b>successfully completed</b>.
                              </p>
                              <div style="padding:15px; background:#ecf0f1; border-radius:5px;">
                               <table style="width:100%%; border-collapse:collapse;">
                                           <tr>
                                               <td><b>Employee ID</b></td>
                                               <td>%s</td>
                                           </tr>
                                           <tr>
                                               <td><b>User Email Address</b></td>
                                               <td>%s</td>
                                           </tr>
                                           <tr>
                                               <td><b> User Password</b></td>
                                               <td>%s</td>
                                           </tr>
                                    </table>  
                              </div>
                      
                              <p style="margin-top:20px;">
                                  You can now login with above User Name and User Password and start using the application.
                              </p>
                      
                              <p style="margin-top:30px;">
                                  Regards,<br/>
                                  <b>Recon Team</b>
                              </p>
                      
                              <hr/>
                              <p style="font-size:12px; color:#7f8c8d;">
                                  This is an automated email. Please do not reply.
                              </p>
                          </div>
                      </body>
                      </html>
                      """.formatted(employeeDTO.getEmployeeName(),employeeDTO.getEmployeeId(),employeeDTO.getEmail(),employeeDTO.getPassword());

      helper.setText(htmlContent, true);

      javaMailSender.send(mimeMessage);
  } catch (Exception e) {
      throw new RuntimeException(e);
  }
    }
    @Override
    public void newUser(EmployeeDTO dto) {
        if (employeeRepository.existsByEmail(dto.getEmail())) {
            throw new EmailFoundException("Email already registered");
        }

        Empolyee employee = new Empolyee();
        employee.setEmployeeId(dto.getEmployeeId());
        employee.setEmployeeName(dto.getEmployeeName());
        employee.setAddress(dto.getAddress());
        employee.setEmail(dto.getEmail());
        employee.setDob(dto.getDob());
        employee.setStatus(dto.getStatus());
        employee.setContact(dto.getContact());
        employee.setPassword(dto.getPassword());
        employee.setPassword(passwordEncoder.encode(dto.getPassword()));

        employeeRepository.save(employee);
    }

    @Override
    @Transactional
    public void updateUser(EmployeeDTO dto) {

        // 1️⃣ Fetch employee (ONLY ONCE)
        Empolyee employee = employeeRepository.findByEmployeeId(dto.getEmployeeId());

        if (employee == null) {
            throw new EmployeeException("Employee not found");
        }

        // 2️⃣ EMAIL CHANGE CHECK
        String oldEmail = employee.getEmail();
        String newEmail = dto.getEmail();

        if (!oldEmail.equalsIgnoreCase(newEmail)) {
            // Email changed → check DB
            if (employeeRepository.existsByEmail(newEmail)) {
                throw new EmployeeException("Email already exists");
            }
            employee.setEmail(newEmail); // ✅ safe
        }
        // If email not changed → do nothing

        // 3️⃣ Update remaining fields
        employee.setEmployeeName(dto.getEmployeeName());
        employee.setAddress(dto.getAddress());
        employee.setDob(dto.getDob());
        employee.setContact(dto.getContact());
        employee.setStatus(dto.getStatus());

        // 4️⃣ Password update (ONLY IF PROVIDED)
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            employee.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        // 5️⃣ Save
        employeeRepository.save(employee);
    }


    @Override
    public void deleteUser(String employeeId) {

        Empolyee employee = employeeRepository
                .findByEmployeeId(employeeId);

        if (employee == null) {
            throw new EmployeeException("Employee not found");
        }

        employeeRepository.delete(employee);
    }
    @Override
    public List<EmployeeDTO> getAllUsers() {

        return employeeRepository.findAll()
                .stream()
                .map(employee -> new EmployeeDTO(
                        employee.getId(),
                        employee.getEmployeeId(),
                        employee.getEmployeeName(),
                        employee.getAddress(),
                        employee.getEmail(),
                        employee.getContact(),
                        employee.getDob(),
                        employee.getStatus(),
                        null,
                        employee.getRole()
                ))
                .collect(Collectors.toList());
    }

}
