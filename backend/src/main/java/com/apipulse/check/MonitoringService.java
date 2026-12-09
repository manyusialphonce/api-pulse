package com.apipulse.check;

import com.apipulse.incident.*; import com.apipulse.monitor.*; import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient; import java.net.URI; import java.time.Duration; import java.time.Instant; import java.util.List;

@Service
public class MonitoringService {
 private final MonitorRepository monitors; private final CheckRepository checks; private final IncidentRepository incidents; private final MonitorUrlPolicy urlPolicy; private final RestClient client; private final long timeoutSeconds;
 public MonitoringService(MonitorRepository monitors,CheckRepository checks,IncidentRepository incidents,MonitorUrlPolicy urlPolicy,@Value("${app.monitoring.request-timeout-seconds:10}") long timeoutSeconds){
  this.monitors=monitors;this.checks=checks;this.incidents=incidents;this.urlPolicy=urlPolicy;this.timeoutSeconds=timeoutSeconds;
  this.client=RestClient.builder().requestFactory(factory()).build();
 }
 private org.springframework.http.client.ClientHttpRequestFactory factory(){
  var f=new org.springframework.http.client.SimpleClientHttpRequestFactory(){
   @Override protected void prepareConnection(java.net.HttpURLConnection connection,String method) throws java.io.IOException {
    super.prepareConnection(connection,method); connection.setInstanceFollowRedirects(false);
   }
  };
  f.setConnectTimeout(Duration.ofSeconds(timeoutSeconds));f.setReadTimeout(Duration.ofSeconds(timeoutSeconds));return f;
 }
 // Delay the first database-backed monitoring run until after the web server is ready.
 // This prevents lazy JPA initialization from competing with the platform health check.
 @Scheduled(initialDelayString="${app.monitoring.initial-delay-ms:60000}", fixedDelayString="${app.monitoring.scheduler-delay-ms:15000}")
 public void runDueChecks(){Instant now=Instant.now(); for(Monitor m:monitors.findAllByActiveTrue()){var last=checks.findTopByMonitorIdOrderByCheckedAtDesc(m.getId()); if(last.isEmpty()||last.get().getCheckedAt().plusSeconds(m.getIntervalSeconds()).isBefore(now)) runCheck(m);}}
 @Transactional public MonitorCheck runCheck(Monitor monitor){long start=System.nanoTime();Integer status=null;String error=null;String result="DOWN";
  try { URI uri=urlPolicy.validate(monitor.getUrl()); status=client.get().uri(uri).header("User-Agent","API-PULSE-Monitor/0.1").exchange((request,response)->response.getStatusCode().value()); result=(status>=200&&status<400)?"UP":"DOWN"; if(result.equals("DOWN")) error="HTTP status "+status; }
  catch(Exception ex){error=ex.getMessage()==null?"Request failed":ex.getMessage().substring(0,Math.min(280,ex.getMessage().length()));}
  long elapsed=Math.max(0,(System.nanoTime()-start)/1_000_000); MonitorCheck check=checks.save(new MonitorCheck(monitor.getId(),result,status,elapsed,error));
  if(result.equals("DOWN")) { final String cause=error; incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(monitor.getId()).orElseGet(()->incidents.save(new Incident(monitor.getId(),cause))); }
  else incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(monitor.getId()).ifPresent(i->{i.resolve();incidents.save(i);});
  return check;
 }
}
