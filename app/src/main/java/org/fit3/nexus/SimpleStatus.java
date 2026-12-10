package org.fit3.nexus;
import java.util.Locale;
final class SimpleStatus {
 static String describe(String raw){
  String s=raw==null?"":raw.toLowerCase(Locale.ROOT);
  if(s.startsWith("looking for a free slot:")||s.startsWith("slot found")||s.equals("no free slot on the watch")||s.equals("app already installed")||s.equals("install in progress")||s.equals("choose an app from the library first"))return raw;
  if(s.contains("install not confirmed")||s.contains("read-back mismatch"))return "The install could not be confirmed. Do not open the app on the watch. See Advanced options.";
  if(s.contains("fail")||s.contains("refused")||s.contains("exception")||s.contains("error")||s.contains("mismatch"))return "The operation could not be finished. See the details in Settings > Advanced options.";
  if(s.contains("f3x installed and full read-back checked"))return "App installed and checked.";
  if(s.contains("bluetooth off"))return "Turn on the phone's Bluetooth.";
  if(s.contains("no paired fit3"))return "No watch found. Check pairing in the phone settings.";
  if(s.contains("no active player"))return "Open your music app and try again.";
  if(s.contains("library")&&s.contains("empty"))return "There are no files in the library yet.";
  if(s.contains("imported locally")||s.contains("saved in the local library"))return "File saved on the phone. Nothing was installed on the watch.";
  if(s.contains("export done"))return "Copy saved.";
  if(s.contains("session closed"))return "Connection closed.";
  if(s.contains("status: 0")||s.contains("status=0"))return "The watch answered over Bluetooth. The full session still has to be confirmed.";
  if(s.contains("transferring")||s.contains("negotiating")||s.contains("discovering")||s.contains("connecting"))return "Checking the link with the watch…";
  if(s.contains("no session"))return "No connection checked.";
  return "Details of the last operation are in Settings > Advanced options.";
 }
}
