import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Gera o icone do programa (tablet com painel e botoes).
 * Desenho em coordenadas 64x64, igual a packaging/app-icon.svg.
 *
 * Uso (na raiz do projeto): java tools\icon-gen\IconGen.java
 * Gera: packaging\app.ico, src\main\resources\app-icon.png, html\images\app-icon.png
 */
public class IconGen {

    static final Color FUNDO = new Color(0x2b2f6b);
    static final Color TELA = new Color(0x0f1230);
    static final Color MOLDURA = new Color(0xc9cdf5);
    static final Color ARCO = new Color(0x5b8cff);
    static final Color VERMELHO = new Color(0xf04b4b);
    static final Color AMARELO = new Color(0xffb020);
    static final Color VERDE = new Color(0x3fc27a);

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : ".");

        int[] tamanhos = {16, 20, 24, 32, 40, 48, 64, 128, 256};
        List<BufferedImage> imagens = new ArrayList<>();
        for (int s : tamanhos) imagens.add(desenhar(s));

        Files.write(root.resolve("packaging/app.ico"), ico(imagens));
        BufferedImage png128 = desenhar(128);
        ImageIO.write(png128, "png", root.resolve("src/main/resources/app-icon.png").toFile());
        ImageIO.write(png128, "png", root.resolve("html/images/app-icon.png").toFile());
        System.out.println("Icones gerados.");
    }

    static BufferedImage desenhar(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.scale(size / 64.0, size / 64.0);

        // fundo arredondado
        g.setColor(FUNDO);
        g.fill(new RoundRectangle2D.Double(2, 2, 60, 60, 28, 28));

        // tablet
        RoundRectangle2D tela = new RoundRectangle2D.Double(10, 18, 44, 28, 10, 10);
        g.setColor(TELA);
        g.fill(tela);
        g.setColor(MOLDURA);
        g.setStroke(new BasicStroke(2.5f));
        g.draw(tela);

        // velocimetro: arco de (17,38) a (33,38), raio 9, passando por cima
        double cx = 25, cy = 38 - Math.sqrt(81 - 64), r = 9;
        double ang = Math.toDegrees(Math.atan2(38 - cy, 8));
        g.setColor(ARCO);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, -ang, 180 + 2 * ang, Arc2D.OPEN));

        // ponteiro
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(25, 36, 29, 29));

        // botoes
        g.setColor(VERMELHO);
        g.fill(new RoundRectangle2D.Double(37, 24, 12, 5, 3, 3));
        g.setColor(AMARELO);
        g.fill(new RoundRectangle2D.Double(37, 31, 12, 5, 3, 3));
        g.setColor(VERDE);
        g.fill(new RoundRectangle2D.Double(37, 38, 12, 4, 3, 3));

        g.dispose();
        return img;
    }

    /** ICO com BMP 32 bits nos tamanhos pequenos e PNG no de 256. */
    static byte[] ico(List<BufferedImage> imagens) throws IOException {
        List<byte[]> dados = new ArrayList<>();
        for (BufferedImage img : imagens) dados.add(img.getWidth() >= 256 ? png(img) : dib(img));

        int offset = 6 + 16 * imagens.size();
        int total = offset + dados.stream().mapToInt(d -> d.length).sum();
        ByteBuffer b = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        b.putShort((short) 0).putShort((short) 1).putShort((short) imagens.size());
        for (int i = 0; i < imagens.size(); i++) {
            int s = imagens.get(i).getWidth();
            b.put((byte) (s >= 256 ? 0 : s)).put((byte) (s >= 256 ? 0 : s));
            b.put((byte) 0).put((byte) 0);
            b.putShort((short) 1).putShort((short) 32);
            b.putInt(dados.get(i).length).putInt(offset);
            offset += dados.get(i).length;
        }
        for (byte[] d : dados) b.put(d);
        return b.array();
    }

    static byte[] png(BufferedImage img) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    static byte[] dib(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        int maskRow = ((w + 31) / 32) * 4;
        ByteBuffer b = ByteBuffer.allocate(40 + w * h * 4 + maskRow * h).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(40).putInt(w).putInt(h * 2).putShort((short) 1).putShort((short) 32)
                .putInt(0).putInt(w * h * 4).putInt(0).putInt(0).putInt(0).putInt(0);
        for (int y = h - 1; y >= 0; y--) {
            for (int x = 0; x < w; x++) {
                int argb = img.getRGB(x, y);
                b.put((byte) argb).put((byte) (argb >> 8)).put((byte) (argb >> 16)).put((byte) (argb >>> 24));
            }
        }
        // mascara AND toda zero: a transparencia vem do canal alfa
        return b.array();
    }
}
