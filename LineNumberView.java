import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.Element;
import java.awt.*;

public class LineNumberView extends JComponent {

    private final JTextArea textArea;

    public LineNumberView(JTextArea textArea) {
        this.textArea = textArea;

        textArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { repaint(); }
            @Override public void removeUpdate(DocumentEvent e) { repaint(); }
            @Override public void changedUpdate(DocumentEvent e) { repaint(); }
        });

        textArea.addCaretListener(e -> repaint());

        setFont(textArea.getFont());
        setForeground(new Color(170, 170, 170));
        setBackground(new Color(20, 20, 22));
        setOpaque(true);
    }

    @Override
    public Dimension getPreferredSize() {
        int lines = Math.max(1, textArea.getLineCount());
        int digits = String.valueOf(lines).length();
        int width = 14 + digits * getFontMetrics(getFont()).charWidth('0');
        return new Dimension(width, Integer.MAX_VALUE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.setColor(getForeground());
            FontMetrics fm = g2.getFontMetrics();

            Element root = textArea.getDocument().getDefaultRootElement();
            int lineCount = root.getElementCount();

            Rectangle clip = g2.getClipBounds();

            int startOffset = textArea.viewToModel2D(new Point(0, clip.y));
            int endOffset = textArea.viewToModel2D(new Point(0, clip.y + clip.height));

            int startLine = root.getElementIndex(startOffset);
            int endLine = root.getElementIndex(endOffset);

            int y;
            for (int line = startLine; line <= endLine; line++) {
                Element lineElem = root.getElement(line);
                try {
                    Rectangle r = textArea.modelToView2D(lineElem.getStartOffset()).getBounds();
                    y = r.y + r.height - fm.getDescent();
                } catch (Exception ex) {
                    continue;
                }

                String num = String.valueOf(line + 1);

                // Resaltar línea actual
                int caretLine = root.getElementIndex(textArea.getCaretPosition());
                if (line == caretLine) {
                    g2.setColor(new Color(255, 255, 255, 60));
                    g2.fillRect(0, y - fm.getAscent(), getWidth(), fm.getHeight());
                    g2.setColor(getForeground());
                }

                int x = getWidth() - 8 - fm.stringWidth(num);
                g2.drawString(num, x, y);
            }

            // borde vertical
            g2.setColor(new Color(255, 255, 255, 25));
            g2.drawLine(getWidth()-1, 0, getWidth()-1, getHeight());

        } finally {
            g2.dispose();
        }
    }
}
