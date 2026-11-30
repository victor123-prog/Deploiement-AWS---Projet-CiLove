package com.cilove;
import org.slf4j.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
@Service
public class MailService {
  private static final Logger log = LoggerFactory.getLogger(MailService.class);
  private final ObjectProvider<JavaMailSender> sender;
  @Value("${app.base-url}") private String base; @Value("${app.mail.from}") private String from;
  @Value("${spring.mail.host:}") private String host; @Value("${spring.mail.username:}") private String smtpUser;
  public MailService(ObjectProvider<JavaMailSender> s){ sender=s; }
  public void sendVerification(AppUser u, String token){
    send(u.getEmail(), "Confirmez votre adresse e-mail – CILove",
      "Bonjour " + u.getFirstName() + ",\n\nPour activer votre compte CILove, confirmez votre adresse :\n" + base + "/api/auth/verify?token=" + token
      + "\n\nCe lien expire dans 24 h. Si vous n'êtes pas à l'origine de cette inscription, ignorez ce message.");
  }
  public void sendReset(AppUser u, String token){
    send(u.getEmail(), "Réinitialisation de votre mot de passe – CILove",
      "Bonjour " + u.getFirstName() + ",\n\nPour choisir un nouveau mot de passe :\n" + base + "/?reset=" + token
      + "\n\nCe lien expire dans 1 h. Si vous n'avez rien demandé, ignorez ce message : votre mot de passe reste inchangé.");
  }
  private void send(String to, String subject, String body){
    JavaMailSender s = sender.getIfAvailable();
    if (s == null || (smtpUser.isBlank() && host.endsWith("brevo.com"))) { log.warn("[SMTP non configuré – DEV] À: {} | {} | {}", to, subject, body); return; }
    try { SimpleMailMessage m = new SimpleMailMessage(); m.setFrom(from); m.setTo(to); m.setSubject(subject); m.setText(body); s.send(m); log.info("E-mail \"{}\" envoyé à {}", subject, to); }
    catch (Exception e){ log.error("Échec d'envoi d'e-mail à {} (535 = identifiant/clé SMTP Brevo invalide ; sender/from refusé = MAIL_FROM non validé dans Brevo)", to, e); }
  }
}
