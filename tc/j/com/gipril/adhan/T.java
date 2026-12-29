package com.gipril.adhan;
import java.util.*;
class T { public static void main(String[] a){ Scanner s=new Scanner(System.in); s.useLocale(Locale.US); while(s.hasNextDouble()){ double la=s.nextDouble(),lo=s.nextDouble(); int y=s.nextInt(),m=s.nextInt(),d=s.nextInt(); StringBuilder b=new StringBuilder(); for(long t:PrayerTimes.compute(la,lo,y,m,d)){Calendar c=Calendar.getInstance(PrayerTimes.TZ);c.setTimeInMillis(t);b.append(c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE)).append(' ');} System.out.println(b);} } }
