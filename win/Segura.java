import java.io.*;
/** faz de conta que é a versão velha que ainda não fechou: segura a vez por alguns segundos */
public class Segura { public static void main(String[] a) throws Exception { var c = new RandomAccessFile(a[0], "rw").getChannel(); var t = c.tryLock(); System.out.println("segurando " + (t != null)); Thread.sleep(Long.parseLong(a[1])); System.exit(0); } }
