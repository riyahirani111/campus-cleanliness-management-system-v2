package edu.clean;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException; import java.nio.file.Path; import java.time.*; import java.util.*;

record SignupReq(@NotBlank String name,@Email String email,@Size(min=8) String password,@NotNull Role role){}
record LoginReq(String email,String password){}
record AssignReq(Long staffId,LocalDateTime deadline){}
record VerifyReq(boolean good,String remarks){}
class BadRequest extends RuntimeException{ BadRequest(String m){super(m);} }

final class Who{ static TaskService.Viewer of(Authentication a){
  String r=a.getAuthorities().iterator().next().getAuthority().substring(5); return new TaskService.Viewer((Long)a.getPrincipal(),Role.valueOf(r)); } }

@RestControllerAdvice class Errors{
  ResponseEntity<Map<String,String>> r(int c,Exception e){ return ResponseEntity.status(c).body(Map.of("message",e.getMessage()==null?"Request failed":e.getMessage())); }
  @ExceptionHandler(SecurityException.class) ResponseEntity<Map<String,String>> sec(SecurityException e){ return r(403,e); }
  @ExceptionHandler({BadRequest.class,IllegalArgumentException.class,IllegalStateException.class,NoSuchElementException.class})
  ResponseEntity<Map<String,String>> bad(Exception e){ return r(400,e); } }

@org.springframework.stereotype.Component class PhotoStore{ @Value("${app.upload.dir}") String dir;
  String save(MultipartFile f) throws IOException{ String ct=f.getContentType(); if(ct==null||!ct.startsWith("image/")) throw new BadRequest("Images only");
    java.nio.file.Files.createDirectories(Path.of(dir)); String n=UUID.randomUUID()+".jpg"; f.transferTo(Path.of(dir,n).toAbsolutePath()); return n; } }

@RestController @RequestMapping("/api/auth") class AuthController{
  final UserRepo users; final PasswordEncoder enc; final Jwt jwt; AuthController(UserRepo u,PasswordEncoder e,Jwt j){users=u;enc=e;jwt=j;}
  Map<String,Object> out(AppUser u){ return Map.of("token",jwt.make(u),"role",u.role,"name",u.name,"uid",u.id); }
  @PostMapping("/signup") Map<String,Object> signup(@RequestBody SignupReq r){
    if(r.role()!=Role.STUDENT&&r.role()!=Role.TEACHER) throw new BadRequest("Only students and teachers can sign up here");
    if(users.findByEmail(r.email()).isPresent()) throw new BadRequest("Email already registered");
    var u=new AppUser(); u.name=r.name(); u.email=r.email(); u.passwordHash=enc.encode(r.password()); u.role=r.role(); users.save(u); return out(u); }
  @PostMapping("/login") Map<String,Object> login(@RequestBody LoginReq r){
    return out(users.findByEmail(r.email()).filter(x->x.active&&enc.matches(r.password(),x.passwordHash)).orElseThrow(()->new BadRequest("Wrong email or password"))); } }

@RestController @RequestMapping("/api/users") class UserController{ final UserRepo users; UserController(UserRepo u){users=u;}
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @GetMapping List<UserView> list(Authentication a){ boolean admin=Who.of(a).admin();
    return users.findAll().stream().filter(u->u.role==Role.STAFF||(admin&&u.role==Role.SUPERVISOR)).map(u->new UserView(u.id,u.name,u.email,u.role)).toList(); } }

@RestController @RequestMapping("/api/admin") @PreAuthorize("hasRole('ADMIN')") class AdminController{
  final UserRepo users; final PasswordEncoder enc; final MailService mail; AdminController(UserRepo u,PasswordEncoder e,MailService m){users=u;enc=e;mail=m;}
  @PutMapping("/users/{id}/email") UserView email(@PathVariable Long id,@RequestParam String email){ var u=users.findById(id).orElseThrow(); String em=email.trim();
    users.findByEmail(em).filter(x->!x.id.equals(id)).ifPresent(x->{ throw new BadRequest("That email is already used"); }); u.email=em; users.save(u); return new UserView(u.id,u.name,u.email,u.role); }
  @PostMapping("/test-email") Map<String,Object> test(@RequestParam String to){ String err=mail.sendNow(to,"Campus Clean test email","If you can read this, email notifications work.");
    return Map.of("ok",err==null,"message",err==null?"Test email sent to "+to:err); }
  @PostMapping("/users") UserView create(@RequestBody SignupReq r){ if(users.findByEmail(r.email()).isPresent()) throw new BadRequest("Email already registered");
    var u=new AppUser(); u.name=r.name(); u.email=r.email(); u.passwordHash=enc.encode(r.password()); u.role=r.role(); users.save(u); return new UserView(u.id,u.name,u.email,u.role); } }

@RestController @RequestMapping("/api/zones") class ZoneController{
  final ZoneRepo zones; final UserRepo users; final Notifier notes; ZoneController(ZoneRepo z,UserRepo u,Notifier n){zones=z;users=u;notes=n;}
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @GetMapping List<Map<String,Object>> all(){ List<Map<String,Object>> out=new ArrayList<>();
    for(int b=1;b<=3;b++) for(int f=0;f<=3;f++){ var z=zones.findByBlockAndFloor(b,f).orElse(null); Map<String,Object> m=new HashMap<>(); m.put("block",b); m.put("floor",f);
      m.put("supervisorId",z==null||z.supervisor==null?null:z.supervisor.id); m.put("supervisor",z==null||z.supervisor==null?null:z.supervisor.name); out.add(m); } return out; }
  @PreAuthorize("hasRole('ADMIN')") @PutMapping Map<String,Object> set(@RequestParam int block,@RequestParam int floor,@RequestParam(required=false) Long supervisorId){
    var z=zones.findByBlockAndFloor(block,floor).orElseGet(()->new Zone(block,floor));
    AppUser s=null; if(supervisorId!=null){ s=users.findById(supervisorId).orElseThrow(); if(s.role!=Role.SUPERVISOR) throw new BadRequest("Not a supervisor"); }
    z.supervisor=s; zones.save(z);
    if(s!=null) notes.send(s,"ZONE","You are in charge of Block "+block+(floor==0?" ground floor":" floor "+floor),"You will now receive complaints and verification requests for this area.");
    return Map.of("ok",true); } }

@RestController @RequestMapping("/api/attendance") @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") class AttendanceController{
  final AttendanceRepo att; final UserRepo users; final TaskService ts; final ZoneRepo zones;
  AttendanceController(AttendanceRepo a,UserRepo u,TaskService t,ZoneRepo z){att=a;users=u;ts=t;zones=z;}
  AppUser target(Long id,Authentication a){ var u=users.findById(id).orElseThrow(); var v=Who.of(a);
    if(!v.admin()&&u.role!=Role.STAFF) throw new SecurityException("Only the admin can mark supervisors"); return u; }
  @PostMapping("/check-in") Map<String,Object> in(@RequestParam Long userId,Authentication au){ var u=target(userId,au);
    var a=att.findByUserIdAndDate(userId,LocalDate.now()).orElseGet(()->{ var x=new Attendance(); x.user=u; x.date=LocalDate.now(); return x; });
    a.checkIn=LocalDateTime.now(); a.checkOut=null; att.save(a); return Map.of("name",u.name); }
  @PostMapping("/check-out") Map<String,Object> out(@RequestParam Long userId,Authentication au){ var u=target(userId,au);
    var a=att.findByUserIdAndDate(userId,LocalDate.now()).orElseThrow(()->new BadRequest(u.name+" is not marked present today"));
    a.checkOut=LocalDateTime.now(); att.save(a); return Map.of("name",u.name); }
  @GetMapping("/staff-today") List<TaskService.StaffStatus> staff(){ return ts.staffStatuses(); }
  @PreAuthorize("hasRole('ADMIN')") @GetMapping("/supervisors-today") List<Map<String,Object>> sups(){
    Map<Long,Attendance> am=new HashMap<>(); for(var a:att.findByDate(LocalDate.now())) am.put(a.user.id,a); List<Map<String,Object>> out=new ArrayList<>();
    for(var u:users.findByRole(Role.SUPERVISOR)){ var a=am.get(u.id); Map<String,Object> m=new HashMap<>(); m.put("id",u.id); m.put("name",u.name);
      m.put("status",(a==null||a.checkIn==null)?"ABSENT":a.checkOut!=null?"LEFT":"PRESENT"); m.put("checkIn",a==null?null:a.checkIn); m.put("checkOut",a==null?null:a.checkOut);
      m.put("zones",zones.findBySupervisorId(u.id).stream().map(z->"B"+z.block+(z.floor==0?" Ground":" F"+z.floor)).toList()); out.add(m); }
    out.sort(Comparator.comparing(m->(String)m.get("name"))); return out; } }

@RestController @RequestMapping("/api/tasks") class TaskController{
  final TaskService svc; final PhotoStore photos; TaskController(TaskService s,PhotoStore p){svc=s;photos=p;}
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @GetMapping("/today") List<TaskView> today(Authentication a){ return svc.list(Who.of(a)); }
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @PostMapping("/generate") Map<String,Object> gen(){ svc.generateFor(LocalDate.now()); return Map.of("ok",true); }
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @PostMapping("/{id}/assign") TaskView assign(@PathVariable Long id,@RequestBody AssignReq r,Authentication a){ return TaskView.of(svc.assign(id,r.staffId(),r.deadline(),Who.of(a))); }
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @PostMapping("/auto-assign") Map<String,Object> auto(@RequestParam(required=false) LocalDateTime deadline,Authentication a){ return svc.autoAssign(deadline,Who.of(a)); }
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @PostMapping("/copy-yesterday") Map<String,Object> copy(@RequestParam LocalDateTime deadline,Authentication a){ return svc.copyYesterday(deadline,Who.of(a)); }
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @PostMapping("/reset-today") Map<String,Object> reset(Authentication a){ return svc.resetToday(Who.of(a)); }
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @PostMapping("/email-plans") Map<String,Object> emailPlans(Authentication a){ return svc.emailPlans(Who.of(a)); }
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @PostMapping("/{id}/verify") TaskView verify(@PathVariable Long id,@RequestBody VerifyReq r,Authentication a){ return TaskView.of(svc.verify(id,Who.of(a),r.good(),r.remarks())); }
  //@PreAuthorize("hasRole('STAFF')") @GetMapping("/mine") List<TaskView> mine(Authentication a){ return svc.tasks.findByStaffIdAndDate((Long)a.getPrincipal(),LocalDate.now()).stream().map(TaskView::of).toList(); }
  //chatgpt
  @PreAuthorize("hasRole('STAFF')")
  @GetMapping("/mine")
  List<TaskView> mine(Authentication a) {
    return svc.myTasks((Long) a.getPrincipal());
  }
  @PreAuthorize("hasRole('STAFF')") @PostMapping("/{id}/start") TaskView start(@PathVariable Long id,@RequestParam MultipartFile photo,Authentication a) throws IOException{ return TaskView.of(svc.start(id,(Long)a.getPrincipal(),photos.save(photo))); }
  @PreAuthorize("hasRole('STAFF')") @PostMapping("/{id}/submit") TaskView submit(@PathVariable Long id,@RequestParam MultipartFile photo,Authentication a) throws IOException{ return TaskView.of(svc.submit(id,(Long)a.getPrincipal(),photos.save(photo))); } }

@RestController @RequestMapping("/api/complaints") class ComplaintController{
  final ComplaintRepo repo; final LocationRepo locs; final UserRepo users; final ZoneRepo zones; final PhotoStore photos; final Notifier notes; final TaskService ts;
  ComplaintController(ComplaintRepo r,LocationRepo l,UserRepo u,ZoneRepo z,PhotoStore p,Notifier n,TaskService t){repo=r;locs=l;users=u;zones=z;photos=p;notes=n;ts=t;}
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER')") @PostMapping(consumes="multipart/form-data")
  ComplaintView submit(@RequestParam Long locationId,@RequestParam Category category,@RequestParam String description,@RequestParam(required=false) MultipartFile photo,Authentication a) throws IOException{
    var c=new Complaint(); c.reporter=users.findById((Long)a.getPrincipal()).orElseThrow(); c.location=locs.findById(locationId).orElseThrow(); c.category=category; c.description=description;
    if(photo!=null&&!photo.isEmpty()) c.photo=photos.save(photo);
    c.supervisor=ts.zoneSupervisor(c.location).orElse(null); repo.save(c);
    String msg=c.category+" at "+c.location.name+": "+description;
    String mailBody="A new complaint was reported in your area.\n\nPlace: "+c.location.name+" (Block "+c.location.block+", "+(c.location.floor==0?"Ground floor":"Floor "+c.location.floor)+")\nCategory: "+c.category
      +"\nReported by: "+c.reporter.name+" ("+c.reporter.email+")\nTime: "+c.createdAt.toLocalDate()+" "+c.createdAt.toLocalTime().withNano(0)+"\n\nDetails:\n"+description+"\n\nOpen the app > Complaints to respond.";
    if(c.supervisor!=null) notes.send(c.supervisor,"COMPLAINT","New complaint: "+c.location.name,msg,mailBody);
    else for(var ad:users.findByRole(Role.ADMIN)) notes.send(ad,"COMPLAINT","Complaint with no supervisor: "+c.location.name,msg);
    return ComplaintView.of(c); }
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER')") @GetMapping("/mine") List<ComplaintView> mine(Authentication a){ return repo.findByReporterIdOrderByCreatedAtDesc((Long)a.getPrincipal()).stream().map(ComplaintView::of).toList(); }
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @GetMapping List<ComplaintView> all(Authentication a){ var v=Who.of(a);
    return (v.admin()?repo.findAllByOrderByCreatedAtDesc():repo.findBySupervisorIdOrderByCreatedAtDesc(v.id())).stream().map(ComplaintView::of).toList(); }
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @PutMapping("/{id}") ComplaintView update(@PathVariable Long id,@RequestParam ComplaintStatus status,@RequestParam(required=false) String note,Authentication a){
    var v=Who.of(a); var c=repo.findById(id).orElseThrow(); if(!v.admin()&&(c.supervisor==null||!c.supervisor.id.equals(v.id()))) throw new SecurityException("Not your complaint");
    c.status=status; c.adminNote=note; c.resolvedAt=status==ComplaintStatus.RESOLVED?LocalDateTime.now():null; repo.save(c);
    notes.send(c.reporter,"COMPLAINT","Your complaint is "+status.name().toLowerCase().replace('_',' '),c.location.name+(note==null||note.isBlank()?"":": "+note)); return ComplaintView.of(c); } }

@RestController @RequestMapping("/api/notifications") class NotificationController{
  final NotificationRepo repo; NotificationController(NotificationRepo r){repo=r;}
  @GetMapping Map<String,Object> list(Authentication a){ Long id=(Long)a.getPrincipal();
    return Map.of("unread",repo.countByUserIdAndSeenFalse(id),"items",repo.findTop50ByUserIdOrderByCreatedAtDesc(id).stream().map(NoteView::of).toList()); }
  @PostMapping("/read-all") Map<String,Object> readAll(Authentication a){ var l=repo.findByUserIdAndSeenFalse((Long)a.getPrincipal()); l.forEach(n->n.seen=true); repo.saveAll(l); return Map.of("ok",true); } }

@RestController @RequestMapping("/api/stats") class StatsController{ final StatsService s; StatsController(StatsService s){this.s=s;}
  @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')") @GetMapping Map<String,Object> get(Authentication a){ return s.stats(Who.of(a)); } }

@RestController @RequestMapping("/api/locations") class LocationController{ final LocationRepo r; LocationController(LocationRepo r){this.r=r;}
  @GetMapping List<Location> all(){ return r.findAll(); } @GetMapping("/{id}") Location one(@PathVariable Long id){ return r.findById(id).orElseThrow(); } }
