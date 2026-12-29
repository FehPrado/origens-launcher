package com.fehprado.launcher;

import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/** Testa o launcher inteiro em pastas provisórias, com arquivos de mentira, e fotografa cada tela. */
public final class Teste {
    static int falhas,certos;static Path raiz,fonte;static String neo,modA,modB;
    static void ok(boolean b,String o){System.out.println((b?"OK    ":"FALHA ")+o);if(b)certos++;else falhas++;}
    interface Faz{void faz() throws Exception;}
    static void recusa(Faz f,String parte,String o){try{f.faz();ok(false,o+" (não recusou)");}catch(Aviso|IllegalArgumentException e){ok(e.getMessage().contains(parte),o+": "+e.getMessage());}catch(Exception e){ok(false,o+": "+e);}}
    static String peca(String v,Path p,String sha) throws IOException{return "{\"versao\":\""+v+"\",\"url\":\""+p.toUri()+"\",\"sha256\":\""+sha+"\",\"tamanho\":"+Files.size(p)+"}";}
    static void publica(String v,Path p,String sha) throws IOException{
        Files.writeString(fonte,"{\"formato\":1,\"minecraft\":\"26.4.1\",\"neoforge\":"+peca("26.4.1.3-beta",Path.of(neo),Motor.sha(Path.of(neo)))+",\"origens\":"+peca(v,p,sha)
            +",\"novidades\":[\"O botão Entrar no Origens leva direto ao servidor.\",\"Grupo de até seis amigos, com a vida e a direção de cada um.\",\"Os Salões de Auren, a primeira masmorra.\",\"A Noite do Eclipse muda o mundo por uma noite.\"],\"discord\":\"https://discord.gg/g4EA3fCRra\"}");
    }
    static Motor motor(Path mc,Path da){return new Motor(mc,da,fonte.toUri());}
    static final Motor.Progresso NADA=(a,b,c)->{};
    static final String PERFIS="{\n  \"profiles\" : {\n    \"meu\" : {\n      \"name\" : \"Mundo da Ação \\u2728\",\n      \"lastVersionId\" : \"latest-release\",\n      \"javaArgs\" : \"-Xmx3G\"\n    }\n  },\n  \"settings\" : {\n    \"keepLauncherOpen\" : true,\n    \"numero\" : 12345678901234567890\n  },\n  \"version\" : 4\n}\n";

    public static void main(String[] a) throws Exception{
        neo=Path.of(a[0]).toAbsolutePath().toString();raiz=Files.createTempDirectory(Path.of(a[1]).toAbsolutePath(),"teste com espaço é ção ");fonte=raiz.resolve("versao.json");System.setProperty("origens.aberto","false");
        var m1=raiz.resolve("mod1.jar");Files.write(m1,new byte[70_000]);var b2=new byte[90_001];new Random(2).nextBytes(b2);var m2=raiz.resolve("mod2.jar");Files.write(m2,b2);modA=Motor.sha(m1);modB=Motor.sha(m2);
        json();
        publica("0.28.2",m1,modA);
        var mc=raiz.resolve(".minecraft");var da=raiz.resolve("dados");var m=motor(mc,da);m.procurar();
        ok(!m.olhar().minecraft(),"sem o launcher oficial, avisa");recusa(()->m.instalar(NADA),"Abra o launcher","e não instala nada");
        Files.createDirectories(mc.resolve("mods"));Files.createDirectories(mc.resolve("saves/Meu Mundo"));Files.writeString(mc.resolve("launcher_profiles.json"),PERFIS);
        Files.writeString(mc.resolve("mods/outro-mod.jar"),"x");Files.writeString(mc.resolve("mods/origens-0.1.0.jar"),"antigo da pessoa");Files.writeString(mc.resolve("saves/Meu Mundo/level.dat"),"mundo");
        ok(m.olhar().minecraft()&&!m.olhar().neoforge()&&!m.olhar().origens(),"com ele, falta o resto");
        System.setProperty("origens.aberto","true");recusa(()->m.instalar(NADA),"Feche o launcher","com o launcher oficial aberto, espera");System.setProperty("origens.aberto","false");
        Files.writeString(mc.resolve("falhe"),"");recusa(()->m.instalar(NADA),"não instalou","instalador que falha é avisado");ok(!m.olhar().neoforge(),"e não conta como instalado");Files.move(mc.resolve("falhe"),raiz.resolve("falhe"));
        var passos=new LinkedHashSet<String>();m.instalar((o,f,t)->passos.add(o));ok(m.olhar().pronta(),"instalou tudo "+passos);
        ok(Files.readString(mc.resolve("mods/origens-0.1.0.jar")).equals("antigo da pessoa")&&Files.exists(mc.resolve("mods/outro-mod.jar"))&&Files.readString(mc.resolve("saves/Meu Mundo/level.dat")).equals("mundo"),"mods e mundos da pessoa intactos");
        var p=Json.objeto(Files.readString(mc.resolve("launcher_profiles.json")));var ps=(Map<?,?>)p.get("profiles");var o=(Map<?,?>)ps.get("origens");
        ok(ps.get("meu").equals(((Map<?,?>)Json.objeto(PERFIS).get("profiles")).get("meu"))&&p.get("settings").equals(Json.objeto(PERFIS).get("settings"))&&p.get("version").equals(Json.objeto(PERFIS).get("version")),"os outros perfis voltaram iguais");
        ok("neoforge-26.4.1.3-beta".equals(o.get("lastVersionId"))&&da.resolve("jogo").toString().equals(o.get("gameDir"))&&o.get("icon").toString().startsWith("data:image/png;base64,"),"perfil Origens com pasta própria");
        ok(Files.readString(da.resolve("perfis-antes/launcher_profiles.json")).equals(PERFIS),"cópia dos perfis de antes");
        // Atualização.
        publica("0.29.0",m2,modB);m.procurar();ok(!m.olhar().origens()&&"0.28.2".equals(m.olhar().antes()),"vê a versão nova");
        publica("0.29.0",m2,modA);m.procurar();recusa(()->m.instalar(NADA),"não confere","arquivo adulterado é recusado");
        ok(nomes(da.resolve("jogo/mods")).equals(List.of("origens-0.28.2.jar")),"e a versão antiga continua no lugar");
        publica("0.29.0",m2,modB);m.procurar();m.instalar(NADA);ok(nomes(da.resolve("jogo/mods")).equals(List.of("origens-0.29.0.jar"))&&nomes(da.resolve("anterior")).equals(List.of("origens-0.28.2.jar")),"atualizou, com uma versão só na pasta e a anterior guardada");
        // Sem internet.
        Files.move(fonte,raiz.resolve("sumiu"));var s=motor(mc,da);s.procurar();ok(s.semInternet()&&s.olhar().pronta(),"sem internet, ainda dá para jogar");
        recusa(()->motor(raiz.resolve("nada"),raiz.resolve("nada2")).procurar(),"Confira a internet","sem internet na primeira vez, explica");Files.move(raiz.resolve("sumiu"),fonte);
        // Outro launcher.
        var ou=raiz.resolve("Outro Launcher/mods");Files.createDirectories(ou);Files.writeString(ou.resolve("origens-0.28.0.jar"),"v");Files.writeString(ou.resolve("mapa.jar"),"m");
        var x=motor(raiz.resolve("sem-minecraft"),raiz.resolve("dados2"));x.pasta=ou.toString();x.guardar();var y=motor(raiz.resolve("sem-minecraft"),raiz.resolve("dados2"));y.procurar();
        ok(!y.oficial()&&y.olhar().neoforge()&&"0.28.0".equals(y.olhar().antes()),"outro launcher: só cuida do Origens");y.instalar(NADA);ok(nomes(ou).equals(List.of("mapa.jar","origens-0.29.0.jar"))&&!Files.exists(raiz.resolve("sem-minecraft")),"e troca só o arquivo dele");
        Files.move(ou,raiz.resolve("mudou"));recusa(()->y.instalar(NADA),"não existe mais","pasta que sumiu é avisada");
        // Jogar.
        var marca=raiz.resolve("abriu");boolean w=Motor.windows();var sh=raiz.resolve(w?"launcher.cmd":"launcher.sh");Files.writeString(sh,w?"@echo off\r\ntype nul > \"%~dp0abriu\"\r\n":"#!/bin/sh\ntouch \""+marca+"\"\n");sh.toFile().setExecutable(true);System.setProperty("origens.abrir",sh.toString());
        m.jogar();for(int i=0;i<50&&!Files.exists(marca);i++)Thread.sleep(50);ok(Files.exists(marca),"Jogar abre o launcher oficial");
        outros(raiz,sh,marca);
        System.setProperty("origens.aberto","true");m.memoria=6;recusa(m::jogar,"Feche o launcher","mudou a memória com ele aberto: pede para fechar");System.setProperty("origens.aberto","false");m.jogar();ok(Files.readString(mc.resolve("launcher_profiles.json")).contains("-Xmx6G"),"a memória nova entra no perfil");m.memoria=4;
        // Endereços e versões maliciosos.
        var bom=Files.readString(fonte);
        for(var r:new String[][]{{"\"0.29.0\"","\"../../x\"","versão inválida"},{"\"26.4.1\"","\"a/b\"","versão inválida"},{modB,"abc","sha256"},{m2.toUri().toString(),"http://exemplo.test/x.jar","https"}})recusa(()->Versao.ler(bom.replace(r[0],r[1]),true),r[2],"recusa "+r[1]);
        recusa(()->Versao.ler(bom,false),"https","fora do teste, arquivo local não vale");
        servidor();fotos(mc,da);
        System.out.println("FIM certos="+certos+" falhas="+falhas);System.exit(falhas==0?0:1);
    }
    /** O JOGAR de quem usa outro launcher: reconhece pela pasta e pede a instância certa. */
    static void outros(Path raiz,Path sh,Path marca) throws Exception{
        var casa=raiz.resolve("casa");var at=casa.resolve(".local/share/atlauncher");var am=at.resolve("instances/Meu Jogo/mods");Files.createDirectories(am);Files.writeString(am.resolveSibling("instance.json"),"{}");
        ok(Outros.de(am,casa,false,"java")==null,"instância sem o ATLauncher por perto não vale");Files.writeString(at.resolve("ATLauncher.jar"),"");
        var l=Outros.de(am,casa,false,"java");ok(l!=null&&l.nome().equals("ATLauncher")&&l.comandos().getFirst().equals(List.of("atlauncher","--launch","Meu Jogo","--close-launcher"))&&l.comandos().getLast().getFirst().equals("java"),"ATLauncher no Linux");
        Files.writeString(at.resolve("ATLauncher.exe"),"");ok(Outros.de(am,casa,true,"java").comandos().getFirst().getFirst().endsWith("ATLauncher.exe"),"ATLauncher no Windows");
        var pm=casa.resolve("PrismLauncher/instances/Origens/minecraft/mods");Files.createDirectories(pm);Files.writeString(pm.getParent().resolveSibling("instance.cfg"),"");
        var q=Outros.de(pm,casa,false,"java");ok(q!=null&&q.nome().equals("Prism Launcher")&&q.comandos().getFirst().getFirst().equals("prismlauncher")&&q.comandos().getFirst().getLast().equals("Origens"),"Prism");
        ok(Outros.de(raiz.resolve("qualquer/mods"),casa,false,"java")==null,"launcher desconhecido");
        var d=raiz.resolve("dados3");var m=motor(raiz.resolve("sem-minecraft"),d);m.pasta=raiz.resolve("qualquer/mods").toString();ok(!m.sabeAbrir(),"pede o programa");recusa(m::jogar,"Escolha em Configurações","sem programa, explica");
        Files.delete(marca);m.programa=sh.toString();m.guardar();m=motor(raiz.resolve("sem-minecraft"),d);ok(m.sabeAbrir()&&m.quemAbre().equals("launcher"),"lembra o programa escolhido");
        m.jogar();for(int i=0;i<50&&!Files.exists(marca);i++)Thread.sleep(50);ok(Files.exists(marca),"Jogar abre o programa escolhido");
        m.programa=raiz.resolve("nao-existe").toString();recusa(m::jogar,"não existe mais","programa que sumiu é avisado");
    }
    static List<String> nomes(Path p) throws IOException{try(var l=Files.list(p)){return l.map(q->q.getFileName().toString()).sorted().toList();}}
    static void json(){
        ok(Json.escrever(Json.ler(PERFIS)).equals(PERFIS.replace("\\u2728","✨")),"JSON vai e volta igual");
        for(var r:List.of("{","{\"a\":}","[1,]","\"a","{} x","[".repeat(200)))try{Json.ler(r);ok(false,"aceitou "+r);}catch(IllegalArgumentException e){certos++;}
    }
    static void servidor() throws Exception{
        try(var s=new ServerSocket(0,1,InetAddress.getLoopbackAddress())){
            Thread.ofVirtual().start(()->{try(var c=s.accept()){c.getInputStream().read(new byte[64]);var t="{\"players\":{\"max\":15,\"online\":7}}".getBytes();var o=c.getOutputStream();o.write(t.length+2);o.write(0);o.write(t.length);o.write(t);o.flush();}catch(IOException e){e.printStackTrace();}});
            ok(Motor.jogando("127.0.0.1:"+s.getLocalPort())==7,"conta quantos estão no servidor");
        }
        ok(Motor.jogando("127.0.0.1:1")==-1,"servidor fechado não trava");
    }
    static void foto(Tela t,String n) throws Exception{
        SwingUtilities.invokeAndWait(()->{
            t.montar();t.setSize(Tela.L,Tela.A);var i=new BufferedImage(Tela.L*2,Tela.A*2,BufferedImage.TYPE_INT_RGB);var g=i.createGraphics();g.scale(2,2);t.paint(g);g.dispose();
            try{ImageIO.write(i,"png",new File("fotos",n+".png"));}catch(IOException e){throw new UncheckedIOException(e);}
        });
    }
    static void fotos(Path mc,Path da) throws Exception{
        new File("fotos").mkdirs();var m=motor(mc,da);m.procurar();var t=new Tela(m,new Tela.Janela(){public void fechar(){}public void diminuir(){}});
        t.situacao=m.olhar();t.estado=Tela.Estado.PRONTA;t.jogando=7;foto(t,"1-pronta");
        t.estado=Tela.Estado.TRABALHANDO;t.passo="Baixando o Origens 0.29.0";t.feito=5_500_000;t.total=8_900_000;foto(t,"2-baixando");
        t.estado=Tela.Estado.INSTALAR;t.situacao=new Motor.Situacao(true,false,false,null);t.jogando=0;foto(t,"3-instalar");
        t.estado=Tela.Estado.SEM_MINECRAFT;foto(t,"4-sem-minecraft");
        t.estado=Tela.Estado.ERRO;t.erro="O arquivo baixado não confere com o original, então não usei. Tente de novo mais tarde.";foto(t,"5-erro");
        t.estado=Tela.Estado.PRONTA;t.situacao=m.olhar();t.vista=Tela.Vista.NOVIDADES;foto(t,"6-novidades");t.vista=Tela.Vista.CONFIGURACOES;foto(t,"7-configuracoes");
        m.pasta="/home/fulano/.local/share/outrolauncher/instances/Origens/mods";foto(t,"8-outra-pasta");t.vista=Tela.Vista.INICIO;t.situacao=new Motor.Situacao(true,true,true,null);t.jogando=-1;foto(t,"9-outro-launcher");m.programa="/opt/MeuLauncher.AppImage";foto(t,"10-programa");t.vista=Tela.Vista.CONFIGURACOES;foto(t,"11-configurar-programa");m.pasta=m.programa="";
    }
}
