package com.apipulse.monitor;

import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="monitors")
public class Monitor {
 @Id private UUID id; @Column(name="user_id",nullable=false) private UUID userId; @Column(nullable=false,length=100) private String name;
 @Column(nullable=false,length=2048) private String url; @Column(name="interval_seconds",nullable=false) private int intervalSeconds;
 @Column(nullable=false) private boolean active; @Column(name="created_at",nullable=false) private Instant createdAt; @Column(name="updated_at",nullable=false) private Instant updatedAt;
 protected Monitor(){}
 public Monitor(UUID userId,String name,String url,int intervalSeconds){this.id=UUID.randomUUID();this.userId=userId;this.name=name;this.url=url;this.intervalSeconds=intervalSeconds;this.active=true;this.createdAt=Instant.now();this.updatedAt=this.createdAt;}
 public UUID getId(){return id;} public UUID getUserId(){return userId;} public String getName(){return name;} public String getUrl(){return url;} public int getIntervalSeconds(){return intervalSeconds;} public boolean isActive(){return active;} public Instant getCreatedAt(){return createdAt;}
 public void update(String name,String url,int intervalSeconds,boolean active){this.name=name;this.url=url;this.intervalSeconds=intervalSeconds;this.active=active;this.updatedAt=Instant.now();}
}
