package com.fehprado.launcher;

/** Um problema que a pessoa consegue entender e resolver. O texto vai para a tela. */
final class Aviso extends Exception {
    Aviso(String s){super(s);}
    Aviso(String s,Throwable c){super(s,c);}
}
