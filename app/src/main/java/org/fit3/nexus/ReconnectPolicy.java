package org.fit3.nexus;
/** Bounded retry budget for an explicitly started session. */
final class ReconnectPolicy {
 private static final long[] DELAYS={2000,5000,15000};
 private int attempts; private boolean stopped;
 long next(boolean retryable, boolean bonded, boolean enabled){
  if(stopped||!retryable||!bonded||!enabled||attempts>=DELAYS.length)return -1;
  return DELAYS[attempts++];
 }
 void stop(){stopped=true;}
 static boolean retryable(String status){return status!=null&&(status.startsWith("Connection closed:")||status.startsWith("SAP timeout"));}
}
