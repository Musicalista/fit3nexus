package org.fit3.nexus;
import android.service.notification.NotificationListenerService;
public class Notifications extends NotificationListenerService { public static volatile Notifications instance; @Override public void onListenerConnected(){instance=this;} @Override public void onListenerDisconnected(){instance=null;} }
