package org.fit3.nexus;
import java.util.regex.*;
/** Export only recognized diagnostic fields, never raw messages or device identifiers. */
final class DiagnosticReport {
 static String field(String text,String pattern){Matcher m=Pattern.compile(pattern).matcher(text==null?"":text);return m.find()?m.group(1):"not confirmed";}
 static String summary(String text){return "Firmware: "+field(text,"(?m)^Reported firmware: (R390[A-Z0-9]{8,14})$")+"\nBattery: "+field(text,"(?m)^Battery: (100%|[0-9]{1,2}%)(?:\\s|$)");}
 static String make(String text,int api){return "Fit3 Nexus 0.23 • Android API "+api+"\n"+summary(text)+"\nData from the last query, not live state. No identifier or message included.";}
}
