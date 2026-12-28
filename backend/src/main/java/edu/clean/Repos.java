package edu.clean;
import org.springframework.data.jpa.repository.*;
import java.time.*; import java.util.*;
interface UserRepo extends JpaRepository<AppUser,Long>{ Optional<AppUser> findByEmail(String e); List<AppUser> findByRole(Role r); }
interface LocationRepo extends JpaRepository<Location,Long>{}
interface ZoneRepo extends JpaRepository<Zone,Long>{ Optional<Zone> findByBlockAndFloor(int b,int f); List<Zone> findBySupervisorId(Long id); }
interface AttendanceRepo extends JpaRepository<Attendance,Long>{ Optional<Attendance> findByUserIdAndDate(Long u,LocalDate d); List<Attendance> findByDate(LocalDate d); }
interface TaskRepo extends JpaRepository<CleaningTask,Long>{
  List<CleaningTask> findByDate(LocalDate d); List<CleaningTask> findByStaffIdAndDate(Long s,LocalDate d);
  Optional<CleaningTask> findByLocationIdAndDate(Long l,LocalDate d); List<CleaningTask> findByDateAfter(LocalDate d);
  List<CleaningTask> findByStatusIn(Collection<TaskStatus> s);
  @Query("select count(t) from CleaningTask t where t.staff.id=?1 and t.date=?2") long countFor(Long s,LocalDate d); }
interface ComplaintRepo extends JpaRepository<Complaint,Long>{ List<Complaint> findAllByOrderByCreatedAtDesc();
  List<Complaint> findBySupervisorIdOrderByCreatedAtDesc(Long id); List<Complaint> findByReporterIdOrderByCreatedAtDesc(Long id); }
interface NotificationRepo extends JpaRepository<Notification,Long>{ List<Notification> findTop50ByUserIdOrderByCreatedAtDesc(Long id);
  List<Notification> findByUserIdAndSeenFalse(Long id); long countByUserIdAndSeenFalse(Long id); }
