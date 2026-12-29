package com.fehprado.launcher;

import java.nio.file.*;
import java.util.*;

/**
 * Descobre, pela pasta mods, qual launcher a pessoa usa e como pedir a ele que abra aquela instância.
 * Quem entra na conta é sempre o launcher da pessoa. O Origens nunca vê conta nem senha.
 */
record Outros(String nome,Path onde,List<List<String>> comandos){
    /** Nulo quando não reconhece. */
    static Outros de(Path mods,Path casa,boolean windows,String java){
        var jogo=mods.toAbsolutePath().normalize().getParent();if(jogo==null)return null;
        // ATLauncher: <launcher>/instances/<instância>/mods
        var raiz=instancias(jogo);
        if(raiz!=null&&Files.isRegularFile(jogo.resolve("instance.json"))&&(Files.isRegularFile(raiz.resolve("ATLauncher.jar"))||Files.isRegularFile(raiz.resolve("ATLauncher.exe")))){
            var pede=List.of("--launch",jogo.getFileName().toString(),"--close-launcher");var l=new ArrayList<List<String>>();
            if(windows&&Files.isRegularFile(raiz.resolve("ATLauncher.exe")))l.add(junta(List.of(raiz.resolve("ATLauncher.exe").toString()),pede));
            if(!windows&&raiz.equals(casa.resolve(".local/share/atlauncher")))l.add(junta(List.of("atlauncher"),pede));
            if(Files.isRegularFile(raiz.resolve("ATLauncher.jar")))l.add(junta(List.of(java,"-jar",raiz.resolve("ATLauncher.jar").toString()),pede));
            return new Outros("ATLauncher",raiz,l);
        }
        // Prism e MultiMC: <dados>/instances/<instância>/minecraft/mods, ou .minecraft/mods
        var inst=jogo.getParent();raiz=inst==null?null:instancias(inst);
        if(raiz!=null&&Files.isRegularFile(inst.resolve("instance.cfg"))){
            boolean multi=Files.isRegularFile(raiz.resolve("multimc.cfg"));var n=multi?"MultiMC":"Prism Launcher";
            var pede=List.of("--dir",raiz.toString(),"--launch",inst.getFileName().toString());var l=new ArrayList<List<String>>();
            for(var p:multi?List.of(raiz.resolve("MultiMC.exe"),raiz.resolve("MultiMC")):List.of(raiz.resolve("prismlauncher.exe"),raiz.resolve("PrismLauncher"),casa.resolve("AppData/Local/Programs/PrismLauncher/prismlauncher.exe")))
                if(Files.isRegularFile(p)&&windows==p.toString().endsWith(".exe"))l.add(junta(List.of(p.toString()),pede));
            if(!windows){
                if(raiz.toString().contains("/.var/app/org.prismlauncher.PrismLauncher/"))l.add(List.of("flatpak","run","org.prismlauncher.PrismLauncher","--launch",inst.getFileName().toString()));
                else l.add(junta(List.of(multi?"multimc":"prismlauncher"),pede));
            }
            return l.isEmpty()?null:new Outros(n,raiz,l);
        }
        return null;
    }
    private static Path instancias(Path instancia){var p=instancia.getParent();return p!=null&&p.getFileName()!=null&&p.getFileName().toString().equalsIgnoreCase("instances")?p.getParent():null;}
    private static List<String> junta(List<String> a,List<String> b){var l=new ArrayList<>(a);l.addAll(b);return l;}
    /** O programa que a pessoa escolheu. Só abre: ali ela mesma aperta para jogar. */
    static List<String> programa(Path p,boolean windows,String java){
        var n=p.getFileName().toString().toLowerCase(Locale.ROOT);
        return n.endsWith(".jar")?List.of(java,"-jar",p.toString()):windows&&n.endsWith(".lnk")?List.of("explorer.exe",p.toString()):List.of(p.toString());
    }
}
