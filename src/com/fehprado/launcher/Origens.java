package com.fehprado.launcher;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;

/** O Origens Launcher. Uma janela só, sem conta nem senha: instala, atualiza e abre o launcher oficial. */
public final class Origens {
    private Origens(){}
    private static FileChannel tranca;
    public static void main(String[] a){
        var m=Motor.daqui();
        try{
            Files.createDirectories(m.dados);tranca=FileChannel.open(m.dados.resolve("aberto"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
            if(tranca.tryLock()==null){JOptionPane.showMessageDialog(null,"O Origens Launcher já está aberto.","Origens",JOptionPane.INFORMATION_MESSAGE);return;}
        }catch(IOException e){JOptionPane.showMessageDialog(null,"Não consegui criar a pasta do Origens em "+m.dados,"Origens",JOptionPane.ERROR_MESSAGE);return;}
        SwingUtilities.invokeLater(()->abrir(m));
    }
    private static void abrir(Motor m){
        try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}catch(ReflectiveOperationException|UnsupportedLookAndFeelException e){/* Só muda a janela de escolher pasta. */}
        var j=new JFrame("Origens Launcher");j.setUndecorated(true);j.setResizable(false);j.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        try(var i=Origens.class.getResourceAsStream("/icone-128.png")){j.setIconImage(ImageIO.read(i));}catch(IOException e){/* Sem ícone, a janela abre igual. */}
        var t=new Tela[1];
        t[0]=new Tela(m,new Tela.Janela(){
            @Override public void fechar(){
                if(t[0].estado==Tela.Estado.TRABALHANDO&&JOptionPane.showConfirmDialog(j,"Ainda estou instalando. Fechar mesmo assim?","Origens",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
                System.exit(0);
            }
            @Override public void diminuir(){j.setExtendedState(Frame.ICONIFIED);}
        });
        j.addWindowListener(new WindowAdapter(){@Override public void windowClosing(WindowEvent e){t[0].fechar();}});
        j.setContentPane(t[0]);j.pack();
        try{j.setShape(new RoundRectangle2D.Float(0,0,Tela.L,Tela.A,20,20));}catch(UnsupportedOperationException e){/* Cantos retos. */}
        // Sem a barra do sistema, a janela é arrastada pelo próprio desenho.
        var onde=new Point();
        t[0].addMouseListener(new MouseAdapter(){@Override public void mousePressed(MouseEvent e){onde.setLocation(e.getPoint());}});
        t[0].addMouseMotionListener(new MouseMotionAdapter(){@Override public void mouseDragged(MouseEvent e){var p=e.getLocationOnScreen();j.setLocation(p.x-onde.x,p.y-onde.y);}});
        new Timer(33,e->{if(t[0].isShowing()&&(t[0].estado==Tela.Estado.PROCURANDO||t[0].estado==Tela.Estado.TRABALHANDO)&&t[0].total==0)t[0].repaint();}).start();
        j.setLocationRelativeTo(null);j.setVisible(true);t[0].comecar();
    }
}
