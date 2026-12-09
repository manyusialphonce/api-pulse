package com.apipulse.monitor;
import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
class MonitorUrlPolicyTest {
 private final MonitorUrlPolicy policy=new MonitorUrlPolicy();
 @Test void rejectsLocalhost(){assertThrows(IllegalArgumentException.class,()->policy.validate("http://localhost:8080/health"));}
 @Test void rejectsPrivateIpLiteral(){assertThrows(IllegalArgumentException.class,()->policy.validate("http://127.0.0.1/"));}
 @Test void rejectsUnsupportedScheme(){assertThrows(IllegalArgumentException.class,()->policy.validate("file:///etc/passwd"));}
}
