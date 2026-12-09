package com.apipulse.monitor;

import org.springframework.stereotype.Component; import java.net.*; import java.util.Locale;
@Component
public class MonitorUrlPolicy {
 public URI validate(String raw) {
  try {
   URI uri=URI.create(raw.trim()).normalize(); String scheme=uri.getScheme(); String host=uri.getHost();
   if(uri.getUserInfo()!=null || host==null || !("http".equalsIgnoreCase(scheme)||"https".equalsIgnoreCase(scheme))) throw new IllegalArgumentException("Only public HTTP/HTTPS URLs are allowed");
   String h=host.toLowerCase(Locale.ROOT); if(h.equals("localhost")||h.endsWith(".localhost")||h.endsWith(".local")||h.endsWith(".internal")||h.matches("[0-9.]+")||h.contains(":")) throw new IllegalArgumentException("IP literals and local hostnames are not allowed");
   for(InetAddress address:InetAddress.getAllByName(h)) if(!isPublic(address)) throw new IllegalArgumentException("The hostname resolves to a non-public address");
   return uri;
  } catch(UnknownHostException|IllegalArgumentException ex){ if(ex instanceof IllegalArgumentException ia) throw ia; throw new IllegalArgumentException("Hostname could not be resolved"); }
 }
 private boolean isPublic(InetAddress a){
  if(a.isAnyLocalAddress()||a.isLoopbackAddress()||a.isLinkLocalAddress()||a.isSiteLocalAddress()||a.isMulticastAddress()) return false;
  byte[] b=a.getAddress();
  if(a instanceof Inet6Address){int first=b[0]&255; return first!=0xfc && first!=0xfd && first!=0xff && !(first==0x20&&(b[1]&255)==0x01&&(b[2]&255)==0x0d&&(b[3]&255)==0xb8) && !a.isSiteLocalAddress();}
  if(b.length==4){int x=b[0]&255,y=b[1]&255,z=b[2]&255;
   if(x==0||x==10||x==127||x>=224) return false;
   if(x==100&&y>=64&&y<=127) return false;
   if(x==169&&y==254) return false;
   if(x==172&&y>=16&&y<=31) return false;
   if(x==192&&(y==168||y==0||y==2||y==88)) return false;
   if(x==198&&(y==18||y==19||y==51)) return false;
   if(x==203&&y==0&&z==113) return false;
  }
  return true;
 }
}
