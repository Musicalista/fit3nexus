package org.fit3.nexus;
public class SimpleStatusTests {
 public static void main(String[] a){String[][] cases={{"BLE GATT status: 0","still has to be"},{"F3X installed and full read-back checked","installed and checked"},{"Install not confirmed: IOException","Do not open"},{"Imported locally: SHA-256","Nothing was installed"},{"Bluetooth off","Turn on"},{"No paired Fit3","No watch found"},{"Failed 0x1234","could not be finished"},{"SAP abc123","Advanced options"}};for(String[] c:cases)if(!SimpleStatus.describe(c[0]).contains(c[1]))throw new AssertionError(c[0]);System.out.println("SimpleStatus: 8 checks passed");}
}
