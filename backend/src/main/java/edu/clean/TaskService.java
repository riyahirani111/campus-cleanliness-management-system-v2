package edu.clean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*; import java.time.format.DateTimeFormatter; import java.util.*;

@Service @Transactional
class TaskService{
  record Viewer(Long id,Role role){ boolean admin(){ return role==Role.ADMIN; } }
  record StaffStatus(Long id,String name,String attendance,String state,LocalDateTime checkIn,LocalDateTime checkOut,long total,long done,LocalDateTime breakUntil){}
  static final DateTimeFormatter HM=DateTimeFormatter.ofPattern("hh:mm a");
  final TaskRepo tasks; final UserRepo users; final AttendanceRepo att; final LocationRepo locs; final ZoneRepo zones; final Notifier notes;
  @Value("${app.break.minutes}") int breakMin; @Value("${app.max.tasks.per.staff}") int maxTasks;
  TaskService(TaskRepo t,UserRepo u,AttendanceRepo a,LocationRepo l,ZoneRepo z,Notifier n){tasks=t;users=u;att=a;locs=l;zones=z;notes=n;}

  static int est(LocType t){ return switch(t){ case WASHROOM->30; case CORRIDOR,LAB->25; case ROOM->15; case FACULTY_CABIN->10; default->20; }; }
  LocalDateTime defaultDeadline(){ var d=LocalDate.now().atTime(14,0); return LocalDateTime.now().isBefore(d.minusMinutes(15))?d:LocalDateTime.now().plusHours(2); }

  /** null = admin (sees everything); otherwise the set of "block:floor" zones this supervisor is in charge of */
  Set<String> keys(Viewer v){ if(v.admin()) return null; Set<String> k=new HashSet<>(); for(var z:zones.findBySupervisorId(v.id())) k.add(z.block+":"+z.floor); return k; }
  static boolean ok(Set<String> k,Location l){ return k==null||k.contains(l.block+":"+l.floor); }
  Optional<AppUser> zoneSupervisor(Location l){ return zones.findByBlockAndFloor(l.block,l.floor).map(z->z.supervisor); }

  @Scheduled(cron="0 0 5 * * *") public void generateDaily(){ generateFor(LocalDate.now()); }
  public void generateFor(LocalDate d){ for(var l:locs.findAll()) if(tasks.findByLocationIdAndDate(l.id,d).isEmpty()){ var t=new CleaningTask(); t.location=l; t.date=d; tasks.save(t); } }

  public List<TaskView> list(Viewer v){ var k=keys(v); return tasks.findByDate(LocalDate.now()).stream().filter(t->ok(k,t.location))
    .sorted(Comparator.comparingInt((CleaningTask t)->t.location.block).thenComparingInt(t->t.location.floor).thenComparing(t->t.location.name)).map(TaskView::of).toList(); }

  public List<StaffStatus> staffStatuses(){ LocalDate today=LocalDate.now(); LocalDateTime now=LocalDateTime.now();
    Map<Long,Attendance> am=new HashMap<>(); for(var a:att.findByDate(today)) am.put(a.user.id,a);
    List<StaffStatus> out=new ArrayList<>();
    for(var u:users.findByRole(Role.STAFF)){ var a=am.get(u.id); var mine=tasks.findByStaffIdAndDate(u.id,today);
      String at=(a==null||a.checkIn==null)?"ABSENT":a.checkOut!=null?"LEFT":"PRESENT";
      long done=mine.stream().filter(t->t.status==TaskStatus.SUBMITTED||t.status==TaskStatus.VERIFIED).count();
      boolean working=mine.stream().anyMatch(t->t.status==TaskStatus.IN_PROGRESS);
      LocalDateTime last=mine.stream().map(t->t.submittedAt).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
      LocalDateTime until=(last!=null&&last.plusMinutes(breakMin).isAfter(now))?last.plusMinutes(breakMin):null;
      String state=!at.equals("PRESENT")?at:working?"WORKING":until!=null?"BREAK":"AVAILABLE";
      out.add(new StaffStatus(u.id,u.name,at,state,a==null?null:a.checkIn,a==null?null:a.checkOut,mine.size(),done,until)); }
    out.sort(Comparator.comparing(StaffStatus::name)); return out; }

  AppUser assignCore(CleaningTask t,AppUser staff,LocalDateTime dl,AppUser by){
    t.extra=tasks.countFor(staff.id,t.date)>=maxTasks; t.staff=staff; t.assignedBy=by; t.assignedAt=LocalDateTime.now(); t.deadline=dl;
    t.status=TaskStatus.ASSIGNED; t.reminded=false; t.overdueNotified=false; tasks.save(t); return staff; }
  void notifyBulk(Map<Long,Integer> got,LocalDateTime dl){ got.forEach((id,n)->{ var s=users.findById(id).orElseThrow();
    notes.send(s,"PLAN","Your work for today: "+n+" new task(s)","Finish by "+dl.format(HM)+".",plan(s)); }); }
  /** the full list of a staff member's open tasks for today, used as the email body */
  String plan(AppUser s){ LocalDate d=LocalDate.now();
    var mine=tasks.findByStaffIdAndDate(s.id,d).stream().filter(t->t.status!=TaskStatus.VERIFIED&&t.status!=TaskStatus.SUBMITTED)
      .sorted(Comparator.comparingInt((CleaningTask t)->t.location.block).thenComparingInt(t->t.location.floor).thenComparing(t->t.location.name)).toList();
    StringBuilder b=new StringBuilder("Hello "+s.name+",\n\nHere is your cleaning work for "+d+":\n\n"); int i=1;
    for(var t:mine) b.append(i++).append(". ").append(t.location.name).append(" (Block ").append(t.location.block).append(", ").append(t.location.floor==0?"Ground floor":"Floor "+t.location.floor)
      .append(") - about ").append(est(t.location.type)).append(" min, finish by ").append(t.deadline==null?"-":t.deadline.format(HM)).append("\n");
    if(mine.isEmpty()) b.append("You have no open tasks right now.\n");
    return b.append("\nTake a BEFORE photo to start and an AFTER photo to finish, in the app.").toString(); }
  /** emails every staff member who has open work (within this supervisor's floors) their plan */
  public Map<String,Object> emailPlans(Viewer v){ var k=keys(v); Set<Long> ids=new LinkedHashSet<>();
    for(var t:tasks.findByDate(LocalDate.now())) if(t.staff!=null&&ok(k,t.location)&&(t.status==TaskStatus.ASSIGNED||t.status==TaskStatus.IN_PROGRESS||t.status==TaskStatus.REJECTED)) ids.add(t.staff.id);
    for(var id:ids){ var s=users.findById(id).orElseThrow(); notes.send(s,"PLAN","Your work for today","Your supervisor sent you today’s work plan.",plan(s)); }
    return Map.of("staff",ids.size()); }

  public CleaningTask assign(Long taskId,Long staffId,LocalDateTime dl,Viewer v){
    var t=tasks.findById(taskId).orElseThrow(); if(!ok(keys(v),t.location)) throw new SecurityException("This place is outside your floors");
    var s=users.findById(staffId).orElseThrow(); if(s.role!=Role.STAFF) throw new IllegalArgumentException("Not a staff member");
    if(t.status!=TaskStatus.PENDING&&t.status!=TaskStatus.ASSIGNED) throw new IllegalStateException("Task already started");
    assignCore(t,s,dl,users.findById(v.id()).orElseThrow());
    notes.send(s,"TASK","New task: "+t.location.name,"Finish by "+dl.format(HM)+"."); return t; }

  public Map<String,Object> autoAssign(LocalDateTime deadline,Viewer v){
    LocalDate today=LocalDate.now(); generateFor(today); var k=keys(v);
    LocalDateTime dl=deadline!=null?deadline:defaultDeadline(), now=LocalDateTime.now();
    var present=staffStatuses().stream().filter(s->s.attendance().equals("PRESENT")).toList();
    var pending=tasks.findByDate(today).stream().filter(t->t.status==TaskStatus.PENDING&&ok(k,t.location))
      .sorted(Comparator.comparing((CleaningTask t)->t.location.type!=LocType.WASHROOM).thenComparingInt(t->t.location.block).thenComparingInt(t->t.location.floor)).toList();
    if(present.isEmpty()) return Map.of("assigned",0,"extra",0,"unassigned",pending.size(),"reason","No staff are marked present");
    Map<Long,Long> room=new HashMap<>(); Map<Long,Integer> used=new HashMap<>(),lastBlock=new HashMap<>(),got=new HashMap<>();
    for(var s:present){ LocalDateTime from=s.breakUntil()!=null?s.breakUntil():now;
      room.put(s.id(),Math.max(0,Duration.between(from,dl).toMinutes()));
      used.put(s.id(),tasks.findByStaffIdAndDate(s.id(),today).stream().filter(t->t.status==TaskStatus.ASSIGNED||t.status==TaskStatus.IN_PROGRESS).mapToInt(t->est(t.location.type)).sum()); }
    Map<Long,Long> yest=new HashMap<>(); for(var y:tasks.findByDate(today.minusDays(1))) if(y.staff!=null) yest.put(y.location.id,y.staff.id);
    AppUser by=users.findById(v.id()).orElseThrow(); int assigned=0,extra=0;
    for(var t:pending){ int e=est(t.location.type); Long pref=yest.get(t.location.id);
      var best=present.stream().min(Comparator.comparing((StaffStatus s)->room.get(s.id())-used.get(s.id())<e)
        .thenComparing(s->!s.id().equals(pref)).thenComparing(s->!Integer.valueOf(t.location.block).equals(lastBlock.get(s.id())))
        .thenComparingInt(s->used.get(s.id()))).get();
      assignCore(t,users.findById(best.id()).orElseThrow(),dl,by);
      used.merge(best.id(),e,Integer::sum); lastBlock.put(best.id(),t.location.block); got.merge(best.id(),1,Integer::sum); assigned++; if(t.extra) extra++; }
    notifyBulk(got,dl); return Map.of("assigned",assigned,"extra",extra,"unassigned",0); }

  public Map<String,Object> copyYesterday(LocalDateTime dl,Viewer v){ LocalDate today=LocalDate.now(); generateFor(today); var k=keys(v);
    Set<Long> present=new HashSet<>(); for(var s:staffStatuses()) if(s.attendance().equals("PRESENT")) present.add(s.id());
    AppUser by=users.findById(v.id()).orElseThrow(); Map<Long,Integer> got=new HashMap<>(); int n=0;
    for(var y:tasks.findByDate(today.minusDays(1))){ if(y.staff==null||!present.contains(y.staff.id)||!ok(k,y.location)) continue;
      var t=tasks.findByLocationIdAndDate(y.location.id,today).orElse(null);
      if(t!=null&&t.status==TaskStatus.PENDING){ assignCore(t,y.staff,dl,by); got.merge(y.staff.id,1,Integer::sum); n++; } }
    notifyBulk(got,dl); return Map.of("assigned",n); }

  public Map<String,Object> resetToday(Viewer v){ var k=keys(v); int n=0;
    for(var t:tasks.findByDate(LocalDate.now())) if(t.status==TaskStatus.ASSIGNED&&ok(k,t.location)){
      t.staff=null; t.assignedBy=null; t.assignedAt=null; t.deadline=null; t.extra=false; t.status=TaskStatus.PENDING; tasks.save(t); n++; }
    return Map.of("reset",n); }

  CleaningTask owned(Long id,Long staffId){ var t=tasks.findById(id).orElseThrow(); if(t.staff==null||!t.staff.id.equals(staffId)) throw new SecurityException("Not your task"); return t; }
  public CleaningTask start(Long id,Long staffId,String photo){ var t=owned(id,staffId);
    if(t.status!=TaskStatus.ASSIGNED&&t.status!=TaskStatus.REJECTED) throw new IllegalStateException("Task cannot be started now");
    t.beforePhoto=photo; t.afterPhoto=null; t.submittedAt=null; t.good=null; t.verifiedAt=null; t.verifiedBy=null; t.remarks=null;
    t.startedAt=LocalDateTime.now(); t.status=TaskStatus.IN_PROGRESS; return tasks.save(t); }
  public CleaningTask submit(Long id,Long staffId,String photo){ var t=owned(id,staffId);
    if(t.status!=TaskStatus.IN_PROGRESS) throw new IllegalStateException("Start the task with a before photo first");
    t.afterPhoto=photo; t.submittedAt=LocalDateTime.now(); t.status=TaskStatus.SUBMITTED; tasks.save(t);
    zoneSupervisor(t.location).ifPresent(s->notes.send(s,"REVIEW","Ready to verify: "+t.location.name,t.staff.name+" submitted the work.")); return t; }
  public CleaningTask verify(Long id,Viewer v,boolean good,String remarks){ var t=tasks.findById(id).orElseThrow();
    if(!ok(keys(v),t.location)) throw new SecurityException("This place is outside your floors");
    if(t.status!=TaskStatus.SUBMITTED) throw new IllegalStateException("Nothing to verify yet");
    t.good=good; t.remarks=remarks; t.verifiedBy=users.findById(v.id()).orElseThrow(); t.verifiedAt=LocalDateTime.now();
    t.status=good?TaskStatus.VERIFIED:TaskStatus.REJECTED; tasks.save(t);
    notes.send(t.staff,good?"VERIFIED":"REDO",(good?"Approved: ":"Please redo: ")+t.location.name,remarks==null||remarks.isBlank()?(good?"Good work.":"Cleaning did not pass the check."):remarks); return t; }

  /** every 5 minutes: remind staff 30 min before the deadline; flag overdue work to staff and the floor supervisor */
  @Scheduled(fixedRate=300000) public void remind(){ LocalDateTime now=LocalDateTime.now();
    for(var t:tasks.findByStatusIn(List.of(TaskStatus.ASSIGNED,TaskStatus.IN_PROGRESS))){ if(t.deadline==null||t.staff==null) continue;
      if(!t.reminded&&!now.isBefore(t.deadline.minusMinutes(30))&&now.isBefore(t.deadline)){
        notes.send(t.staff,"DEADLINE","Deadline soon: "+t.location.name,"Finish by "+t.deadline.format(HM)+"."); t.reminded=true; tasks.save(t); }
      if(!t.overdueNotified&&now.isAfter(t.deadline)){
        notes.send(t.staff,"OVERDUE","Overdue: "+t.location.name,"The deadline was "+t.deadline.format(HM)+".");
        zoneSupervisor(t.location).ifPresent(s->notes.send(s,"OVERDUE","Task overdue",t.staff.name+": "+t.location.name));
        t.overdueNotified=true; tasks.save(t); } } }

  // chatgpt
  public List<TaskView> myTasks(Long staffId) {
    return tasks.findByStaffIdAndDate(
                    staffId,
                    LocalDate.now()
            ).stream()
            .map(TaskView::of)
            .toList();
  }
}
