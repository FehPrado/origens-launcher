package com.fehprado.launcher;
import java.net.URI;
import java.nio.file.*;
/** Pela internet, como na casa de quem joga: baixa o versao.json público, instala o NeoForge de verdade e o Origens numa pasta provisória. */
public final class Real{
    public static void main(String[] a) throws Exception{
        System.setProperty("origens.aberto","false");var r=Files.createTempDirectory(Path.of(a[0]).toAbsolutePath(),"real ");var mc=r.resolve(".minecraft");Files.createDirectories(mc);
        Files.writeString(mc.resolve("launcher_profiles.json"),"{\"profiles\":{},\"version\":3}");
        var m=new Motor(mc,r.resolve("dados"),URI.create(a.length>1?a[1]:Motor.FONTE));m.procurar();if(m.semInternet())throw new IllegalStateException("não leu o versao.json público");
        var ultimo=new String[1];long t=System.currentTimeMillis();
        try{m.instalar((o,f,n)->{if(!o.equals(ultimo[0]))System.out.println(ultimo[0]=o);});}
        finally{var l=r.resolve("dados/neoforge.log");if(Files.exists(l)){var x=Files.readAllLines(l);System.out.println("-- fim do registro do NeoForge");x.subList(Math.max(0,x.size()-6),x.size()).forEach(System.out::println);}}
        if(!m.olhar().pronta())throw new IllegalStateException("ficou pela metade");
        System.out.println("REAL OK "+m.perfilNeo()+" e Origens "+m.versao().origens().versao()+" em "+(System.currentTimeMillis()-t)/1000+" s");
    }
}
