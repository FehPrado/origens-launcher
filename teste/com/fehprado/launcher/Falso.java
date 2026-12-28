package com.fehprado.launcher;
import java.nio.file.*;
/** Um "instalador do NeoForge" de mentira: aceita o mesmo comando e deixa o mesmo rastro, sem internet. */
public final class Falso{
    public static void main(String[] a) throws Exception{
        if(a.length!=2||!a[0].equals("--install-client"))System.exit(3);
        var mc=Path.of(a[1]);if(!Files.exists(mc.resolve("launcher_profiles.json")))System.exit(2);
        if(Files.exists(mc.resolve("falhe")))System.exit(1);
        var d=mc.resolve("versions/neoforge-26.4.1.3-beta");Files.createDirectories(d);Files.writeString(d.resolve("neoforge-26.4.1.3-beta.json"),"{}");
    }
}
