package com.apipulse.monitor;

import com.apipulse.check.*; import com.apipulse.incident.*; import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus; import org.springframework.security.core.Authentication; import org.springframework.web.bind.annotation.*; import org.springframework.web.server.ResponseStatusException;
import java.time.Instant; import java.util.*;
@RestController @RequestMapping("/api/v1/monitors")
public class MonitorController {
 record CreateRequest(@NotBlank @Size(max=100) String name,@NotBlank @Size(max=2048) String url,@Min(60) @Max(3600) Integer intervalSeconds){}
 record UpdateRequest(@NotBlank @Size(max=100) String name,@NotBlank @Size(max=2048) String url,@NotNull @Min(60) @Max(3600) Integer intervalSeconds,boolean active){}
 private final MonitorRepository monitors; private final CheckRepository checks; private final IncidentRepository incidents; private final MonitorUrlPolicy policy; private final MonitoringService monitoring;
 public MonitorController(MonitorRepository m,CheckRepository c,IncidentRepository i,MonitorUrlPolicy p,MonitoringService s){monitors=m;checks=c;incidents=i;policy=p;monitoring=s;}
 private UUID user(Authentication a){return (UUID)a.getPrincipal();}
 private Monitor owned(UUID id,UUID user){return monitors.findByIdAndUserId(id,user).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Monitor not found"));}
 @GetMapping List<?> list(Authentication a){return monitors.findAllByUserIdOrderByCreatedAtDesc(user(a)).stream().map(this::view).toList();}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) Object create(@Valid @RequestBody CreateRequest b,Authentication a){policy.validate(b.url());Monitor m=monitors.save(new Monitor(user(a),b.name().trim(),b.url().trim(),b.intervalSeconds()==null?300:b.intervalSeconds()));return view(m);}
 @GetMapping("/{id}") Object get(@PathVariable UUID id,Authentication a){return view(owned(id,user(a)));}
 @PatchMapping("/{id}") Object update(@PathVariable UUID id,@Valid @RequestBody UpdateRequest b,Authentication a){Monitor m=owned(id,user(a));policy.validate(b.url());m.update(b.name().trim(),b.url().trim(),b.intervalSeconds(),b.active());return view(monitors.save(m));}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void delete(@PathVariable UUID id,Authentication a){monitors.delete(owned(id,user(a)));}
 @GetMapping("/{id}/checks") List<?> history(@PathVariable UUID id,Authentication a){owned(id,user(a));return checks.findTop100ByMonitorIdOrderByCheckedAtDesc(id).stream().map(c->Map.of("id",c.getId(),"status",c.getStatus(),"httpStatus",c.getHttpStatus()==null?0:c.getHttpStatus(),"responseTimeMs",c.getResponseTimeMs(),"errorMessage",c.getErrorMessage()==null?"":c.getErrorMessage(),"checkedAt",c.getCheckedAt())).toList();}
 @GetMapping("/{id}/incidents") List<?> incidentHistory(@PathVariable UUID id,Authentication a){owned(id,user(a));return incidents.findTop100ByMonitorIdOrderByStartedAtDesc(id).stream().map(i->Map.of("id",i.getId(),"startedAt",i.getStartedAt(),"resolvedAt",i.getResolvedAt()==null?"":i.getResolvedAt(),"cause",i.getCause()==null?"":i.getCause())).toList();}
 @PostMapping("/{id}/check") Object checkNow(@PathVariable UUID id,Authentication a){return checkView(monitoring.runCheck(owned(id,user(a))));}
 private Object view(Monitor m){var latest=checks.findTopByMonitorIdOrderByCheckedAtDesc(m.getId());return Map.of("id",m.getId(),"name",m.getName(),"url",m.getUrl(),"intervalSeconds",m.getIntervalSeconds(),"active",m.isActive(),"createdAt",m.getCreatedAt(),"status",latest.map(MonitorCheck::getStatus).orElse("PENDING"),"responseTimeMs",latest.map(MonitorCheck::getResponseTimeMs).orElse(0L),"lastCheckedAt",latest.map(MonitorCheck::getCheckedAt).map(Instant::toString).orElse(""));}
 private Object checkView(MonitorCheck c){return Map.of("id",c.getId(),"status",c.getStatus(),"httpStatus",c.getHttpStatus()==null?0:c.getHttpStatus(),"responseTimeMs",c.getResponseTimeMs(),"checkedAt",c.getCheckedAt());}
}
