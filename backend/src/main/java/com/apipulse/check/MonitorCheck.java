package com.apipulse.check;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="monitor_checks")
public class MonitorCheck {
 @Id private UUID id; @Column(name="monitor_id",nullable=false) private UUID monitorId; @Column(nullable=false,length=16) private String status;
 @Column(name="http_status") private Integer httpStatus; @Column(name="response_time_ms",nullable=false) private long responseTimeMs;
 @Column(name="error_message",length=300) private String errorMessage; @Column(name="checked_at",nullable=false) private Instant checkedAt;
 protected MonitorCheck(){} public MonitorCheck(UUID monitorId,String status,Integer httpStatus,long responseTimeMs,String errorMessage){this.id=UUID.randomUUID();this.monitorId=monitorId;this.status=status;this.httpStatus=httpStatus;this.responseTimeMs=responseTimeMs;this.errorMessage=errorMessage;this.checkedAt=Instant.now();}
 public UUID getId(){return id;} public UUID getMonitorId(){return monitorId;} public String getStatus(){return status;} public Integer getHttpStatus(){return httpStatus;} public long getResponseTimeMs(){return responseTimeMs;} public String getErrorMessage(){return errorMessage;} public Instant getCheckedAt(){return checkedAt;}
}
