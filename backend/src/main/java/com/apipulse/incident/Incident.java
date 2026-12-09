package com.apipulse.incident;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="incidents")
public class Incident {
 @Id private UUID id; @Column(name="monitor_id",nullable=false) private UUID monitorId; @Column(name="started_at",nullable=false) private Instant startedAt;
 @Column(name="resolved_at") private Instant resolvedAt; @Column(length=300) private String cause;
 protected Incident(){} public Incident(UUID monitorId,String cause){this.id=UUID.randomUUID();this.monitorId=monitorId;this.startedAt=Instant.now();this.cause=cause;}
 public UUID getId(){return id;} public UUID getMonitorId(){return monitorId;} public Instant getStartedAt(){return startedAt;} public Instant getResolvedAt(){return resolvedAt;} public String getCause(){return cause;} public void resolve(){this.resolvedAt=Instant.now();}
}
