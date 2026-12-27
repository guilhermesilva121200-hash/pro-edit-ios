import java.awt.*; import javax.imageio.ImageIO; import java.io.File;
public class Foto { public static void main(String[] a) throws Exception { Rectangle r = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize()); ImageIO.write(new Robot().createScreenCapture(r), "png", new File(a[0])); System.out.println(r); System.exit(0); } }
