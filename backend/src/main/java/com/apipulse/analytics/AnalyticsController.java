package com.apipulse.analytics;
import com.apipulse.check.*; import com.apipulse.incident.*; import com.apipulse.monitor.*; import org.springframework.security.core.Authentication; import org.springframework.web.bind.annotation.*; import java.time.*; import java.util.*;
@RestController @RequestMapping("/api/v1/analytics")
public class AnalyticsController {
 private final MonitorRepository monitors; private final CheckRepository checks; private final IncidentRepository incidents;
 public AnalyticsController(MonitorRepository m,CheckRepository c,IncidentRepository i){monitors=m;checks=c;incidents=i;}
 record TrendPoint(String monitorName, String status, long responseTimeMs, Instant checkedAt){}
 record IncidentPoint(String monitorName, Instant startedAt, Instant resolvedAt, String cause){}
 @GetMapping("/trends") List<TrendPoint> trends(Authentication a){
  UUID user=(UUID)a.getPrincipal(); return monitors.findAllByUserIdOrderByCreatedAtDesc(user).stream()
   .flatMap(m->checks.findTop100ByMonitorIdOrderByCheckedAtDesc(m.getId()).stream().map(c->new TrendPoint(m.getName(),c.getStatus(),c.getResponseTimeMs(),c.getCheckedAt())))
   .sorted(Comparator.comparing(TrendPoint::checkedAt)).toList();
 }
 @GetMapping("/incidents") List<IncidentPoint> incidents(Authentication a){
  UUID user=(UUID)a.getPrincipal(); return monitors.findAllByUserIdOrderByCreatedAtDesc(user).stream()
   .flatMap(m->this.incidents.findTop100ByMonitorIdOrderByStartedAtDesc(m.getId()).stream().map(i->new IncidentPoint(m.getName(),i.getStartedAt(),i.getResolvedAt(),i.getCause())))
   .sorted(Comparator.comparing(IncidentPoint::startedAt).reversed()).limit(100).toList();
 }
 @GetMapping("/overview") Map<String,Object> overview(Authentication a){UUID user=(UUID)a.getPrincipal();var list=monitors.findAllByUserIdOrderByCreatedAtDesc(user);long up=0,total=0;double response=0;int n=0;Instant since=Instant.now().minus(Duration.ofHours(24));
  for(Monitor m:list){
   total+=checks.countByMonitorIdAndCheckedAtAfter(m.getId(),since);
   up+=checks.countByMonitorIdAndStatusAndCheckedAtAfter(m.getId(),"UP",since);
   var recent=checks.findTop500ByMonitorIdOrderByCheckedAtDesc(m.getId()).stream().filter(c->c.getCheckedAt().isAfter(since)).toList();
   for(var c:recent){response+=c.getResponseTimeMs();n++;}
  }

  long open=0;for(Monitor m:list)if(incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(m.getId()).isPresent())open++;
  return Map.of("totalMonitors",list.size(),"upMonitors",list.stream().filter(m->checks.findTopByMonitorIdOrderByCheckedAtDesc(m.getId()).map(c->c.getStatus().equals("UP")).orElse(false)).count(),"downMonitors",list.stream().filter(m->checks.findTopByMonitorIdOrderByCheckedAtDesc(m.getId()).map(c->c.getStatus().equals("DOWN")).orElse(false)).count(),"openIncidents",open,"uptime24h",total==0?0:Math.round((double)up/total*10000.0)/100.0,"averageResponseTimeMs",n==0?0:Math.round(response/n),"checks24h",total,"updatedAt",Instant.now());
 }
}
