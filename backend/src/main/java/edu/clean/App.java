package edu.clean;
import org.springframework.boot.*; import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean; import org.springframework.scheduling.annotation.EnableScheduling; import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.security.crypto.password.PasswordEncoder; import java.util.*;

@SpringBootApplication @EnableScheduling @EnableAsync public class App{
  public static void main(String[] a){ SpringApplication.run(App.class,a); }

  /** Seeds the campus, 12 zones (3 blocks x floors 0-3), an admin and DEMO accounts. Delete demo accounts before real use. */
  @Bean CommandLineRunner seed(LocationRepo locs,UserRepo users,ZoneRepo zones,PasswordEncoder enc){ return x->{
    if(locs.count()==0){ List<Location> L=new ArrayList<>();
      L.add(new Location("Girls Washroom 1",1,0,LocType.WASHROOM,"All")); L.add(new Location("Boys Washroom 1",1,0,LocType.WASHROOM,"All")); L.add(new Location("Lab 1",1,0,LocType.LAB,"All"));
      L.add(new Location("Girls Washroom 2",2,0,LocType.WASHROOM,"All")); L.add(new Location("Boys Washroom 2",2,0,LocType.WASHROOM,"All"));
      L.add(new Location("Lab 2",2,0,LocType.LAB,"All")); L.add(new Location("Lab 3",2,0,LocType.LAB,"All"));
      L.add(new Location("Career Development Centre",3,0,LocType.OTHER,"All")); L.add(new Location("Lab 4",3,0,LocType.LAB,"All"));
      String[][] aud={{"First Year","First Year","First Year"},{"CSE 2nd yr","EC 2nd/3rd yr","AIML 2nd/3rd yr"},{"CSE 3rd yr","IT 2nd/3rd yr","CSIT 2nd/3rd yr"}};
      for(int b=1;b<=3;b++) for(int f=1;f<=3;f++){ String au=aud[b-1][f-1]; String p="B"+b+"-F"+f+" ";
        L.add(new Location(p+"Washroom",b,f,LocType.WASHROOM,au)); L.add(new Location(p+"Corridor",b,f,LocType.CORRIDOR,au));
        for(int r=1;r<=6;r++) L.add(new Location(p+"Room "+r,b,f,LocType.ROOM,au));
        for(int c=1;c<=2;c++) L.add(new Location(p+"Faculty Cabin "+c,b,f,LocType.FACULTY_CABIN,au)); }
      locs.saveAll(L); }
    if(users.findByEmail("admin@college.edu").isEmpty()) mk(users,enc,"Admin","admin@college.edu",Role.ADMIN);
    if(zones.count()==0) for(int b=1;b<=3;b++) for(int f=0;f<=3;f++){ var z=new Zone(b,f);
      var s=mk(users,enc,"Supervisor B"+b+(f==0?" Ground":" F"+f),"sup.b"+b+"f"+f+"@college.edu",Role.SUPERVISOR); z.supervisor=s; zones.save(z); }
    for(int i=1;i<=6;i++) mk(users,enc,"Staff "+i,"staff"+i+"@college.edu",Role.STAFF); }; }

  static AppUser mk(UserRepo users,PasswordEncoder enc,String name,String email,Role role){
    return users.findByEmail(email).orElseGet(()->{ var u=new AppUser(); u.name=name; u.email=email; u.role=role;
      u.passwordHash=enc.encode(role==Role.ADMIN?"ChangeMe123!":"Passw0rd!"); return users.save(u); }); }
}
