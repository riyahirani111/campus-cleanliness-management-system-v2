package edu.clean;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/** Sends plain-text email through the SMTP server in application.properties. Never throws: failures are only logged. */
@Service class MailService{
  static final Logger log=LoggerFactory.getLogger(MailService.class);
  final ObjectProvider<JavaMailSender> sender;
  @Value("${app.mail.enabled:false}") boolean enabled; @Value("${app.mail.from:}") String from;
  MailService(ObjectProvider<JavaMailSender> s){ sender=s; }
  /** returns null on success, otherwise the reason it failed (used by the admin "test email" button) */
  String sendNow(String to,String subject,String body){
    if(!enabled) return "Email is switched off. Set app.mail.enabled=true in application.properties and restart.";
    if(to==null||to.isBlank()) return "No email address";
    var s=sender.getIfAvailable(); if(s==null) return "SMTP is not configured (spring.mail.host)";
    try{ var m=new SimpleMailMessage(); if(!from.isBlank()) m.setFrom(from); m.setTo(to); m.setSubject(subject); m.setText(body); s.send(m); log.info("Email sent to {}",to); return null; }
    catch(Exception e){ return e.getMessage()==null?e.toString():e.getMessage(); } }
  @Async void send(String to,String subject,String body){ if(!enabled) return; var err=sendNow(to,subject,body); if(err!=null) log.warn("Email to {} failed: {}",to,err); }
}
