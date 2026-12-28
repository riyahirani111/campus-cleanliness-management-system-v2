package edu.clean;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*; import java.util.*; import java.util.stream.*;

@Service @Transactional(readOnly=true)
class StatsService{
  final TaskRepo tasks; final ComplaintRepo complaints; final TaskService ts;
  StatsService(TaskRepo t,ComplaintRepo c,TaskService s){tasks=t;complaints=c;ts=s;}
  Map<String,Object> stats(TaskService.Viewer v){ var k=ts.keys(v); LocalDate today=LocalDate.now(); LocalDateTime now=LocalDateTime.now();
    var todayTasks=tasks.findByDate(today).stream().filter(t->TaskService.ok(k,t.location)).toList();
    Map<String,Long> sc=new LinkedHashMap<>(); for(var s:TaskStatus.values()) sc.put(s.name(),todayTasks.stream().filter(t->t.status==s).count());
    long overdue=todayTasks.stream().filter(t->t.deadline!=null&&now.isAfter(t.deadline)&&(t.status==TaskStatus.ASSIGNED||t.status==TaskStatus.IN_PROGRESS)).count();
    var staff=ts.staffStatuses();
    List<Map<String,Object>> per=new ArrayList<>();
    for(var s:staff){ if(!s.attendance().equals("PRESENT")&&s.total()==0) continue;
      long tot=todayTasks.stream().filter(t->t.staff!=null&&t.staff.id.equals(s.id())).count(); if(tot==0&&!s.attendance().equals("PRESENT")) continue;
      long dn=todayTasks.stream().filter(t->t.staff!=null&&t.staff.id.equals(s.id())&&(t.status==TaskStatus.SUBMITTED||t.status==TaskStatus.VERIFIED)).count();
      per.add(Map.of("name",s.name(),"assigned",tot,"done",dn)); }
    Map<String,Double> avg=tasks.findByDateAfter(today.minusDays(30)).stream().filter(t->t.startedAt!=null&&t.submittedAt!=null&&TaskService.ok(k,t.location))
      .collect(Collectors.groupingBy(t->t.location.type.name(),TreeMap::new,Collectors.averagingLong(t->Math.max(1,Duration.between(t.startedAt,t.submittedAt).toMinutes()))));
    var cs=(v.admin()?complaints.findAllByOrderByCreatedAtDesc():complaints.findBySupervisorIdOrderByCreatedAtDesc(v.id()));
    Map<String,Long> cc=cs.stream().collect(Collectors.groupingBy(c->c.category.name(),TreeMap::new,Collectors.counting()));
    long open=cs.stream().filter(c->c.status!=ComplaintStatus.RESOLVED).count();
    var done=todayTasks.stream().filter(t->t.submittedAt!=null&&t.deadline!=null).toList();
    long onTime=done.stream().filter(t->!t.submittedAt.isAfter(t.deadline)).count();
    Map<String,Object> m=new LinkedHashMap<>();
    m.put("present",staff.stream().filter(s->s.attendance().equals("PRESENT")).count());
    m.put("absent",staff.stream().filter(s->s.attendance().equals("ABSENT")).count());
    m.put("available",staff.stream().filter(s->s.state().equals("AVAILABLE")).count());
    m.put("pending",sc.get("PENDING")); m.put("overdue",overdue); m.put("totalTasks",todayTasks.size());
    m.put("statusCounts",sc); m.put("perStaff",per); m.put("avgMinutes",avg); m.put("complaintsByCategory",cc);
    m.put("openComplaints",open); m.put("onTimePct",done.isEmpty()?null:Math.round(100.0*onTime/done.size())); return m; }
}
