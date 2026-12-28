package edu.clean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.List;
/** One place for all notifications: saved for the in-app bell, and emailed when the type is in app.mail.types. */
@Service class Notifier{ final NotificationRepo repo; final MailService mail;
  @Value("${app.mail.types:PLAN,DEADLINE,OVERDUE,REDO,COMPLAINT}") List<String> emailTypes;
  Notifier(NotificationRepo r,MailService m){repo=r;mail=m;}
  void send(AppUser u,String type,String title,String msg){ send(u,type,title,msg,null); }
  void send(AppUser u,String type,String title,String msg,String emailBody){ if(u==null) return;
    var n=new Notification(); n.user=u; n.type=type; n.title=title; n.message=msg; repo.save(n);
    if(emailTypes.contains(type)) mail.send(u.email,"[Campus Clean] "+title,(emailBody==null?msg:emailBody)+"\n\n-- Campus Cleanliness System"); } }
