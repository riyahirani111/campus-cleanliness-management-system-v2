package edu.clean;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.*;

enum Role{ADMIN,SUPERVISOR,STAFF,STUDENT,TEACHER}
enum LocType{ROOM,CORRIDOR,WASHROOM,FACULTY_CABIN,LAB,CANTEEN,OTHER}
enum TaskStatus{PENDING,ASSIGNED,IN_PROGRESS,SUBMITTED,VERIFIED,REJECTED}
enum Category{WATER_HYGIENE,FOOD_HYGIENE,CLEANLINESS,FAN_LIGHT,LAB_HARDWARE,OTHER}
enum ComplaintStatus{OPEN,IN_REVIEW,RESOLVED}

@Entity @Getter @Setter @NoArgsConstructor
class AppUser{ @Id @GeneratedValue Long id; String name; @Column(unique=true) String email;
  @JsonIgnore String passwordHash; @Enumerated(EnumType.STRING) Role role; boolean active=true; }

/** block 1..3, floor 0 = ground floor of that block */
@Entity @Getter @Setter @NoArgsConstructor
class Location{ @Id @GeneratedValue Long id; String name; int block; int floor;
  @Enumerated(EnumType.STRING) LocType type; String audience;
  Location(String n,int b,int f,LocType t,String a){name=n;block=b;floor=f;type=t;audience=a;} }

/** One supervisor in charge of one (block, floor). A supervisor may hold several zones. */
@Entity @Getter @Setter @NoArgsConstructor @Table(uniqueConstraints=@UniqueConstraint(columnNames={"block","floor"}))
class Zone{ @Id @GeneratedValue Long id; int block; int floor; @ManyToOne AppUser supervisor;
  Zone(int b,int f){block=b;floor=f;} }

@Entity @Getter @Setter @NoArgsConstructor
class Attendance{ @Id @GeneratedValue Long id; @ManyToOne AppUser user; LocalDate date; LocalDateTime checkIn,checkOut; }

@Entity @Getter @Setter @NoArgsConstructor
class CleaningTask{ @Id @GeneratedValue Long id; @ManyToOne Location location; LocalDate date;
  @ManyToOne AppUser staff,assignedBy,verifiedBy; LocalDateTime assignedAt,deadline,startedAt,submittedAt,verifiedAt;
  @Enumerated(EnumType.STRING) TaskStatus status=TaskStatus.PENDING; String beforePhoto,afterPhoto;
  Boolean good; String remarks; boolean extra,reminded,overdueNotified; }

@Entity @Getter @Setter @NoArgsConstructor
class Complaint{ @Id @GeneratedValue Long id; @ManyToOne AppUser reporter,supervisor; @ManyToOne Location location;
  @Enumerated(EnumType.STRING) Category category; @Column(length=1000) String description; String photo;
  @Enumerated(EnumType.STRING) ComplaintStatus status=ComplaintStatus.OPEN;
  LocalDateTime createdAt=LocalDateTime.now(),resolvedAt; String adminNote; }

@Entity @Getter @Setter @NoArgsConstructor
class Notification{ @Id @GeneratedValue Long id; @ManyToOne AppUser user; String type,title;
  @Column(length=500) String message; boolean seen; LocalDateTime createdAt=LocalDateTime.now(); }

record TaskView(Long id,String location,int block,int floor,String type,String status,Long staffId,String staff,
  LocalDateTime assignedAt,LocalDateTime deadline,LocalDateTime startedAt,LocalDateTime submittedAt,LocalDateTime verifiedAt,
  Integer takenMin,Integer expectedMin,Boolean onTime,Boolean good,boolean extra,String beforePhoto,String afterPhoto,String remarks){
  static TaskView of(CleaningTask t){ var l=t.location;
    Integer taken=(t.startedAt!=null&&t.submittedAt!=null)?(int)Math.max(1,Duration.between(t.startedAt,t.submittedAt).toMinutes()):null;
    Boolean onTime=(t.submittedAt!=null&&t.deadline!=null)?!t.submittedAt.isAfter(t.deadline):null;
    return new TaskView(t.id,l.name,l.block,l.floor,l.type.name(),t.status.name(),t.staff==null?null:t.staff.id,t.staff==null?null:t.staff.name,
      t.assignedAt,t.deadline,t.startedAt,t.submittedAt,t.verifiedAt,taken,TaskService.est(l.type),onTime,t.good,t.extra,t.beforePhoto,t.afterPhoto,t.remarks); } }
record ComplaintView(Long id,String category,String description,String location,int block,int floor,String reporter,String supervisor,
  String status,LocalDateTime createdAt,LocalDateTime resolvedAt,String photo,String note){
  static ComplaintView of(Complaint c){ return new ComplaintView(c.id,c.category.name(),c.description,c.location.name,c.location.block,c.location.floor,
    c.reporter==null?null:c.reporter.name,c.supervisor==null?null:c.supervisor.name,c.status.name(),c.createdAt,c.resolvedAt,c.photo,c.adminNote); } }
record NoteView(Long id,String type,String title,String message,boolean seen,LocalDateTime createdAt){
  static NoteView of(Notification n){ return new NoteView(n.id,n.type,n.title,n.message,n.seen,n.createdAt); } }
record UserView(Long id,String name,String email,Role role){}
