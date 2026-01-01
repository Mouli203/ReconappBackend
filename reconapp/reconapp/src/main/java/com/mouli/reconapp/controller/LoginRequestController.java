package com.mouli.reconapp.controller;


import com.mouli.reconapp.Exception.EmailNotFoundException;
import com.mouli.reconapp.Exception.InvalidPasswordException;
import com.mouli.reconapp.dto.LoginRequestDTO;
import com.mouli.reconapp.dto.LoginResponseDTO;
import com.mouli.reconapp.dto.ResetPasswordDTO;
import com.mouli.reconapp.entity.PasswordResetOtp;
import com.mouli.reconapp.entity.RefreshToken;
import com.mouli.reconapp.repository.RefreshTokenRepository;
import com.mouli.reconapp.service.EmployeeService;
import com.mouli.reconapp.service.RefreshTokenService;
import com.mouli.reconapp.util.JwtUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "http://localhost:3000")
@RequestMapping("/api/auth")
public class LoginRequestController {
    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private RefreshTokenRepository refreshTokenRepo;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequestDTO loginRequestDTO, HttpServletResponse httpResponse) {
        try {
            LoginResponseDTO response = employeeService.login(loginRequestDTO,httpResponse);
            return ResponseEntity.ok(response);

        } catch (EmailNotFoundException ex) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body("EMAIL_NOT_FOUND");

        } catch (InvalidPasswordException ex) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("INVALID_PASSWORD");
        }
    }
    @PostMapping("/forgot-password2")
    public ResponseEntity<String> resetPassword(@RequestBody ResetPasswordDTO resetPasswordDTO){
        employeeService.resetPassword(resetPasswordDTO);
        //employeeService.sendEmailResetPassword(resetPasswordDTO);
        return ResponseEntity.ok("Password updated successfully");
    }
    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(@RequestParam String email) {
        employeeService.sendOtp(email);
        return ResponseEntity.ok("OTP sent");
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<String> verifyOtp(
            @RequestParam String email,
            @RequestParam String otp) {

        employeeService.verifyOtp(email, otp);
        return ResponseEntity.ok("OTP verified");
    }


    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(
            @RequestParam String email,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword) {

        employeeService.resetPassword(email, newPassword, confirmPassword);
        return ResponseEntity.ok("Password reset successful");
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponseDTO> refresh(
            @CookieValue(value = "refreshToken", required = false) String token) {

        // 1️⃣ No cookie → not logged in
        if (token == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // 2️⃣ Verify refresh token safely
        RefreshToken rt = refreshTokenService.verify(token);

        // 3️⃣ Invalid / expired / revoked token
        if (rt == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // 4️⃣ Generate new access token
        String newAccessToken = jwtUtil.generateToken(rt.getEmpolyee());

        // 5️⃣ Success
        return ResponseEntity.ok(
                new LoginResponseDTO(
                        "Token refreshed",
                        rt.getEmpolyee().getEmail(),
                        newAccessToken,
                        null,
                        rt.getEmpolyee().getRole().name()
                )
        );
    }



    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @CookieValue("refreshToken") String token,
            HttpServletResponse response) {

        refreshTokenRepo.findByToken(token)
                .ifPresent(rt -> refreshTokenRepo.delete(rt));

        // Clear cookie
        ResponseCookie cookie = ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(false)
                .path("/api/auth")
                .maxAge(0)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok("Logged out");
    }




}
