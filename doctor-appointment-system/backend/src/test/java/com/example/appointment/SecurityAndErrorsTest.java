package com.example.appointment;

import com.example.appointment.entity.PendingRegistration;
import com.example.appointment.repository.PendingRegistrationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndErrorsTest {

    @Autowired MockMvc mvc;

    @Autowired PendingRegistrationRepository pendingRegistrationRepository;

    @MockBean JavaMailSender mailSender;

    @Test
    void protectedEndpointWithoutTokenReturnsJson401() throws Exception {
        mvc.perform(get("/api/patient/appointments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void doctorSearchIsPublic() throws Exception {
        mvc.perform(get("/api/doctors").param("specialty", "card"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void registerValidationErrorsAreListedPerField() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void patientTokenCannotUseAdminEndpoints() throws Exception {
        String email = "pat.test@test.com";
        String otp = startRegistration("Pat Test", email, "Password1");
        MvcResult res = mvc.perform(post("/api/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String json = res.getResponse().getContentAsString();
        String token = json.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
        assertTrue(token.length() > 20, "expected a JWT in the register response");

        mvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        String email = "dup@test.com";
        String otp = startRegistration("Dup", email, "Password1");
        mvc.perform(post("/api/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dup\",\"email\":\"" + email + "\",\"password\":\"Password1\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void registrationRequiresCorrectEmailCode() throws Exception {
        String email = "otp.test@test.com";
        String otp = startRegistration("Otp Test", email, "Password1");
        String incorrectOtp = (otp.charAt(0) == '0' ? "1" : "0") + otp.substring(1);

        mvc.perform(post("/api/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + incorrectOtp + "\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void registrationOtpIsInvalidatedAfterFiveIncorrectAttempts() throws Exception {
        String email = "otp.lockout@test.com";
        String otp = startRegistration("Otp Lockout", email, "Password1");
        String incorrectOtp = (otp.charAt(0) == '0' ? "1" : "0") + otp.substring(1);

        for (int attempt = 0; attempt < 5; attempt++) {
            mvc.perform(post("/api/auth/register/verify-otp")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"" + email + "\",\"otp\":\"" + incorrectOtp + "\"}"))
                    .andExpect(status().isBadRequest());
        }

        mvc.perform(post("/api/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void expiredRegistrationOtpCannotCreateAnAccount() throws Exception {
        String email = "otp.expired@test.com";
        String otp = startRegistration("Otp Expired", email, "Password1");
        PendingRegistration pending = pendingRegistrationRepository.findById(email).orElseThrow();
        pending.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        pendingRegistrationRepository.saveAndFlush(pending);

        mvc.perform(post("/api/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The verification code has expired. Please sign up again."));
    }

    @Test
    void registrationOtpResendIsRateLimited() throws Exception {
        String email = "otp.resend@test.com";
        startRegistration("Otp Resend", email, "Password1");

        mvc.perform(post("/api/auth/register/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Please wait before requesting another verification code."));
    }

    @Test
    void passwordCanBeResetWithEmailCode() throws Exception {
        String email = "password.reset@test.com";
        String registrationOtp = startRegistration("Password Reset", email, "OldPassword1");
        mvc.perform(post("/api/auth/register/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + registrationOtp + "\"}"))
                .andExpect(status().isCreated());

        clearInvocations(mailSender);
        String requestBody = "{\"email\":\"" + email + "\"}";
        mvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value(
                        "If an account exists for this email, a password reset code has been sent."));

        mvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isAccepted());

        var message = forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        Matcher matcher = Pattern.compile("\\b(\\d{6})\\b").matcher(message.getValue().getText());
        assertTrue(matcher.find(), "expected a six-digit reset code in the email body");
        String otp = matcher.group(1);
        String incorrectOtp = (otp.charAt(0) == '0' ? '1' : '0') + otp.substring(1);

        mvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + incorrectOtp
                                + "\",\"newPassword\":\"NewPassword2\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + otp
                                + "\",\"newPassword\":\"NewPassword2\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"OldPassword1\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"NewPassword2\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void forgottenPasswordRequestDoesNotRevealUnknownEmail() throws Exception {
        mvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"unknown.reset@test.com\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value(
                        "If an account exists for this email, a password reset code has been sent."));

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    private String startRegistration(String name, String email, String password) throws Exception {
        String body = "{\"name\":\"" + name + "\",\"email\":\"" + email
                + "\",\"password\":\"" + password + "\"}";
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.email").value(email));

        var message = forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        Matcher matcher = Pattern.compile("\\b(\\d{6})\\b").matcher(message.getValue().getText());
        assertTrue(matcher.find(), "expected a six-digit OTP in the email body");
        return matcher.group(1);
    }
}
