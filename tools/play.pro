# The Play version only keeps what Home and the Black Hole app really use. Names stay readable, so a crash note still makes sense.
-dontobfuscate
-keepattributes *Annotation*,SourceFile,LineNumberTable
-keep class op.blackhole.Home { public protected *; }
-keep class op.blackhole.Hub { public protected *; }
# The lock screen, the panels and the notifications are not part of this version, so they are never there.
-assumevalues class op.blackhole.Shade { static op.blackhole.Shade live return null; }
-assumevalues class op.blackhole.Notes { static op.blackhole.Notes live return null; }
-assumevalues class op.blackhole.Lock { static op.blackhole.Lock live return null; }
