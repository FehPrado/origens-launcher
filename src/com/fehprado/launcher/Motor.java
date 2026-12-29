package com.fehprado.launcher;

import java.io.*;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Instala e atualiza. Regras: só escreve na pasta do Origens, no perfil "Origens" do launcher oficial e, se a pessoa pedir, na pasta mods que ela
 * escolheu. Nunca lê conta nem senha, nunca apaga mundos ou mods dos outros, e nada entra no lugar sem conferir o SHA-256.
 */
final class Motor {
    static final String VERSAO="1.1.0";
    /** O endereço público ainda não existe. Até lá, os testes usam -Dorigens.fonte. */
    static final String FONTE="https://raw.githubusercontent.com/FehPrado/origens-launcher/main/versao.json";
    private static final Pattern MOD=Pattern.compile("origens-\\d[0-9A-Za-z.+-]*\\.jar",Pattern.CASE_INSENSITIVE);
    interface Progresso{void passo(String o,long feito,long total);}
    record Situacao(boolean minecraft,boolean neoforge,boolean origens,String antes){
        boolean pronta(){return minecraft&&neoforge&&origens;}
    }

    final Path mc,dados;final URI fonte;final boolean local;
    private final HttpClient rede=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private Versao versao;private boolean semInternet;
    /** Vazio: launcher oficial. Senão, a pasta mods de outro launcher. */
    String pasta="";int memoria=4;
    /** O programa que a pessoa apontou, quando o Origens não reconhece o launcher dela. */
    String programa="";

    Motor(Path mc,Path dados,URI fonte){
        this.mc=mc;this.dados=dados;this.fonte=fonte;local="file".equals(fonte.getScheme());
        if(!local&&!"https".equals(fonte.getScheme()))throw new IllegalArgumentException("fonte sem https");
        try{
            var c=Json.objeto(Files.readString(dados.resolve("config.json")));
            if(c.get("pasta") instanceof String s)pasta=s;if(c.get("programa") instanceof String s)programa=s;if(c.get("memoria") instanceof BigDecimal m)memoria=Math.clamp(m.intValue(),2,16);
        }catch(IOException|IllegalArgumentException e){/* Primeira vez, ou arquivo estragado: vale o padrão. */}
    }
    static Motor daqui(){
        var casa=Path.of(System.getProperty("user.home"));Path mc,da;
        if(windows()){var a=System.getenv("APPDATA");var r=a==null?casa.resolve("AppData/Roaming"):Path.of(a);mc=r.resolve(".minecraft");da=r.resolve(".origens");}
        else if(mac()){var r=casa.resolve("Library/Application Support");mc=r.resolve("minecraft");da=r.resolve("origens");}
        else{mc=casa.resolve(".minecraft");da=casa.resolve(".origens");}
        return new Motor(Path.of(System.getProperty("origens.mc",mc.toString())),Path.of(System.getProperty("origens.dados",da.toString())),URI.create(System.getProperty("origens.fonte",FONTE)));
    }
    static boolean windows(){return System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows");}
    static boolean mac(){return System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("mac");}
    Versao versao(){return versao;}
    boolean semInternet(){return semInternet;}
    boolean oficial(){return pasta.isBlank();}
    Path jogo(){return dados.resolve("jogo");}
    Path mods(){return oficial()?jogo().resolve("mods"):Path.of(pasta);}
    void guardar() throws Aviso{
        var m=new LinkedHashMap<String,Object>();m.put("pasta",pasta);if(!programa.isBlank())m.put("programa",programa);m.put("memoria",new BigDecimal(memoria));
        try{gravar(dados.resolve("config.json"),Json.escrever(m));}catch(IOException e){throw new Aviso("Não consegui guardar as configurações.",e);}
    }

    /** Busca o versao.json. Sem internet, vale o último que chegou. */
    void procurar() throws Aviso{
        var guardado=dados.resolve("versao.json");semInternet=false;String t;
        try{
            if(local)t=Files.readString(Path.of(fonte));
            else{
                var r=rede.send(HttpRequest.newBuilder(fonte).timeout(Duration.ofSeconds(20)).header("Cache-Control","no-cache").build(),HttpResponse.BodyHandlers.ofInputStream());
                try(var i=r.body()){if(r.statusCode()!=200)throw new IOException("resposta "+r.statusCode());var b=i.readNBytes(256_001);if(b.length>256_000)throw new IOException("grande demais");t=new String(b,StandardCharsets.UTF_8);}
            }
            versao=Versao.ler(t,local);gravar(guardado,t);return;
        }catch(InterruptedException e){Thread.currentThread().interrupt();throw new Aviso("Cancelado.");}
        catch(IOException|IllegalArgumentException e){semInternet=true;}
        try{versao=Versao.ler(Files.readString(guardado),local);}
        catch(IOException|IllegalArgumentException e){throw new Aviso("Não consegui falar com o Origens. Confira a internet e tente de novo.",e);}
    }

    String perfilNeo(){return "neoforge-"+versao.neoforge().versao();}
    private List<Path> perfis(){return java.util.stream.Stream.of("launcher_profiles.json","launcher_profiles_microsoft_store.json").map(mc::resolve).filter(Files::isRegularFile).toList();}
    Situacao olhar() throws Aviso{
        boolean m=!oficial()||!perfis().isEmpty(),n=!oficial();
        if(!n)try{
            // Só conta como instalado o que o instalador terminou, e não uma pasta deixada pela metade.
            n=Files.isRegularFile(mc.resolve("versions").resolve(perfilNeo()).resolve(perfilNeo()+".json"))&&Files.readString(dados.resolve("neoforge.txt")).strip().equals(perfilNeo());
        }catch(IOException e){/* Ainda não instalou. */}
        var nossos=nossos();var certo=mods().resolve(arquivo());String antes=null;
        for(var p:nossos)if(!p.equals(certo))antes=p.getFileName().toString().replaceAll("(?i)^origens-|\\.jar$","");
        try{return new Situacao(m,n,nossos.size()==1&&nossos.getFirst().equals(certo)&&Files.size(certo)==versao.origens().tamanho()&&sha(certo).equals(versao.origens().sha256()),antes);}
        catch(IOException e){throw new Aviso("Não consegui ler a pasta mods.",e);}
    }
    private String arquivo(){return "origens-"+versao.origens().versao()+".jar";}
    private List<Path> nossos() throws Aviso{
        if(!Files.isDirectory(mods()))return List.of();
        try(var l=Files.list(mods())){return l.filter(p->MOD.matcher(p.getFileName().toString()).matches()&&Files.isRegularFile(p)).sorted().toList();}
        catch(IOException e){throw new Aviso("Não consegui ler a pasta mods.",e);}
    }

    void instalar(Progresso p) throws Aviso{
        var s=olhar();
        if(!s.minecraft)throw new Aviso("Abra o launcher do Minecraft uma vez e volte aqui.");
        if(!oficial()&&!Files.isDirectory(mods()))throw new Aviso("A pasta escolhida não existe mais. Escolha outra em Configurações.");
        if(!s.neoforge)neoforge(p);
        if(!s.origens)origens(p);
        if(oficial()){p.passo("Preparando o perfil",0,0);if(launcherAberto()&&!perfilCerto())throw new Aviso("Feche o launcher do Minecraft e tente de novo.");perfil();}
        if(!olhar().pronta())throw new Aviso("Algo ficou pela metade. Tente de novo.");
    }
    private void neoforge(Progresso p) throws Aviso{
        if(launcherAberto())throw new Aviso("Feche o launcher do Minecraft e tente de novo.");
        var v=versao.neoforge();var d=dados.resolve("baixando");var jar=d.resolve("neoforge-"+v.versao()+"-instalador.jar");
        baixar(v,jar,"Baixando o NeoForge",p);p.passo("Instalando o NeoForge",0,0);
        try{
            var log=dados.resolve("neoforge.log");
            var q=new ProcessBuilder(java(),"-jar",jar.toString(),"--install-client",mc.toString()).directory(d.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
            boolean ok;try{ok=q.waitFor(25,TimeUnit.MINUTES);}catch(InterruptedException e){q.destroy();Thread.currentThread().interrupt();throw new Aviso("Cancelado.");}
            if(!ok){q.destroyForcibly();throw new Aviso("O NeoForge demorou demais. Confira a internet e tente de novo.");}
            if(q.exitValue()!=0||!Files.isRegularFile(mc.resolve("versions").resolve(perfilNeo()).resolve(perfilNeo()+".json")))throw new Aviso("O NeoForge não instalou. O motivo está em "+log+".");
            gravar(dados.resolve("neoforge.txt"),perfilNeo()+"\n");Files.deleteIfExists(jar);
        }catch(IOException e){throw new Aviso("Não consegui abrir o instalador do NeoForge.",e);}
    }
    private static String java(){
        var b=Path.of(System.getProperty("java.home"),"bin");
        for(var n:List.of("javaw.exe","java.exe","java"))if(Files.isRegularFile(b.resolve(n)))return b.resolve(n).toString();
        return "java";
    }
    private void origens(Progresso p) throws Aviso{
        var novo=dados.resolve("baixando").resolve(arquivo());baixar(versao.origens(),novo,"Baixando o Origens "+versao.origens().versao(),p);
        var guardados=new LinkedHashMap<Path,Path>();
        try{
            // O antigo sai primeiro, mas fica guardado: dois Origens na mesma pasta não abrem, e se algo falhar ele volta.
            var velhos=dados.resolve("anterior");Files.createDirectories(velhos);Files.createDirectories(mods());
            for(var a:nossos()){var g=velhos.resolve(a.getFileName());mover(a,g);guardados.put(a,g);}
            mover(novo,mods().resolve(arquivo()));
            // Só a última versão anterior fica guardada.
            try(var l=Files.list(velhos)){for(var x:l.filter(x->MOD.matcher(x.getFileName().toString()).matches()&&!guardados.isEmpty()&&!guardados.containsValue(x)).toList())Files.deleteIfExists(x);}
        }catch(IOException e){
            for(var g:guardados.entrySet())try{if(!Files.exists(g.getKey()))mover(g.getValue(),g.getKey());}catch(IOException x){e.addSuppressed(x);}
            throw new Aviso("Não consegui trocar o arquivo do Origens. Feche o Minecraft e tente de novo.",e);
        }
    }
    private static void mover(Path a,Path b) throws IOException{Files.move(a,b,StandardCopyOption.REPLACE_EXISTING);}
    /** Baixa para um arquivo provisório, conferindo tamanho e SHA-256 no caminho. Só o que confere ganha o nome final. */
    private void baixar(Versao.Arquivo a,Path para,String nome,Progresso p) throws Aviso{
        var parte=para.resolveSibling(para.getFileName()+".parte");
        try{
            Files.createDirectories(para.getParent());
            if(Files.isRegularFile(para)&&Files.size(para)==a.tamanho()&&sha(para).equals(a.sha256()))return;
            InputStream de;
            if("file".equals(a.de().getScheme()))de=Files.newInputStream(Path.of(a.de()));
            else{var r=rede.send(HttpRequest.newBuilder(a.de()).timeout(Duration.ofSeconds(60)).build(),HttpResponse.BodyHandlers.ofInputStream());de=r.body();if(r.statusCode()!=200){de.close();throw new IOException("resposta "+r.statusCode());}}
            var m=digest();long n=0;p.passo(nome,0,a.tamanho());
            try(de;var o=Files.newOutputStream(parte)){
                var b=new byte[65536];for(int k;(k=de.read(b))>0;){n+=k;if(n>a.tamanho())break;m.update(b,0,k);o.write(b,0,k);p.passo(nome,n,a.tamanho());}
            }
            if(n!=a.tamanho()||!HexFormat.of().formatHex(m.digest()).equals(a.sha256())){Files.deleteIfExists(parte);throw new Aviso("O arquivo baixado não confere com o original, então não usei. Tente de novo mais tarde.");}
            mover(parte,para);
        }catch(InterruptedException e){Thread.currentThread().interrupt();throw new Aviso("Cancelado.");}
        catch(IOException e){throw new Aviso("O download parou. Confira a internet e tente de novo.",e);}
    }
    private static MessageDigest digest(){try{return MessageDigest.getInstance("SHA-256");}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
    static String sha(Path p) throws IOException{
        var m=digest();try(var i=Files.newInputStream(p)){var b=new byte[65536];for(int k;(k=i.read(b))>0;)m.update(b,0,k);}return HexFormat.of().formatHex(m.digest());
    }
    private static void gravar(Path p,String t) throws IOException{
        Files.createDirectories(p.getParent());var x=p.resolveSibling(p.getFileName()+".novo");Files.writeString(x,t);
        try{Files.move(x,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){mover(x,p);}
    }

    private String java_args(){return "-Xmx"+memoria+"G -XX:+UseG1GC";}
    private boolean perfilCerto(){
        var l=perfis();if(l.isEmpty())return false;
        for(var f:l)try{
            if(!(Json.objeto(Files.readString(f)).get("profiles") instanceof Map<?,?> ps)||!(ps.get("origens") instanceof Map<?,?> e)||!perfilNeo().equals(e.get("lastVersionId"))||!jogo().toString().equals(e.get("gameDir"))||!java_args().equals(e.get("javaArgs")))return false;
        }catch(IOException|IllegalArgumentException e){return false;}
        return true;
    }
    /** Cria ou atualiza só o perfil "Origens". Os outros voltam para o arquivo como estavam. */
    @SuppressWarnings("unchecked") private void perfil() throws Aviso{
        var agora=Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MILLIS).toString();
        for(var f:perfis())try{
            var t=Files.readString(f);var m=Json.objeto(t);
            if(!(m.get("profiles") instanceof Map<?,?>))m.put("profiles",new LinkedHashMap<String,Object>());
            var ps=(Map<String,Object>)m.get("profiles");var e=ps.get("origens") instanceof Map<?,?> x?(Map<String,Object>)x:new LinkedHashMap<String,Object>();
            e.putIfAbsent("created",agora);e.put("name","Origens");e.put("type","custom");e.put("icon",icone());e.put("lastUsed",agora);e.put("lastVersionId",perfilNeo());e.put("gameDir",jogo().toString());e.put("javaArgs",java_args());
            ps.put("origens",e);
            var copia=dados.resolve("perfis-antes").resolve(f.getFileName());if(!Files.exists(copia)){Files.createDirectories(copia.getParent());Files.writeString(copia,t);}
            Files.createDirectories(jogo());gravar(f,Json.escrever(m));
        }catch(IOException|IllegalArgumentException e){throw new Aviso("Não consegui criar o perfil no launcher do Minecraft.",e);}
    }
    private static String icone() throws IOException{try(var i=Motor.class.getResourceAsStream("/icone-128.png")){return "data:image/png;base64,"+Base64.getEncoder().encodeToString(i.readAllBytes());}}
    static boolean launcherAberto(){
        if(System.getProperty("origens.aberto")!=null)return Boolean.getBoolean("origens.aberto");
        return ProcessHandle.allProcesses().map(q->q.info().command().orElse("").replace('\\','/')).anyMatch(c->c.endsWith("/MinecraftLauncher.exe")||c.endsWith("/Minecraft Launcher/Content/Minecraft.exe")||c.endsWith("/minecraft-launcher"));
    }

    Outros outros(){return oficial()?null:Outros.de(mods(),Path.of(System.getProperty("user.home")),windows(),java());}
    /** Falso quando a pessoa ainda precisa apontar o programa do launcher dela. */
    boolean sabeAbrir(){return oficial()||!programa.isBlank()||outros()!=null;}
    /** O launcher que o botão JOGAR abre, para mostrar na tela. */
    String quemAbre(){
        if(!programa.isBlank())return Path.of(programa).getFileName().toString().replaceAll("(?i)\\.(exe|lnk|jar|appimage|cmd|sh)$","");
        var o=outros();return o==null?"":o.nome();
    }
    private void jogarPorOutro() throws Aviso{
        List<List<String>> l;Path onde;
        if(!programa.isBlank()){var p=Path.of(programa);if(!Files.isRegularFile(p))throw new Aviso("O programa escolhido não existe mais. Escolha outro em Configurações.");l=List.of(Outros.programa(p,windows(),java()));onde=p.getParent();}
        else{var o=outros();if(o==null)throw new Aviso("Escolha em Configurações o programa do seu launcher.");l=o.comandos();onde=o.onde();}
        if(!rodar(l,onde))throw new Aviso("Não consegui abrir o "+quemAbre()+". Escolha o programa dele em Configurações.");
    }
    private static boolean rodar(List<List<String>> l,Path onde){
        for(var c:l)try{var b=new ProcessBuilder(c).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD);if(onde!=null)b.directory(onde.toFile());b.start();return true;}catch(IOException e){/* Tenta o próximo lugar. */}
        return false;
    }

    /** Escolhe o perfil Origens e abre o launcher oficial. Quem entra na conta é a pessoa, lá. */
    void jogar() throws Aviso{
        if(!oficial()){jogarPorOutro();return;}
        if(!launcherAberto())perfil();else if(!perfilCerto())throw new Aviso("Feche o launcher do Minecraft e tente de novo.");
        if(!rodar(comandos(),null))throw new Aviso("Não achei o launcher do Minecraft. Abra você mesmo e escolha o perfil Origens.");
    }
    private static List<List<String>> comandos(){
        var t=System.getProperty("origens.abrir");if(t!=null)return List.of(List.of(t));
        if(mac())return List.of(List.of("open","-a","Minecraft"));
        if(!windows())return List.of(List.of("minecraft-launcher"));
        var l=new ArrayList<List<String>>();
        for(var v:List.of("ProgramFiles(x86)","ProgramFiles")){var d=System.getenv(v);if(d!=null){var p=Path.of(d,"Minecraft Launcher","MinecraftLauncher.exe");if(Files.isRegularFile(p))l.add(List.of(p.toString()));}}
        var x=Path.of("C:\\XboxGames\\Minecraft Launcher\\Content\\Minecraft.exe");if(Files.isRegularFile(x))l.add(List.of(x.toString()));
        l.add(List.of("explorer.exe","shell:AppsFolder\\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft"));return l;
    }

    /** Pergunta ao servidor quantos estão jogando, como a lista do Multijogador faz. -1: fechado ou sem resposta. */
    static int jogando(String endereco){
        var a=endereco.split(":");
        try(var s=new java.net.Socket()){
            int porta=a.length>1?Integer.parseInt(a[1]):25565;s.connect(new java.net.InetSocketAddress(a[0],porta),5000);s.setSoTimeout(5000);
            var b=new ByteArrayOutputStream();var h=a[0].getBytes(StandardCharsets.UTF_8);
            b.write(0);var_(b,-1);var_(b,h.length);b.write(h);b.write(porta>>8);b.write(porta);b.write(1);
            var o=s.getOutputStream();var q=new ByteArrayOutputStream();var_(q,b.size());b.writeTo(q);q.write(1);q.write(0);o.write(q.toByteArray());o.flush();
            var i=new DataInputStream(new BufferedInputStream(s.getInputStream()));le(i);if(le(i)!=0)return -1;int n=le(i);if(n<0||n>1_000_000)return -1;
            var t=new byte[n];i.readFully(t);
            return Json.objeto(new String(t,StandardCharsets.UTF_8)).get("players") instanceof Map<?,?> p&&p.get("online") instanceof BigDecimal d?Math.max(0,d.intValue()):0;
        }catch(IOException|RuntimeException e){return -1;}
    }
    private static void var_(OutputStream o,int v) throws IOException{while((v&~127)!=0){o.write(v&127|128);v>>>=7;}o.write(v);}
    private static int le(InputStream i) throws IOException{int v=0;for(int k=0;k<5;k++){int b=i.read();if(b<0)throw new EOFException();v|=(b&127)<<7*k;if((b&128)==0)return v;}throw new IOException("número longo");}
}
