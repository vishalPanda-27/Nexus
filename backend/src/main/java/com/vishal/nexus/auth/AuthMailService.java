package com.vishal.nexus.auth;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class AuthMailService {
    private final JavaMailSender mail;
    private final AuthProperties props;
    public AuthMailService(JavaMailSender mail, AuthProperties props) { this.mail = mail; this.props = props; }
    public void verification(String email, String token) {
        var message = new SimpleMailMessage();
        message.setFrom(props.mailFrom()); message.setTo(email);
        message.setSubject("Verify your NEXUS account");
        message.setText("Verify your email to sign in to NEXUS:\n" + props.appOrigin().replaceAll("/$", "")
            + "/verify-email?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8)
            + "\nThis link expires in " + props.verificationMinutes() + " minutes. If you did not request this, ignore this email.");
        mail.send(message);
    }
}
