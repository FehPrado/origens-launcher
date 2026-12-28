package com.fehprado.launcher;

import java.math.BigDecimal;
import java.net.URI;
import java.util.*;

/** O que o versao.json diz: quais arquivos usar, de onde vêm e como conferir. Nada daqui é aceito sem passar pelas regras abaixo. */
record Versao(String minecraft,Arquivo neoforge,Arquivo origens,List<String> novidades,String servidor,String discord,String launcher,String pagina) {
    record Arquivo(String versao,URI de,String sha256,long tamanho){}
    static Versao ler(String t,boolean local){
        var m=Json.objeto(t);
        if(!(m.get("formato") instanceof BigDecimal f)||f.intValue()!=1)throw new IllegalArgumentException("formato desconhecido");
        var n=new ArrayList<String>();if(m.get("novidades") instanceof List<?> l)for(var x:l)if(x instanceof String s&&n.size()<8)n.add(s);
        var la=m.get("launcher") instanceof Map<?,?> x?x:Map.of();
        return new Versao(numero(m.get("minecraft")),arquivo(m.get("neoforge"),local),arquivo(m.get("origens"),local),List.copyOf(n),texto(m.get("servidor")),web(texto(m.get("discord"))),texto(la.get("versao")),web(texto(la.get("pagina"))));
    }
    private static String texto(Object o){return o instanceof String s?s.strip():"";}
    /** A versão vira nome de arquivo, então só letras, números, ponto e traço. */
    private static String numero(Object o){var s=texto(o);if(!s.matches("[0-9A-Za-z][0-9A-Za-z.+-]{0,40}")||s.contains(".."))throw new IllegalArgumentException("versão inválida");return s;}
    private static String web(String s){return s.startsWith("https://")?s:"";}
    private static Arquivo arquivo(Object o,boolean local){
        if(!(o instanceof Map<?,?> m))throw new IllegalArgumentException("falta um arquivo");
        var u=URI.create(texto(m.get("url")));var h=texto(m.get("sha256")).toLowerCase(Locale.ROOT);
        if(!"https".equals(u.getScheme())&&!(local&&"file".equals(u.getScheme())))throw new IllegalArgumentException("endereço sem https");
        if(!h.matches("[0-9a-f]{64}"))throw new IllegalArgumentException("sha256 inválido");
        if(!(m.get("tamanho") instanceof BigDecimal t)||t.longValue()<1||t.longValue()>300_000_000)throw new IllegalArgumentException("tamanho inválido");
        return new Arquivo(numero(m.get("versao")),u,h,t.longValue());
    }
}
