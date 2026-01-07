import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import javax.swing.*;
import javax.swing.plaf.FontUIResource;

public class LCDCharacterCreator extends JFrame {
    private JPanel mainPanel;
    private JPanel gridPanel;
    private JComboBox<String> rowSizeComboBox;
    private JComboBox<String> registerAddressComboBox;
    private JButton clearButton;
    private JButton invertButton;
    private JButton copyButton;
    private JTextArea resultTextArea;
    
    private JToggleButton[][] gridButtons;
    private int rows;
    private final int cols = 5;
    
    public LCDCharacterCreator() {
        // Frame ayarları
        setTitle("LCD Özel Karakter Oluşturucu");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 700);
        setLocationRelativeTo(null);
        
        // Türkçe karakter desteği için font ayarı
        setUIFont(new FontUIResource(new Font("Segoe UI", Font.PLAIN, 12)));
        
        // Ana panel
        mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        // Kontrol paneli
        JPanel controlPanel = createControlPanel();
        mainPanel.add(controlPanel, BorderLayout.NORTH);
        
        // İçerik paneli (Sadece ızgara)
        gridPanel = new JPanel();
        gridPanel.setLayout(new BorderLayout());
        gridPanel.setBorder(BorderFactory.createTitledBorder("Karakter Editörü"));
        mainPanel.add(gridPanel, BorderLayout.CENTER);
        
        // Sonuç paneli
        JPanel resultPanel = createResultPanel();
        mainPanel.add(resultPanel, BorderLayout.SOUTH);
        
        // Frame'e ana paneli ekle
        setContentPane(mainPanel);
        
        // Izgarayı oluştur
        createGrid();
    }
    
    // Tüm UI bileşenleri için font ayarı
    private void setUIFont(javax.swing.plaf.FontUIResource f) {
        java.util.Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof javax.swing.plaf.FontUIResource) {
                UIManager.put(key, f);
            }
        }
    }
    
    private JPanel createControlPanel() {
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 5));
        
        // Satır boyutu seçimi
        JLabel rowSizeLabel = new JLabel("Izgara Boyutu:");
        rowSizeComboBox = new JComboBox<>(new String[]{"5x7 (7 Satir)", "5x8 (8 Satir)"});
        rowSizeComboBox.addActionListener(e -> createGrid());
        
        // Register adresi seçimi
        JLabel registerLabel = new JLabel("Kayit Adresi:");
        registerAddressComboBox = new JComboBox<>(new String[]{"$40", "$48", "$50", "$58", "$60", "$68", "$70", "$78"});
        registerAddressComboBox.addActionListener(e -> updateResult());
        
        // Butonlar
        clearButton = new JButton("Temizle");
        clearButton.addActionListener(e -> clearGrid());
        
        invertButton = new JButton("Ters Cevir");
        invertButton.addActionListener(e -> invertGrid());
        
        copyButton = new JButton("Kodu Kopyala");
        copyButton.addActionListener(e -> copyToClipboard());
        
        // Panele komponentleri ekle
        controlPanel.add(rowSizeLabel);
        controlPanel.add(rowSizeComboBox);
        controlPanel.add(registerLabel);
        controlPanel.add(registerAddressComboBox);
        controlPanel.add(clearButton);
        controlPanel.add(invertButton);
        controlPanel.add(copyButton);
        
        return controlPanel;
    }
    
    private JPanel createResultPanel() {
        JPanel resultPanel = new JPanel();
        resultPanel.setLayout(new BorderLayout(5, 5));
        resultPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        
        JLabel resultLabel = new JLabel("Oluşturulan Kod:");
        resultTextArea = new JTextArea(3, 40);
        resultTextArea.setEditable(false);
        resultTextArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        JScrollPane scrollPane = new JScrollPane(resultTextArea);
        
        resultPanel.add(resultLabel, BorderLayout.NORTH);
        resultPanel.add(scrollPane, BorderLayout.CENTER);
        
        return resultPanel;
    }
    
    private void createGrid() {
        gridPanel.removeAll();
        
        // Satır sayısını al
        rows = rowSizeComboBox.getSelectedIndex() == 0 ? 7 : 8;
        
        // Grid panel ayarları
        JPanel customGridPanel = new JPanel();
        customGridPanel.setLayout(new GridLayout(rows, cols, 5, 5));
        
        // Butonları oluştur
        gridButtons = new JToggleButton[rows][cols];
        
        // Kare butonlar için bir boyut belirle
        int buttonSize = 60;
        Dimension buttonDimension = new Dimension(buttonSize, buttonSize);
        
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                gridButtons[i][j] = new JToggleButton();
                gridButtons[i][j].setPreferredSize(buttonDimension);
                gridButtons[i][j].setMinimumSize(buttonDimension);
                gridButtons[i][j].setMaximumSize(buttonDimension);
                gridButtons[i][j].setBackground(Color.WHITE);
                
                final int row = i;
                final int col = j;
                
                gridButtons[i][j].addActionListener(e -> {
                    JToggleButton button = gridButtons[row][col];
                    button.setBackground(button.isSelected() ? Color.BLUE : Color.WHITE);
                    button.setForeground(button.isSelected() ? Color.WHITE : Color.BLACK);
                    updateResult();
                });
                
                customGridPanel.add(gridButtons[i][j]);
            }
        }
        
        // Izgara panelini ortala ve çevresinde boşluk bırak
        JPanel centeringPanel = new JPanel();
        centeringPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 20, 20));
        centeringPanel.add(customGridPanel);
        
        gridPanel.add(centeringPanel, BorderLayout.CENTER);
        
        // Frame'i güncelle
        gridPanel.revalidate();
        gridPanel.repaint();
        
        // Sonucu güncelle
        updateResult();
        
        // Pencere boyutunu ayarla
        pack();
        // Minimum boyutu belirle
        setMinimumSize(new Dimension(600, 700));
    }
    
    private void updateResult() {
        int[] bytes = new int[8]; // Her zaman 8 byte
        
        // Her satır için byte değerini hesapla
        for (int i = 0; i < rows; i++) {
            int byteValue = 0;
            for (int j = 0; j < cols; j++) {
                if (gridButtons[i][j].isSelected()) {
                    byteValue |= (1 << (4 - j)); // MSB sol tarafta olacak şekilde
                }
            }
            bytes[i] = byteValue;
        }
        
        // Diğer satırları sıfırla (7 satırlık ızgara için)
        for (int i = rows; i < 8; i++) {
            bytes[i] = 0;
        }
        
        // Sonuç metnini oluştur
        String registerAddress = (String) registerAddressComboBox.getSelectedItem();
        StringBuilder result = new StringBuilder("LCDOUT $FE," + registerAddress + ", ");
        
        for (int i = 0; i < bytes.length; i++) {
            result.append(bytes[i]);
            if (i < bytes.length - 1) {
                result.append(", ");
            }
        }
        
        resultTextArea.setText(result.toString());
    }
    
    private void clearGrid() {
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                gridButtons[i][j].setSelected(false);
                gridButtons[i][j].setBackground(Color.WHITE);
                gridButtons[i][j].setForeground(Color.BLACK);
            }
        }
        updateResult();
    }
    
    private void invertGrid() {
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                boolean currentState = gridButtons[i][j].isSelected();
                boolean newState = !currentState;
                gridButtons[i][j].setSelected(newState);
                gridButtons[i][j].setBackground(newState ? Color.BLUE : Color.WHITE);
                gridButtons[i][j].setForeground(newState ? Color.WHITE : Color.BLACK);
            }
        }
        updateResult();
    }
    
    private void copyToClipboard() {
        String textToCopy = resultTextArea.getText();
        StringSelection stringSelection = new StringSelection(textToCopy);
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboard.setContents(stringSelection, null);
        JOptionPane.showMessageDialog(this, "Kod panoya kopyalandı!", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
    }
    
    public static void main(String[] args) {
        try {
            // Look and Feel ayarı
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        SwingUtilities.invokeLater(() -> {
            LCDCharacterCreator app = new LCDCharacterCreator();
            app.setVisible(true);
        });
    }
}