/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package uas;
import java.awt.Color;
import java.awt.Component;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 *
 * @author pf4rx
 */
public class sistemKeseluruhanStok extends javax.swing.JFrame {
      private static final int BATAS_STOK_MINIMUM = 100;
      private static final String FILE_DATA = "data_obat.txt.txt";

    /**
     * Creates new form sistemKeseluruhanStok
     */
    public sistemKeseluruhanStok() {
    initComponents();
    
    // non-editable table
    jTable2.setDefaultEditor(Object.class, null);

    // load data
    loadDataStok();

    // 🔥 INI YANG KURANG
    urutkanBerdasarkanExpired(); // ← TAMBAHKAN BARIS INI

    setTabelStokWarning();
    pasangDoubleKlikTabel();

    // btn keluar
    btnKeluar.addActionListener(new java.awt.event.ActionListener() {
        @Override
        public void actionPerformed(java.awt.event.ActionEvent e) {
            dispose();
        }
    });
}


    //double klik tabel
        private void pasangDoubleKlikTabel() {
        jTable2.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    int row = jTable2.getSelectedRow();
                    if (row != -1) {
                        bukaDetailObat(row);
                    }
                }
            }
        });
     }
        
    //buka detail obat
        private void bukaDetailObat(int row) {
        String KodeObat    = jTable2.getValueAt(row, 0).toString();
        String NamaObat    = jTable2.getValueAt(row, 1).toString();
        String JenisObat   = jTable2.getValueAt(row, 2).toString();
        String TanggalExp  = jTable2.getValueAt(row, 3).toString();
        String Stok        = jTable2.getValueAt(row, 4).toString();
        String Harga       = jTable2.getValueAt(row, 5).toString();

        new FormDetailObat(KodeObat, NamaObat, JenisObat, TanggalExp, Stok, Harga).setVisible(true);
    }
            
    //load data stok
    private void loadDataStok() {
    DefaultTableModel model = (DefaultTableModel) jTable2.getModel();
    model.setRowCount(0);

    File file = new File(FILE_DATA);

        // cek file ada atau tidak
        if (!file.exists()) {
            JOptionPane.showMessageDialog(this, "File tidak ditemukan!");
            return;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                String[] data = line.split("\\|");
                if (data.length != 6) continue;

                model.addRow(new Object[]{
                    data[0], data[1], data[2], data[3],
                    Integer.parseInt(data[4]),
                    Integer.parseInt(data[5])
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }
    
    private void urutkanBerdasarkanExpired() {
    DefaultTableModel model = (DefaultTableModel) jTable2.getModel();
    int rowCount = model.getRowCount();

    final int BATAS_HARI_EXPIRED = 30;
    final int BATAS_STOK_MIN = BATAS_STOK_MINIMUM;

    final java.text.SimpleDateFormat sdf =
            new java.text.SimpleDateFormat("yyyy-MM-dd");

    final java.util.Date hariIni = new java.util.Date();

    Object[][] data = new Object[rowCount][model.getColumnCount()];
    for (int i = 0; i < rowCount; i++) {
        for (int j = 0; j < model.getColumnCount(); j++) {
            data[i][j] = model.getValueAt(i, j);
        }
    }

    java.util.Arrays.sort(data, new java.util.Comparator<Object[]>() {
        @Override
        public int compare(Object[] a, Object[] b) {
            try {
                java.util.Date expA = sdf.parse(a[3].toString());
                java.util.Date expB = sdf.parse(b[3].toString());

                long sisaA = (expA.getTime() - hariIni.getTime()) / (1000 * 60 * 60 * 24);
                long sisaB = (expB.getTime() - hariIni.getTime()) / (1000 * 60 * 60 * 24);

                int stokA = Integer.parseInt(a[4].toString());
                int stokB = Integer.parseInt(b[4].toString());

                // 1️⃣ SUDAH EXPIRED
                if (sisaA < 0 && sisaB >= 0) return -1;
                if (sisaA >= 0 && sisaB < 0) return 1;

                // 2️⃣ STOK MAU HABIS
                boolean stokHabisA = stokA <= BATAS_STOK_MIN;
                boolean stokHabisB = stokB <= BATAS_STOK_MIN;

                if (stokHabisA && !stokHabisB) return -1;
                if (!stokHabisA && stokHabisB) return 1;

                // 3️⃣ HAMPIR EXPIRED
                boolean hampirA = sisaA <= BATAS_HARI_EXPIRED;
                boolean hampirB = sisaB <= BATAS_HARI_EXPIRED;

                if (hampirA && !hampirB) return -1;
                if (!hampirA && hampirB) return 1;

                // 4️⃣ URUTKAN TANGGAL TERDEKAT
                return Long.compare(sisaA, sisaB);

            } catch (Exception e) {
                return 0;
            }
        }
    });

    model.setRowCount(0);
    for (Object[] row : data) {
        model.addRow(row);
    }
}


   //warning stok menipis
    private void setTabelStokWarning() {
    jTable2.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        int BATAS_HARI_EXPIRED = 30; // exp ≤ 30 hari = merah

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            Component c = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);

            // reset default
            c.setForeground(Color.BLACK);
            c.setBackground(Color.WHITE);

            // =====================
            // WARNING STOK
            // =====================
            int stok = Integer.parseInt(table.getValueAt(row, 4).toString());
            if (!isSelected && stok <= BATAS_STOK_MINIMUM) {
                c.setBackground(Color.PINK);
            }

            // =====================
            // WARNING TANGGAL EXPIRED
            // =====================
            if (column == 3) {
    try {
        LocalDate tglExp = LocalDate.parse(
                table.getValueAt(row, 3).toString(),
                formatter
        );
        LocalDate hariIni = LocalDate.now();
        long selisihHari = ChronoUnit.DAYS.between(hariIni, tglExp);

        if (selisihHari < 0) {
            c.setForeground(Color.RED);      // SUDAH EXPIRED
        } else if (selisihHari <= BATAS_HARI_EXPIRED) {
            c.setForeground(Color.BLUE);     // HAMPIR EXPIRED
        }
      } catch (Exception e) {}
    }

          return c;
        }
    });
     }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        jTable2 = new javax.swing.JTable();
        btnKeluar = new javax.swing.JButton();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabel1.setText("<html> <b>Keseluruhan Stok</b><br>   </html>");

        jTable2.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "Kode Obat", "Nama Obat", "Jenis Obat", "Tanggal Exp", "Stok", "Harga"
            }
        ));
        jScrollPane2.setViewportView(jTable2);

        btnKeluar.setText("Keluar");

        jLabel3.setText("<html> <b>Keterangan:</b><br> <font color='red'>Tanggal merah</font> → Sudah expired<br> <font color='blue'>Tanggal biru</font> → Hampir expired (≤ 30 hari)<br> <font color='pink'>Baris pink</font> → Stok hampir habis </html> ");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addComponent(btnKeluar)
                        .addGroup(layout.createSequentialGroup()
                            .addContainerGap()
                            .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(504, 504, 504)))
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel2)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 618, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(19, 19, 19)))))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 279, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 16, Short.MAX_VALUE)
                .addComponent(btnKeluar)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents


    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(sistemKeseluruhanStok.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(sistemKeseluruhanStok.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(sistemKeseluruhanStok.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(sistemKeseluruhanStok.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new sistemKeseluruhanStok().setVisible(true);
            }
        });
    }
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnKeluar;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable jTable2;
    // End of variables declaration//GEN-END:variables
}
