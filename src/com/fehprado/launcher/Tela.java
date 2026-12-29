package com.fehprado.launcher;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;

/** A tela do launcher: a foto do Santuário, o estado de cada peça e um botão só, que faz o próximo passo. */
final class Tela extends JPanel {
    static final int L=1000,A=600;
    enum Estado{PROCURANDO,SEM_MINECRAFT,INSTALAR,TRABALHANDO,PRONTA,ERRO}
    enum Vista{INICIO,NOVIDADES,CONFIGURACOES}
    private static final Color CREME=new Color(0xf5eee0),OURO=new Color(0xe9c27a),CINZA=new Color(0xaab0d2),CLARO=new Color(0xdedff0),VERDE=new Color(0x7ddc96),VERMELHO=new Color(0xff8a7a),NOITE=new Color(0x0a0e26);
    private static final Font SERIFA=fonte("NotoSerifDisplay-Bold"),TEXTO=fonte("NotoSans-Regular"),NEGRITO=fonte("NotoSans-Bold");
    private final BufferedImage fundo;final Motor motor;private final Janela janela;
    Estado estado=Estado.PROCURANDO;Vista vista=Vista.INICIO;
    Motor.Situacao situacao;String passo="",erro="";long feito,total;int jogando=-2;
    interface Janela{void fechar();void diminuir();}

    Tela(Motor m,Janela j){
        motor=m;janela=j;setLayout(null);setPreferredSize(new Dimension(L,A));setBackground(NOITE);setOpaque(true);
        try(var i=Tela.class.getResourceAsStream("/fundo.jpg")){fundo=ImageIO.read(i);}catch(IOException e){throw new java.io.UncheckedIOException(e);}
        montar();
    }
    private static Font fonte(String n){
        try(var i=Tela.class.getResourceAsStream("/"+n+".ttf")){return Font.createFont(Font.TRUETYPE_FONT,i);}catch(IOException|FontFormatException e){throw new IllegalStateException(n,e);}
    }

    /** Tudo o que mexe em arquivo ou internet roda fora da tela, um de cada vez. */
    private void fora(Estado durante,String diz,Trabalho t){
        estado=durante;passo=diz;feito=total=0;erro="";montar();
        Thread.ofVirtual().start(()->{
            try{t.faz();}
            catch(Aviso e){SwingUtilities.invokeLater(()->{estado=Estado.ERRO;erro=e.getMessage();vista=Vista.INICIO;montar();});}
            catch(RuntimeException e){e.printStackTrace();SwingUtilities.invokeLater(()->{estado=Estado.ERRO;erro="Algo inesperado aconteceu. Tente de novo.";vista=Vista.INICIO;montar();});}
        });
    }
    interface Trabalho{void faz() throws Aviso;}
    void comecar(){fora(Estado.PROCURANDO,"Procurando novidades",()->{motor.procurar();decidir(true);});}
    private void decidir(boolean sozinho) throws Aviso{
        var s=motor.olhar();
        SwingUtilities.invokeLater(()->{
            situacao=s;estado=s.pronta()?Estado.PRONTA:!s.minecraft()?Estado.SEM_MINECRAFT:Estado.INSTALAR;montar();servidor();
            // Quem já tinha o Origens não precisa apertar nada para atualizar.
            if(sozinho&&estado==Estado.INSTALAR&&s.neoforge()&&s.antes()!=null&&!motor.semInternet())instalar();
        });
    }
    private void instalar(){fora(Estado.TRABALHANDO,"Começando",()->{motor.instalar((o,f,t)->SwingUtilities.invokeLater(()->{passo=o;feito=f;total=t;repaint();}));decidir(false);});}
    private void jogar(){if(!motor.sabeAbrir()&&!escolherPrograma())return;fora(Estado.TRABALHANDO,"Abrindo o Minecraft",()->{motor.jogar();
        // O outro launcher demora a aparecer. Sem esta espera, quem clica de novo abre dois jogos.
        if(!motor.oficial())try{Thread.sleep(8000);}catch(InterruptedException e){Thread.currentThread().interrupt();}
        SwingUtilities.invokeLater(()->{estado=Estado.PRONTA;montar();janela.diminuir();});});}
    private void servidor(){
        var v=motor.versao();if(v==null||v.servidor().isBlank())return;
        Thread.ofVirtual().start(()->{int n=Motor.jogando(v.servidor());SwingUtilities.invokeLater(()->{jogando=n;repaint();});});
    }

    void montar(){
        removeAll();
        poe(new Botao("Diminuir",Tipo.MENOS,janela::diminuir),906,16,30,30);poe(new Botao("Fechar",Tipo.FECHAR,janela::fechar),952,16,30,30);
        boolean livre=estado!=Estado.TRABALHANDO&&estado!=Estado.PROCURANDO;
        if(vista==Vista.INICIO){
            switch(estado){
                case PRONTA->poe(new Botao("JOGAR",motor.oficial()?"abre o Minecraft com o Origens pronto":motor.sabeAbrir()?"abre pelo "+motor.quemAbre():"escolha o programa do seu launcher",this::jogar),46,406,350,66);
                case INSTALAR->poe(new Botao(situacao.antes()!=null&&situacao.neoforge()?"ATUALIZAR":"INSTALAR",motor.oficial()?"não mexe nos seus mundos nem nos seus mods":"só troca o arquivo do Origens",this::instalar),46,406,350,66);
                case SEM_MINECRAFT->{poe(new Botao("JÁ ABRI UMA VEZ","procurar de novo",this::comecar),46,406,350,66);poe(new Botao("Uso outro launcher",Tipo.LINK,()->ver(Vista.CONFIGURACOES)),46,482,170,26);}
                case ERRO->poe(new Botao("TENTAR DE NOVO",Tipo.OURO,this::comecar),46,406,350,66);
                default->{}
            }
        }else{
            if(vista==Vista.CONFIGURACOES&&livre){
                poe(new Botao("Launcher oficial",motor.oficial(),()->{motor.pasta=motor.programa="";mudou();}),64,246,166,38);
                poe(new Botao("Outro launcher",!motor.oficial(),this::escolher),240,246,166,38);
                if(motor.oficial()){int max=memoriaDoComputador(),x=64;for(int g:new int[]{3,4,6,8})if(g<=Math.max(4,max-3)){poe(new Botao(g+" GB",motor.memoria==g,()->{motor.memoria=g;mudou();}),x,368,76,38);x+=86;}}
                else{poe(new Botao("Escolher programa",!motor.programa.isBlank(),()->{if(escolherPrograma())mudou();}),64,410,166,38);if(!motor.programa.isBlank()&&Outros.de(motor.mods(),Path.of(System.getProperty("user.home")),Motor.windows(),"java")!=null)poe(new Botao("Automático",false,()->{motor.programa="";mudou();}),240,410,166,38);}
            }
            poe(new Botao("Voltar",Tipo.CONTORNO,()->ver(Vista.INICIO)),46,474,120,38);
        }
        int x=48;
        var v=motor.versao();
        if(v!=null&&!v.discord().isEmpty())x+=link("Discord",x,()->abrir(v.discord()));
        if(v!=null&&!v.novidades().isEmpty())x+=link("Novidades",x,()->ver(Vista.NOVIDADES));
        if(livre){x+=link("Pasta do mod",x,()->abrirPasta(motor.mods()));x+=link("Configurações",x,()->ver(Vista.CONFIGURACOES));}
        if(v!=null&&!v.launcher().isEmpty()&&!v.launcher().equals(Motor.VERSAO)&&!v.pagina().isEmpty())link("Novo launcher",x,()->abrir(v.pagina()));
        revalidate();repaint();
    }
    private int link(String t,int x,Runnable r){int w=getFontMetrics(TEXTO.deriveFont(13f)).stringWidth(t)+4;poe(new Botao(t,Tipo.LINK,r),x,552,w,26);return w+24;}
    private void poe(JComponent c,int x,int y,int w,int h){c.setBounds(x,y,w,h);add(c);}
    void fechar(){janela.fechar();}
    void ver(Vista v){vista=v;montar();}
    private void mudou(){try{motor.guardar();}catch(Aviso e){estado=Estado.ERRO;erro=e.getMessage();vista=Vista.INICIO;montar();return;}var v=vista;comecar();vista=v;montar();}
    private void escolher(){
        var c=new JFileChooser(motor.oficial()?System.getProperty("user.home"):motor.pasta);c.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);c.setDialogTitle("Escolha a pasta mods do seu launcher");
        c.setApproveButtonText("Usar esta pasta");c.setFileHidingEnabled(false);
        if(c.showDialog(this,null)!=JFileChooser.APPROVE_OPTION)return;
        var p=c.getSelectedFile().toPath();
        // Quem aponta para a pasta do jogo quase sempre quis dizer a mods de dentro dela.
        if(!p.getFileName().toString().equalsIgnoreCase("mods")&&Files.isDirectory(p.resolve("mods")))p=p.resolve("mods");
        if(!Files.isDirectory(p))return;motor.pasta=p.toString();motor.programa="";mudou();
    }
    private boolean escolherPrograma(){
        var c=new JFileChooser(motor.programa.isBlank()?System.getProperty("user.home"):motor.programa);c.setDialogTitle("Escolha o programa do seu launcher");c.setApproveButtonText("Usar este programa");c.setFileHidingEnabled(false);
        if(c.showDialog(this,null)!=JFileChooser.APPROVE_OPTION||!Files.isRegularFile(c.getSelectedFile().toPath()))return false;
        motor.programa=c.getSelectedFile().getAbsolutePath();
        try{motor.guardar();return true;}catch(Aviso e){estado=Estado.ERRO;erro=e.getMessage();vista=Vista.INICIO;montar();return false;}
    }
    private static int memoriaDoComputador(){
        try{return (int)Math.round(((com.sun.management.OperatingSystemMXBean)java.lang.management.ManagementFactory.getOperatingSystemMXBean()).getTotalMemorySize()/1073741824.0);}catch(RuntimeException|LinkageError e){return 8;}
    }
    private void abrir(String u){try{Desktop.getDesktop().browse(URI.create(u));}catch(IOException|RuntimeException e){Toolkit.getDefaultToolkit().beep();}}
    private void abrirPasta(Path p){
        Thread.ofVirtual().start(()->{try{if(motor.oficial())Files.createDirectories(p);Desktop.getDesktop().open(p.toFile());}catch(IOException|RuntimeException e){Toolkit.getDefaultToolkit().beep();}});
    }

    @Override protected void paintComponent(Graphics g0){
        super.paintComponent(g0);var g=(Graphics2D)g0.create();qualidade(g);
        g.drawImage(fundo,0,0,L,A,null);
        letras(g,"ORIGENS",48,63,NEGRITO.deriveFont(20f),OURO);
        g.setColor(OURO);g.fill(new Rectangle2D.Float(48,73.4f,156,1.6f));var r=new Path2D.Float();r.moveTo(204,70);r.lineTo(208,74.2f);r.lineTo(204,78.4f);r.lineTo(200,74.2f);r.closePath();g.fill(r);
        switch(vista){case INICIO->inicio(g);case NOVIDADES->novidades(g);case CONFIGURACOES->configuracoes(g);}
        var t="Mod não oficial. Não é aprovado nem associado à Mojang ou à Microsoft.";g.setFont(TEXTO.deriveFont(10.5f));g.setColor(new Color(0x8a90b4));g.drawString(t,L-30-g.getFontMetrics().stringWidth(t),569);
        g.dispose();
    }
    private void titulo(Graphics2D g,String... l){g.setFont(SERIFA.deriveFont(54f));g.setColor(CREME);int y=182;for(var s:l){g.drawString(s,46,y);y+=60;}}
    private void vidro(Graphics2D g,int x,int y,int w,int h){var r=new RoundRectangle2D.Float(x,y,w,h,22,22);g.setColor(new Color(12,15,38,165));g.fill(r);g.setColor(new Color(255,255,255,36));g.draw(r);}
    private void inicio(Graphics2D g){
        switch(estado){
            case PROCURANDO->titulo(g,"Acordando","o Santuário");
            case SEM_MINECRAFT->titulo(g,"Falta abrir","o Minecraft");
            case INSTALAR->titulo(g,"O mundo está","quase pronto");
            case TRABALHANDO->titulo(g,"O mundo está","mudando");
            case PRONTA->titulo(g,"O Santuário","te espera");
            case ERRO->titulo(g,"Algo não","saiu bem");
        }
        switch(estado){
            case PROCURANDO,TRABALHANDO->{
                vidro(g,46,280,350,96);g.setFont(NEGRITO.deriveFont(14.5f));g.setColor(CREME);g.drawString(passo,62,309);
                var c=new RoundRectangle2D.Float(62,324,318,9,9,9);g.setColor(new Color(0x2f3662));g.fill(c);g.setColor(OURO);
                if(total>0){g.fill(new RoundRectangle2D.Float(62,324,Math.max(9,318f*feito/total),9,9,9));g.setFont(TEXTO.deriveFont(12f));g.setColor(CINZA);g.drawString("%.1f de %.1f MB".formatted(feito/1e6,total/1e6).replace('.',','),62,354);}
                else{float u=(System.currentTimeMillis()%1800)/1800f;var k=g.getClip();g.clip(c);g.fill(new RoundRectangle2D.Float(62-90+u*(318+90),324,90,9,9,9));g.setClip(k);g.setFont(TEXTO.deriveFont(12f));g.setColor(CINZA);g.drawString(passo.startsWith("Instalando")?"Pode levar alguns minutos.":"Só um instante.",62,354);}
            }
            case SEM_MINECRAFT->{vidro(g,46,280,350,106);paragrafo(g,"Instale o launcher oficial do Minecraft, entre na sua conta e abra o launcher uma vez. Depois feche e volte aqui.",62,306,318,14f,CLARO);}
            case ERRO->{vidro(g,46,280,350,106);paragrafo(g,erro,62,306,318,14f,CLARO);}
            default->{
                var v=motor.versao();
                if(motor.oficial()){vidro(g,46,280,350,106);linha(g,0,"Minecraft "+v.minecraft(),true,"pronto");linha(g,1,"NeoForge "+v.neoforge().versao().replace("-beta",""),situacao.neoforge(),"pronto");linha(g,2,"Origens "+v.origens().versao(),situacao.origens(),"é a versão mais nova");}
                else{vidro(g,46,280,350,106);linha(g,0,"Origens "+v.origens().versao(),situacao.origens(),"é a versão mais nova");paragrafo(g,"Neste modo, o Minecraft "+v.minecraft()+" e o NeoForge "+v.neoforge().versao()+" ficam por conta do seu launcher.",62,336,318,12.5f,CINZA);}
            }
        }
        if((estado==Estado.PRONTA||estado==Estado.INSTALAR)&&(motor.semInternet()||jogando>=-1)){
            boolean sem=motor.semInternet(),ok=!sem&&jogando>=0;
            g.setColor(ok?VERDE:sem?OURO:VERMELHO);g.fill(new Ellipse2D.Float(49,494,9,9));g.setFont(TEXTO.deriveFont(14f));g.setColor(CLARO);
            g.drawString(sem?"Sem internet. Vale a última versão que chegou.":ok?"Servidor aberto"+(jogando==0?"":"  ·  "+jogando+(jogando==1?" alma jogando":" almas jogando")):"Servidor fechado agora",66,503);
        }
    }
    private void linha(Graphics2D g,int n,String a,boolean ok,String diz){
        int y=310+n*29;g.setStroke(new BasicStroke(2.4f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        if(ok){g.setColor(VERDE);var p=new Path2D.Float();p.moveTo(62,y-5);p.lineTo(67,y);p.lineTo(75,y-10);g.draw(p);}else{g.setColor(OURO);g.draw(new Ellipse2D.Float(63,y-11,11,11));}
        g.setStroke(new BasicStroke(1));g.setFont(NEGRITO.deriveFont(14.5f));g.setColor(CREME);g.drawString(a,86,y);
        g.setFont(TEXTO.deriveFont(13f));g.setColor(CINZA);var t=ok?diz:"falta instalar";g.drawString(t,382-g.getFontMetrics().stringWidth(t),y);
    }
    private int paragrafo(Graphics2D g,String t,int x,int y,int w,float tam,Color c){
        g.setFont(TEXTO.deriveFont(tam));g.setColor(c);var m=g.getFontMetrics();var l=new StringBuilder();int alt=Math.round(tam*1.45f);
        for(var p:t.split(" ")){if(!l.isEmpty()&&m.stringWidth(l+" "+p)>w){g.drawString(l.toString(),x,y);y+=alt;l.setLength(0);}if(!l.isEmpty())l.append(' ');l.append(p);}
        g.drawString(l.toString(),x,y);return y+alt;
    }
    private void novidades(Graphics2D g){
        titulo(g,"Novidades");var v=motor.versao();vidro(g,46,214,440,244);g.setFont(NEGRITO.deriveFont(14.5f));g.setColor(OURO);g.drawString("Origens "+v.origens().versao(),64,244);
        int y=272;for(var n:v.novidades()){if(y>440)break;g.setColor(OURO);g.fill(new Ellipse2D.Float(65,y-7,5,5));y=paragrafo(g,n,80,y,388,14f,CLARO)+5;}
    }
    private void configuracoes(Graphics2D g){
        titulo(g,"Configurações");vidro(g,46,208,440,252);g.setFont(NEGRITO.deriveFont(14.5f));g.setColor(OURO);g.drawString("Onde você joga",64,236);
        paragrafo(g,motor.oficial()?"O Origens fica numa pasta própria, com um perfil só dele. Os seus mundos e mods não mudam.":"O Origens fica atualizado em: "+curto(motor.pasta),64,305,404,13f,CLARO);
        if(motor.oficial()){g.setFont(NEGRITO.deriveFont(14.5f));g.setColor(OURO);g.drawString("Memória do jogo",64,357);paragrafo(g,"4 GB serve para a maioria. Mais do que o seu computador aguenta deixa o jogo pior.",64,427,404,12.5f,CINZA);}
        else{g.setFont(NEGRITO.deriveFont(14.5f));g.setColor(OURO);g.drawString("O botão Jogar",64,373);g.setFont(TEXTO.deriveFont(12.5f));g.setColor(CINZA);g.drawString(!motor.sabeAbrir()?"Não reconheci o seu launcher. Escolha o programa dele.":motor.programa.isBlank()?"Abre o jogo direto pelo "+motor.quemAbre()+".":"Abre o programa "+motor.quemAbre()+". Lá, você aperta para jogar.",64,395);}
    }
    private static String curto(String s){return s.length()<=88?s:"…"+s.substring(s.length()-87);}
    private static void letras(Graphics2D g,String t,float x,float y,Font f,Color c){g.setFont(f);g.setColor(c);for(char q:t.toCharArray()){g.drawString(""+q,x,y);x+=g.getFontMetrics().charWidth(q)+f.getSize2D()*.55f;}}
    static void qualidade(Graphics2D g){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
    }

    enum Tipo{OURO,ESCOLHA,CONTORNO,LINK,MENOS,FECHAR}
    /** Botões de verdade por baixo do desenho: Tab, Enter e leitor de tela funcionam. */
    static final class Botao extends JButton {
        private final Tipo tipo;private final String sub;private boolean marcado;
        Botao(String t,String sub,Runnable r){this(t,Tipo.OURO,sub,r);}
        Botao(String t,boolean marcado,Runnable r){this(t,Tipo.ESCOLHA,null,r);this.marcado=marcado;getAccessibleContext().setAccessibleDescription(marcado?"escolhido":"");}
        Botao(String t,Tipo k,Runnable r){this(t,k,null,r);}
        private Botao(String t,Tipo k,String sub,Runnable r){
            super(t);tipo=k;this.sub=sub;setContentAreaFilled(false);setBorderPainted(false);setFocusPainted(false);setOpaque(false);setRolloverEnabled(true);setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if(sub!=null)getAccessibleContext().setAccessibleDescription(sub);addActionListener(e->r.run());
            getInputMap().put(KeyStroke.getKeyStroke("ENTER"),"pressed");getInputMap().put(KeyStroke.getKeyStroke("released ENTER"),"released");
        }
        @Override protected void paintComponent(Graphics g0){
            var g=(Graphics2D)g0.create();qualidade(g);float w=getWidth(),h=getHeight();boolean sobre=getModel().isRollover(),fundo=getModel().isPressed();
            switch(tipo){
                case OURO->{
                    var r=new RoundRectangle2D.Float(1,1,w-2,h-2,24,24);
                    g.setPaint(new GradientPaint(0,0,new Color(sobre?0xfff0c4:0xffe2a0),0,h,new Color(fundo?0xc98f40:sobre?0xecb468:0xdea654)));g.fill(r);
                    g.setColor(new Color(0x28180a));centro(g,getText(),NEGRITO.deriveFont(22f),w/2,h/2+(sub==null?8:1));
                    if(sub!=null){g.setColor(new Color(0x54381a));centro(g,sub,TEXTO.deriveFont(12f),w/2,h/2+19);}
                }
                case ESCOLHA,CONTORNO->{
                    var r=new RoundRectangle2D.Float(1,1,w-2,h-2,16,16);g.setColor(marcado?new Color(233,194,122,60):new Color(12,15,38,sobre?210:150));g.fill(r);
                    g.setColor(marcado?OURO:new Color(255,255,255,sobre?110:60));g.setStroke(new BasicStroke(marcado?1.8f:1.1f));g.draw(r);g.setColor(marcado?CREME:CLARO);centro(g,getText(),(marcado?NEGRITO:TEXTO).deriveFont(14f),w/2,h/2+5);
                }
                case LINK->{g.setFont(TEXTO.deriveFont(13f));g.setColor(sobre?CREME:CINZA);g.drawString(getText(),0,17);if(sobre)g.fill(new Rectangle2D.Float(0,21,g.getFontMetrics().stringWidth(getText()),1));}
                case MENOS,FECHAR->{
                    if(sobre){g.setColor(new Color(tipo==Tipo.FECHAR?0x66ff6a5a:0x33ffffff,true));g.fill(new RoundRectangle2D.Float(0,0,w,h,10,10));}
                    g.setColor(sobre?CREME:CINZA);g.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                    if(tipo==Tipo.MENOS)g.draw(new Line2D.Float(9,h/2,w-9,h/2));else{g.draw(new Line2D.Float(9,9,w-9,h-9));g.draw(new Line2D.Float(w-9,9,9,h-9));}
                }
            }
            if(isFocusOwner()&&tipo!=Tipo.LINK){g.setColor(CREME);g.setStroke(new BasicStroke(1.4f));g.draw(new RoundRectangle2D.Float(3,3,w-6,h-6,tipo==Tipo.OURO?20:12,tipo==Tipo.OURO?20:12));}
            else if(isFocusOwner()){g.setColor(OURO);g.fill(new Rectangle2D.Float(0,21,w-4,1.4f));}
            g.dispose();
        }
        private static void centro(Graphics2D g,String t,Font f,float x,float y){g.setFont(f);g.drawString(t,x-(float)f.getStringBounds(t,g.getFontRenderContext()).getWidth()/2,y);}
    }
}
