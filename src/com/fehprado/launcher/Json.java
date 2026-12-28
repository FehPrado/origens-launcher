package com.fehprado.launcher;

import java.math.BigDecimal;
import java.util.*;

/** Leitor e escritor de JSON pequeno. Guarda a ordem e os números como vieram, para devolver os perfis do Minecraft sem perder nada. */
final class Json {
    private final String s;private int i;
    private Json(String s){this.s=s;}
    static Object ler(String s){
        var j=new Json(s.startsWith("\uFEFF")?s.substring(1):s);var o=j.valor(0);j.espaco();if(j.i<j.s.length())throw j.erro();return o;
    }
    @SuppressWarnings("unchecked") static Map<String,Object> objeto(String s){if(ler(s) instanceof Map<?,?> m)return (Map<String,Object>)m;throw new IllegalArgumentException("JSON sem objeto");}
    private IllegalArgumentException erro(){return new IllegalArgumentException("JSON inválido na posição "+i);}
    private void espaco(){while(i<s.length()&&" \t\r\n".indexOf(s.charAt(i))>=0)i++;}
    private boolean come(char c){espaco();if(i<s.length()&&s.charAt(i)==c){i++;return true;}return false;}
    private Object valor(int fundo){
        if(fundo>64)throw erro();espaco();if(i>=s.length())throw erro();
        switch(s.charAt(i)){
            case '{'->{i++;var m=new LinkedHashMap<String,Object>();if(come('}'))return m;do{espaco();var k=texto();if(!come(':'))throw erro();m.put(k,valor(fundo+1));}while(come(','));if(!come('}'))throw erro();return m;}
            case '['->{i++;var l=new ArrayList<Object>();if(come(']'))return l;do l.add(valor(fundo+1));while(come(','));if(!come(']'))throw erro();return l;}
            case '"'->{return texto();}
            default->{
                for(var p:new Object[][]{{"true",true},{"false",false},{"null",null}})if(s.startsWith((String)p[0],i)){i+=((String)p[0]).length();return p[1];}
                int a=i;while(i<s.length()&&"+-0123456789.eE".indexOf(s.charAt(i))>=0)i++;
                try{return new BigDecimal(s.substring(a,i));}catch(NumberFormatException e){throw erro();}
            }
        }
    }
    private String texto(){
        if(i>=s.length()||s.charAt(i++)!='"')throw erro();var b=new StringBuilder();
        while(i<s.length()){
            char c=s.charAt(i++);if(c=='"')return b.toString();
            if(c!='\\'){b.append(c);continue;}
            if(i>=s.length())throw erro();c=s.charAt(i++);
            switch(c){
                case 'n'->b.append('\n');case 't'->b.append('\t');case 'r'->b.append('\r');case 'b'->b.append('\b');case 'f'->b.append('\f');
                case '"','\\','/'->b.append(c);
                case 'u'->{if(i+4>s.length())throw erro();try{b.append((char)Integer.parseInt(s.substring(i,i+4),16));}catch(NumberFormatException e){throw erro();}i+=4;}
                default->throw erro();
            }
        }
        throw erro();
    }
    static String escrever(Object o){var b=new StringBuilder();poe(b,o,"");return b.append('\n').toString();}
    private static void poe(StringBuilder b,Object o,String r){
        var d=r+"  ";
        switch(o){
            case null->b.append("null");
            case Map<?,?> m->{if(m.isEmpty()){b.append("{}");return;}var v="{\n";for(var e:m.entrySet()){b.append(v).append(d);aspas(b,e.getKey().toString());b.append(" : ");poe(b,e.getValue(),d);v=",\n";}b.append('\n').append(r).append('}');}
            case List<?> l->{if(l.isEmpty()){b.append("[]");return;}var v="[\n";for(var e:l){b.append(v).append(d);poe(b,e,d);v=",\n";}b.append('\n').append(r).append(']');}
            case String t->aspas(b,t);
            default->b.append(o);
        }
    }
    private static void aspas(StringBuilder b,String t){
        b.append('"');
        for(char c:t.toCharArray())switch(c){
            case '"'->b.append("\\\"");case '\\'->b.append("\\\\");case '\n'->b.append("\\n");case '\r'->b.append("\\r");case '\t'->b.append("\\t");
            default->{if(c<32)b.append(String.format("\\u%04x",(int)c));else b.append(c);}
        }
        b.append('"');
    }
}
